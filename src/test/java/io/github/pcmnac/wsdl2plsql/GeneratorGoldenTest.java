package io.github.pcmnac.wsdl2plsql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Runs the whole generator (the same code path as the command line) on the sample WSDL and compares
 * the three generated files with the golden files in {@code src/test/resources/golden}.
 *
 * <p>To refresh the golden files after an intended change, run the generator by hand (see the
 * README) and copy the three {@code PK_CALC*.sql} files there.
 */
class GeneratorGoldenTest {

  private static final String[] NONE = new String[0];

  @Test
  void generatesTheExpectedPlSqlForTheSampleWsdl(@TempDir Path out)
      throws IOException, URISyntaxException {
    Path wsdl = Path.of(getClass().getResource("/sample-service.wsdl").toURI());

    new wsdl2plsql(wsdl.toString(), "pk_calc", out.toString(), NONE, NONE, 0, false).run();

    for (String name : new String[] {"PK_CALC_spc.sql", "PK_CALC.sql", "PK_CALC_test.sql"}) {
      assertThat(Files.readString(out.resolve(name), StandardCharsets.UTF_8))
          .as(name)
          .isEqualTo(golden(name));
    }
  }

  @Test
  void anInputThatIsNotAWsdlFailsInsteadOfGeneratingCode(@TempDir Path out) throws IOException {
    Path notWsdl = out.resolve("broken.wsdl");
    Files.writeString(notWsdl, "<definitions><unclosed>", StandardCharsets.UTF_8);

    assertThatThrownBy(() ->
            new wsdl2plsql(notWsdl.toString(), "pk_x", out.toString(), NONE, NONE, 0, false).run())
        .isInstanceOf(RuntimeException.class);
    assertThat(out.resolve("PK_X.sql")).doesNotExist();
  }

  private static String golden(String name) throws IOException {
    try (InputStream in = GeneratorGoldenTest.class.getResourceAsStream("/golden/" + name)) {
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
  }
}
