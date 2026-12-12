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
  void facetsBecomeInputChecks(@TempDir Path dir) throws IOException {
    String body =
        generate(
            wsdl(
                """
                <xs:simpleType name="Code"><xs:restriction base="xs:string">
                  <xs:minLength value="2"/><xs:maxLength value="5"/><xs:pattern value="[A-Z]+"/>
                </xs:restriction></xs:simpleType>
                <xs:simpleType name="Qty"><xs:restriction base="xs:int">
                  <xs:minInclusive value="1"/><xs:maxExclusive value="100"/>
                </xs:restriction></xs:simpleType>
                """,
                "<xs:sequence><xs:element name=\"code\" type=\"tns:Code\"/><xs:element name=\"qty\" type=\"tns:Qty\"/></xs:sequence>"),
            false,
            dir);

    assertThat(body)
        .contains("IF LENGTH(wp_code) < 2 THEN")
        .contains("IF LENGTH(wp_code) > 5 THEN")
        .contains("NOT REGEXP_LIKE(wp_code, '^(([A-Z]+))$')")
        .contains("IF wp_qty < 1 THEN")
        .contains("IF wp_qty >= 100 THEN")
        .contains("RAISE_APPLICATION_ERROR(-20002, 'wp_qty must be >= 1.');");
  }

  @Test
  void aPatternOracleCannotExpressIsLeftToTheServer(@TempDir Path dir) throws IOException {
    String body =
        generate(
            wsdl(
                "<xs:simpleType name=\"L\"><xs:restriction base=\"xs:string\"><xs:pattern value=\"\\p{L}+\"/></xs:restriction></xs:simpleType>",
                "<xs:sequence><xs:element name=\"x\" type=\"tns:L\"/></xs:sequence>"),
            false,
            dir);

    assertThat(body).doesNotContain("REGEXP_LIKE");
  }

  @Test
  void listAndUnionTypesAreSentAsText(@TempDir Path dir) throws IOException {
    String body =
        generate(
            wsdl(
                """
                <xs:simpleType name="Ids"><xs:list itemType="xs:int"/></xs:simpleType>
                <xs:simpleType name="Either"><xs:union memberTypes="xs:int xs:string"/></xs:simpleType>
                """,
                "<xs:sequence><xs:element name=\"ids\" type=\"tns:Ids\"/><xs:element name=\"either\" type=\"tns:Either\"/></xs:sequence>"),
            false,
            dir);

    assertThat(body).contains("wp_ids IN CLOB").contains("wp_either IN CLOB");
  }

  @Test
  void anInlineAttributeTypeAndAttributeReferencesAreSupported(@TempDir Path dir)
      throws IOException {
    String body =
        generate(
            wsdl(
                "<xs:attribute name=\"flag\" type=\"xs:boolean\"/>"
                    + "<xs:complexType name=\"Item\"><xs:sequence><xs:element name=\"v\" type=\"xs:int\"/></xs:sequence>"
                    + "<xs:attribute name=\"kind\"><xs:simpleType><xs:restriction base=\"xs:string\">"
                    + "<xs:enumeration value=\"a\"/><xs:enumeration value=\"b\"/></xs:restriction></xs:simpleType></xs:attribute>"
                    + "<xs:attribute ref=\"xml:lang\"/><xs:attribute ref=\"tns:flag\"/></xs:complexType>",
                "<xs:sequence><xs:element name=\"item\" type=\"tns:Item\"/></xs:sequence>"),
            false,
            dir);

    assertThat(body)
        .contains("m_attr_kind")
        .contains("m_attr_lang")
        .contains("m_attr_flag")
        .contains(" xml:lang=")
        .contains(" tns:flag=");
  }

  @Test
  void aRequiredNillableElementWithoutAValueIsSentAsXsiNil(@TempDir Path dir) throws IOException {
    String body =
        generate(
            wsdl(
                "",
                "<xs:sequence><xs:element name=\"a\" type=\"xs:int\" nillable=\"true\"/><xs:element name=\"b\" type=\"xs:int\"/></xs:sequence>"),
            false,
            dir);

    assertThat(body)
        .contains(
            "CASE WHEN wp_a IS NULL THEN '<tns:a xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xsi:nil=\"true\"/>'")
        .doesNotContain("CASE WHEN wp_b IS NULL");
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

  private static final String TYPE_WITH_ATTRIBUTES =
      "<xs:complexType name=\"T\"><xs:sequence><xs:element name=\"v\" type=\"xs:int\"/></xs:sequence>"
          + "<xs:attribute name=\"id\" type=\"xs:string\"/><xs:attribute name=\"n\" type=\"xs:int\"/></xs:complexType>";

  @Test
  void aWildcardInARequestBecomesARawXmlParameter(@TempDir Path dir) throws IOException {
    String body =
        generate(
            wsdl(
                "",
                "<xs:sequence><xs:element name=\"id\" type=\"xs:int\"/><xs:any minOccurs=\"0\" processContents=\"lax\"/></xs:sequence>"),
            false,
            dir);

    assertThat(body)
        .contains("wp_any IN CLOB")
        .contains("IF wp_any IS NOT NULL THEN")
        .contains("wl_request := wl_request || wp_any;");
  }

  @Test
  void aWildcardInsideAResponseTypeReadsTheElementsNoFieldClaimed(@TempDir Path dir)
      throws IOException {
    String body =
        generate(
            wsdl(
                    "<xs:complexType name=\"Box\"><xs:sequence><xs:element name=\"label\" type=\"xs:string\"/><xs:any minOccurs=\"0\"/></xs:sequence></xs:complexType>",
                    "<xs:sequence><xs:element name=\"a\" type=\"xs:int\"/></xs:sequence>")
                .replace(
                    "<xs:element name=\"x\" type=\"xs:int\"/>",
                    "<xs:element name=\"box\" type=\"tns:Box\"/>"),
            false,
            dir);

    assertThat(body).contains("*[not(local-name()=\"label\")]").contains(".getClobVal();");
  }

  @Test
  void aWildcardDirectlyInTheResponseIsRejected(@TempDir Path dir) {
    String wsdl =
        wsdl("", "<xs:sequence><xs:element name=\"a\" type=\"xs:int\"/></xs:sequence>")
            .replace("<xs:element name=\"x\" type=\"xs:int\"/>", "<xs:any minOccurs=\"0\"/>");
    assertThatThrownBy(() -> generate(wsdl, false, dir))
        .isInstanceOf(ParsingException.class)
        .hasMessageContaining("xs:any")
        .hasMessageContaining("--lenient");
  }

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
        .isInstanceOf(ParsingException.class)
        .hasMessageContaining("repeating");
  }

  @Test
  void digitsFacetsBecomeInputChecks(@TempDir Path dir) throws IOException {
    String body =
        generate(
            wsdl(
                """
                <xs:simpleType name="Money"><xs:restriction base="xs:decimal">
                  <xs:totalDigits value="8"/><xs:fractionDigits value="2"/>
                </xs:restriction></xs:simpleType>
                """,
                "<xs:sequence><xs:element name=\"price\" type=\"tns:Money\"/></xs:sequence>"),
            false,
            dir);

    assertThat(body)
        .contains("> 8 THEN")
        .contains("wp_price <> ROUND(wp_price, 2)")
        .contains("wp_price must have at most 2 decimal places.");
  }

  @Test
  void aNamedGroupReferenceIsExpandedInPlace(@TempDir Path dir) throws IOException {
    String body =
        generate(
            wsdl(
                """
                <xs:group name="Person"><xs:sequence>
                  <xs:element name="first" type="xs:string"/>
                  <xs:element name="last" type="xs:string" minOccurs="0"/>
                </xs:sequence></xs:group>
                """,
                "<xs:sequence><xs:group ref=\"tns:Person\"/><xs:element name=\"age\" type=\"xs:int\"/></xs:sequence>"),
            false,
            dir);

    assertThat(body).contains("wp_first").contains("wp_last").contains("wp_age");
  }

  @Test
  void aGroupReferenceAsTheWholeContentIsExpanded(@TempDir Path dir) throws IOException {
    String body =
        generate(
            wsdl(
                "<xs:group name=\"G\"><xs:sequence><xs:element name=\"only\" type=\"xs:string\"/></xs:sequence></xs:group>",
                "<xs:group ref=\"tns:G\"/>"),
            false,
            dir);

    assertThat(body).contains("wp_only");
  }

  @Test
  void aGroupReferenceToAMissingGroupIsRejected(@TempDir Path dir) {
    assertThatThrownBy(() ->
            generate(
                wsdl("", "<xs:sequence><xs:group ref=\"tns:Nope\"/></xs:sequence>"), false, dir))
        .isInstanceOf(ParsingException.class);
  }

  private static final String MONEY =
      """
      <xs:complexType name="Money"><xs:simpleContent>
        <xs:extension base="xs:decimal"><xs:attribute name="currency" type="xs:string"/></xs:extension>
      </xs:simpleContent></xs:complexType>
      """;

  @Test
  void simpleContentBecomesAValueFieldWrittenAsTheElementText(@TempDir Path dir)
      throws IOException {
    String body =
        generate(
            wsdl(
                MONEY,
                "<xs:sequence><xs:element name=\"price\" type=\"tns:Money\"/></xs:sequence>"),
            false,
            dir);

    assertThat(body)
        .contains("m_value")
        .contains("m_attr_currency")
        .contains("wp_price.m_value")
        .contains("'<tns:price' || CASE WHEN wp_price.m_attr_currency IS NOT NULL");
  }

  @Test
  void simpleContentIsReadBackFromAResponse(@TempDir Path dir) throws IOException {
    String wsdl =
        wsdl(MONEY, "<xs:sequence><xs:element name=\"a\" type=\"xs:int\"/></xs:sequence>")
            .replace(
                "<xs:element name=\"OpResult\"><xs:complexType><xs:sequence><xs:element name=\"x\" type=\"xs:int\"/>",
                "<xs:element name=\"OpResult\"><xs:complexType><xs:sequence><xs:element name=\"x\" type=\"tns:Money\"/>");
    String body = generate(wsdl, false, dir);

    assertThat(body).contains("-- extract the text of").contains("-- extract attribute currency");
  }

  @Test
  void simpleContentOnTheMessageElementItselfIsRejected(@TempDir Path dir) {
    String wsdl =
        wsdl(MONEY, "<xs:sequence/>")
            .replace(
                "<xs:element name=\"Op\"><xs:complexType><xs:sequence/></xs:complexType></xs:element>",
                "<xs:element name=\"Op\" type=\"tns:Money\"/>");
    assertThatThrownBy(() -> generate(wsdl, false, dir))
        .isInstanceOf(ParsingException.class)
        .hasMessageContaining("simple content");
  }

  private static String encodedWsdl() {
    return wsdl("", "<xs:sequence><xs:element name=\"a\" type=\"xs:int\"/></xs:sequence>")
        .replace(
            "<soap:body use=\"literal\"/>", "<soap:body use=\"encoded\" namespace=\"urn:p\"/>");
  }

  @Test
  void anEncodedOperationIsRejectedBecauseTheServerWouldRefuseLiteralXml(@TempDir Path dir) {
    assertThatThrownBy(() -> generate(encodedWsdl(), false, dir))
        .isInstanceOf(ParsingException.class)
        .hasMessageContaining("use=\"encoded\"");
  }

  @Test
  void leniencySkipsAnEncodedOperation(@TempDir Path dir) throws IOException {
    String body = generate(encodedWsdl(), true, dir);

    assertThat(body).doesNotContain("fc_op");
  }
}
