package io.github.pcmnac.wsdl2plsql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** SOAP 1.1 and 1.2 clients: envelope namespace, content type and the choice of version. */
class SoapVersionTest {

  private static final String NS_11 = "http://schemas.xmlsoap.org/soap/envelope/";
  private static final String NS_12 = "http://www.w3.org/2003/05/soap-envelope";
  private static final String[] NONE = new String[0];

  private static String generate(String wsdlResource, String version, Path out)
      throws IOException, URISyntaxException {
    Path wsdl = Path.of(SoapVersionTest.class.getResource(wsdlResource).toURI());
    new wsdl2plsql(wsdl.toString(), "pk_t", out.toString(), NONE, NONE, 0, false)
        .withSoapVersion(version)
        .run();
    return Files.readString(out.resolve("PK_T.sql"), StandardCharsets.UTF_8);
  }

  @Test
  void aSoap12OnlyWsdlGeneratesAnEnvelopeInTheSoap12Namespace(@TempDir Path out) throws Exception {
    String body = generate("/soap12-only.wsdl", null, out);

    assertThat(body).contains("xmlns:soapenv=\"" + NS_12 + "\"").doesNotContain(NS_11);
    assertThat(body).contains("application/soap+xml; charset=utf-8; action=");
    assertThat(body).doesNotContain("'SOAPAction'").doesNotContain("'text/xml; charset=utf-8'");
    assertThat(body).contains("soapenv:Code/soapenv:Value").contains("soapenv:Reason/soapenv:Text");
  }

  @Test
  void aSoap11OnlyWsdlStillGeneratesTheClassicEnvelope(@TempDir Path out) throws Exception {
    String body = generate("/sample-service.wsdl", null, out);

    assertThat(body).contains("=\"" + NS_11 + "\"").doesNotContain(NS_12);
    assertThat(body).contains("'text/xml; charset=utf-8'").contains("'SOAPAction'");
    assertThat(body).contains("faultcode").doesNotContain("application/soap+xml");
  }

  @Test
  void withBothBindingsTheNewestVersionWinsUnlessAskedOtherwise(@TempDir Path out)
      throws Exception {
    assertThat(generate("/dual-binding.wsdl", null, out.resolve("auto")))
        .contains(NS_12)
        .doesNotContain(NS_11);
    assertThat(generate("/dual-binding.wsdl", "1.2", out.resolve("v12"))).contains(NS_12);
    assertThat(generate("/dual-binding.wsdl", "1.1", out.resolve("v11")))
        .contains(NS_11)
        .doesNotContain(NS_12);
  }

  @Test
  void askingForAVersionTheWsdlDoesNotDeclareFailsInsteadOfFallingBack(@TempDir Path out) {
    assertThatThrownBy(() -> generate("/sample-service.wsdl", "1.2", out))
        .isInstanceOf(io.github.pcmnac.wsdl2plsql.exception.ParsingException.class)
        .hasMessageContaining("no SOAP 1.2 binding");
    assertThat(out.resolve("PK_T.sql")).doesNotExist();
  }

  @Test
  void anUnknownVersionIsRejected() {
    assertThatThrownBy(
            () -> new wsdl2plsql("x", "pk", "o", NONE, NONE, 0, false).withSoapVersion("2.0"))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
