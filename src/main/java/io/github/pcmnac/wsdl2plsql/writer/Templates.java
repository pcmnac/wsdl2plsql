package io.github.pcmnac.wsdl2plsql.writer;

import com.github.mustachejava.DefaultMustacheFactory;
import com.github.mustachejava.Mustache;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Renders the Mustache templates under {@code src/main/resources}. Text that is the same for every
 * WSDL (the helper procedures, the client configuration) lives in templates; code that follows the
 * shape of the WSDL is still built by the writers.
 */
final class Templates {
  private Templates() {}

  static String render(String resource, Map<String, Object> variables) {
    try (InputStream stream = Templates.class.getClassLoader().getResourceAsStream(resource)) {
      if (stream == null) {
        throw new IllegalStateException("Missing template " + resource);
      }
      Mustache template =
          new DefaultMustacheFactory()
              .compile(new InputStreamReader(stream, StandardCharsets.UTF_8), resource);
      return template.execute(new StringWriter(), variables).toString();
    } catch (IOException e) {
      throw new IllegalStateException("Cannot render template " + resource, e);
    }
  }
}
