package io.github.pcmnac.wsdl2plsql;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** What the generated HTTP client does around the call: configuration, bytes, status codes. */
class HttpClientTest {

  private static final String[] NONE = new String[0];

  private String[] generate(Path out) throws IOException, URISyntaxException {
    Path wsdl = Path.of(getClass().getResource("/sample-service.wsdl").toURI());
    new wsdl2plsql(wsdl.toString(), "pk_t", out.toString(), NONE, NONE, 0, false).run();
    return new String[] {
      Files.readString(out.resolve("PK_T_spc.sql"), StandardCharsets.UTF_8),
      Files.readString(out.resolve("PK_T.sql"), StandardCharsets.UTF_8)
    };
  }

  @Test
  void theSpecificationDeclaresTheSessionConfiguration(@TempDir Path out) throws Exception {
    String spec = generate(out)[0];

    assertThat(spec)
        .contains("PROCEDURE pr_set_timeout(wp_seconds IN INTEGER);")
        .contains("PROCEDURE pr_set_basic_auth(wp_user IN VARCHAR2, wp_password IN VARCHAR2);")
        .contains(
            "PROCEDURE pr_set_wallet(wp_path IN VARCHAR2, wp_password IN VARCHAR2 DEFAULT NULL);")
        .contains("PROCEDURE pr_set_header(wp_name IN VARCHAR2, wp_value IN VARCHAR2);")
        .contains("PROCEDURE pr_clear_headers;");
  }

  @Test
  void contentLengthCountsBytesAndTheBodyIsSentAsUtf8(@TempDir Path out) throws Exception {
    String body = generate(out)[1];

    assertThat(body)
        .contains("utl_i18n.string_to_raw(substr(wp_data, wl_i * 4000 + 1, 4000), 'AL32UTF8')")
        .contains("utl_http.set_body_charset('UTF-8')")
        .contains("utl_http.set_transfer_timeout(g_timeout)");
  }

  @Test
  void anHttpErrorThatIsNotASoapFaultIsReportedAndConnectionsAreReleased(@TempDir Path out)
      throws Exception {
    String body = generate(out)[1];

    assertThat(body)
        .contains("NOT BETWEEN 200 AND 299")
        .contains("utl_http.end_response(wl_response)")
        .contains("utl_http.end_request(wl_request)");
  }
}
