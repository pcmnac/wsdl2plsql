package io.github.pcmnac.wsdl2plsql;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Regenerates every example under {@code examples/} and checks that the committed {@code
 * generated/} folder is up to date, so the documentation never shows output the tool no longer
 * produces.
 *
 * <p>After an intended change, regenerate with {@code scripts/regenerate-examples.sh}.
 */
class ExamplesTest {

  private static final String[] NONE = new String[0];

  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "calculator, calculator.wsdl, pk_calculator",
    "calculator-soap12, calculator-soap12.wsdl, pk_calculator_soap12",
    "bookstore, bookstore.wsdl, pk_bookstore",
    "weather-rpc, weather.wsdl, pk_weather",
    "contacts-asmx, contacts.wsdl, pk_contacts"
  })
  void committedOutputMatchesTheGenerator(String dir, String wsdl, String pkg, @TempDir Path out)
      throws IOException {
    Path example = Path.of("examples", dir);

    new wsdl2plsql(example.resolve(wsdl).toString(), pkg, out.toString(), NONE, NONE, 0, false)
        .run();

    Path committed = example.resolve("generated");
    try (var files = Files.list(out)) {
      files.forEach(generated -> {
        try {
          assertThat(Files.readString(generated, StandardCharsets.UTF_8))
              .as(generated.getFileName().toString())
              .isEqualTo(
                  Files.readString(
                      committed.resolve(generated.getFileName()), StandardCharsets.UTF_8));
        } catch (IOException e) {
          throw new java.io.UncheckedIOException(e);
        }
      });
    }
    try (var files = Files.list(committed)) {
      assertThat(files.count()).isEqualTo(3);
    }
  }
}
