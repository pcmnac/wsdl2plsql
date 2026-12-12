package io.github.pcmnac.wsdl2plsql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.pcmnac.wsdl2plsql.exception.ParsingException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * What the generator does with schema constructs: represent them, or refuse loudly. It must never
 * produce a request that silently lacks part of the message.
 */
class SchemaConstructsTest {

  private static final String[] NONE = new String[0];

  private static String wsdl(String schema, String requestChildren) {
    return """
    <?xml version="1.0"?>
    <definitions xmlns="http://schemas.xmlsoap.org/wsdl/" xmlns:soap="http://schemas.xmlsoap.org/wsdl/soap/"
        xmlns:tns="urn:p" xmlns:xs="http://www.w3.org/2001/XMLSchema" targetNamespace="urn:p">
      <types><xs:schema targetNamespace="urn:p" elementFormDefault="qualified">
        %s
        <xs:element name="Op"><xs:complexType>%s</xs:complexType></xs:element>
        <xs:element name="OpResult"><xs:complexType><xs:sequence><xs:element name="x" type="xs:int"/></xs:sequence></xs:complexType></xs:element>
      </xs:schema></types>
      <message name="In"><part name="parameters" element="tns:Op"/></message>
      <message name="Out"><part name="parameters" element="tns:OpResult"/></message>
      <portType name="P"><operation name="Op"><input message="tns:In"/><output message="tns:Out"/></operation></portType>
      <binding name="B" type="tns:P"><soap:binding style="document" transport="http://schemas.xmlsoap.org/soap/http"/>
        <operation name="Op"><soap:operation soapAction="urn:p/Op"/><input><soap:body use="literal"/></input><output><soap:body use="literal"/></output></operation></binding>
      <service name="S"><port name="PT" binding="tns:B"><soap:address location="http://localhost/s"/></port></service>
    </definitions>
    """
        .formatted(schema, requestChildren);
  }

  private static String generate(String wsdl, boolean lenient, Path dir) throws IOException {
    Path file = dir.resolve("t.wsdl");
    Files.writeString(file, wsdl, StandardCharsets.UTF_8);
    new wsdl2plsql(file.toString(), "pk_t", dir.resolve("out").toString(), NONE, NONE, 0, false)
        .withLenient(lenient)
        .run();
    return Files.readString(dir.resolve("out/PK_T.sql"), StandardCharsets.UTF_8);
  }

  @Test
  void aChoiceBecomesOptionalParametersSoOnlyTheChosenOneIsSent(@TempDir Path dir)
      throws IOException {
    String body =
        generate(
            wsdl(
                "",
                "<xs:choice><xs:element name=\"a\" type=\"xs:int\"/><xs:element name=\"b\" type=\"xs:string\"/></xs:choice>"),
            false,
            dir);

    assertThat(body).contains("IF wp_a IS NOT NULL THEN").contains("IF wp_b IS NOT NULL THEN");
  }

  @Test
  void aSequenceNestedInAChoiceIsFlattenedAndOptional(@TempDir Path dir) throws IOException {
    String body =
        generate(
            wsdl(
                "",
                "<xs:choice><xs:element name=\"a\" type=\"xs:int\"/><xs:sequence><xs:element name=\"b\" type=\"xs:int\"/><xs:element name=\"c\" type=\"xs:int\"/></xs:sequence></xs:choice>"),
            false,
            dir);

    assertThat(body)
        .contains("IF wp_a IS NOT NULL THEN")
        .contains("IF wp_b IS NOT NULL THEN")
        .contains("IF wp_c IS NOT NULL THEN");
  }

  @Test
  void aWildcardIsRejectedWithAnExplanation(@TempDir Path dir) {
    assertThatThrownBy(() -> generate(wsdl("", "<xs:sequence><xs:any/></xs:sequence>"), false, dir))
        .rootCause()
        .isInstanceOf(ParsingException.class)
        .hasMessageContaining("xs:any")
        .hasMessageContaining("--lenient");
    assertThat(dir.resolve("out/PK_T.sql")).doesNotExist();
  }

  private static final String TYPE_WITH_ATTRIBUTES =
      "<xs:complexType name=\"T\"><xs:sequence><xs:element name=\"v\" type=\"xs:int\"/></xs:sequence>"
          + "<xs:attribute name=\"id\" type=\"xs:string\"/><xs:attribute name=\"n\" type=\"xs:int\"/></xs:complexType>";

  @Test
  void attributesBecomeFieldsAndAreWrittenIntoTheOpeningTagWhenSet(@TempDir Path dir)
      throws IOException {
    String body =
        generate(
            wsdl(
                TYPE_WITH_ATTRIBUTES,
                "<xs:sequence><xs:element name=\"t\" type=\"tns:T\"/></xs:sequence>"),
            false,
            dir);
    String spec = Files.readString(dir.resolve("out/PK_T_spc.sql"), StandardCharsets.UTF_8);

    assertThat(spec).contains("m_attr_id CLOB").contains("m_attr_n INTEGER").contains("-- @id");
    assertThat(body)
        .contains("'<tns:t' || CASE WHEN wp_t.m_attr_id IS NOT NULL THEN ' id=\"'")
        .contains("CASE WHEN wp_t.m_attr_n IS NOT NULL THEN ' n=\"'")
        .contains("'</tns:t>'");
  }

  @Test
  void anAttributeOnTheMessageElementItselfIsRejected(@TempDir Path dir) {
    assertThatThrownBy(() ->
            generate(
                wsdl(
                    "",
                    "<xs:sequence><xs:element name=\"a\" type=\"xs:int\"/></xs:sequence><xs:attribute name=\"flag\" type=\"xs:string\"/>"),
                false,
                dir))
        .rootCause()
        .isInstanceOf(ParsingException.class)
        .hasMessageContaining("attribute 'flag'")
        .hasMessageContaining("message element");
  }

  @Test
  void lenientModeGeneratesWithoutTheUnsupportedConstruct(@TempDir Path dir) throws IOException {
    String body =
        generate(
            wsdl(
                "", "<xs:sequence><xs:element name=\"a\" type=\"xs:int\"/><xs:any/></xs:sequence>"),
            true,
            dir);

    assertThat(body).contains("wp_a");
  }

  @Test
  void aRepeatingGroupIsRejected(@TempDir Path dir) {
    assertThatThrownBy(() ->
            generate(
                wsdl(
                    "",
                    "<xs:sequence><xs:sequence maxOccurs=\"unbounded\"><xs:element name=\"a\" type=\"xs:int\"/></xs:sequence></xs:sequence>"),
                false,
                dir))
        .rootCause()
        .isInstanceOf(ParsingException.class)
        .hasMessageContaining("repeating");
  }
}
