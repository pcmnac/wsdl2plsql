package io.github.pcmnac.wsdl2plsql;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A response with several child elements is returned as one record. */
class MultiElementResponseTest {

  private static final String WSDL =
      """
      <?xml version="1.0"?>
      <definitions xmlns="http://schemas.xmlsoap.org/wsdl/" xmlns:soap="http://schemas.xmlsoap.org/wsdl/soap/"
          xmlns:tns="urn:p" xmlns:xs="http://www.w3.org/2001/XMLSchema" targetNamespace="urn:p">
        <types><xs:schema targetNamespace="urn:p" elementFormDefault="qualified">
          <xs:element name="Op"><xs:complexType><xs:sequence><xs:element name="a" type="xs:int"/></xs:sequence></xs:complexType></xs:element>
          <xs:element name="OpResult"><xs:complexType><xs:sequence>
            <xs:element name="count" type="xs:int"/>
            <xs:element name="label" type="xs:string"/>
            <xs:element name="tag" type="xs:string" maxOccurs="unbounded"/>
          </xs:sequence></xs:complexType></xs:element>
        </xs:schema></types>
        <message name="In"><part name="parameters" element="tns:Op"/></message>
        <message name="Out"><part name="parameters" element="tns:OpResult"/></message>
        <portType name="P"><operation name="Op"><input message="tns:In"/><output message="tns:Out"/></operation></portType>
        <binding name="B" type="tns:P"><soap:binding style="document" transport="http://schemas.xmlsoap.org/soap/http"/>
          <operation name="Op"><soap:operation soapAction="urn:p/Op"/><input><soap:body use="literal"/></input><output><soap:body use="literal"/></output></operation></binding>
        <service name="S"><port name="PT" binding="tns:B"><soap:address location="http://localhost/s"/></port></service>
      </definitions>
      """;

  @Test
  void severalResponseElementsBecomeTheFieldsOfTheReturnedRecord(@TempDir Path dir)
      throws IOException {
    Path wsdl = dir.resolve("t.wsdl");
    Files.writeString(wsdl, WSDL, StandardCharsets.UTF_8);
    new wsdl2plsql(
            wsdl.toString(),
            "pk_t",
            dir.resolve("out").toString(),
            new String[0],
            new String[0],
            0,
            false)
        .run();

    String spec = Files.readString(dir.resolve("out/PK_T_spc.sql"), StandardCharsets.UTF_8);
    String body = Files.readString(dir.resolve("out/PK_T.sql"), StandardCharsets.UTF_8);

    assertThat(spec)
        .contains("TYPE tp_rc_op_result IS RECORD")
        .contains("m_count INTEGER")
        .contains("m_label CLOB")
        .contains("m_tag tp_va_string")
        .contains("RETURN tp_rc_op_result;");
    assertThat(body)
        .contains("wl_result.m_count :=")
        .contains("wl_result.m_label :=")
        .contains("wl_result.m_tag")
        .contains("RETURN wl_result;");
  }
}
