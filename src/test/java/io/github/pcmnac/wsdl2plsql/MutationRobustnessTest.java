package io.github.pcmnac.wsdl2plsql;

import static org.assertj.core.api.Assertions.fail;

import io.github.pcmnac.wsdl2plsql.exception.ParsingException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

/**
 * Damaged WSDLs (an element or attribute removed at random, with a fixed seed so a failure repeats)
 * must either generate or be refused with a {@link ParsingException} that says why. Any other
 * exception is a crash on malformed input.
 */
class MutationRobustnessTest {

  private static final String[] NONE = new String[0];

  /**
   * {@code -Dmutations=N} and {@code -Dmutation.seed=S} widen the search (see the fuzz workflow).
   */
  private static final int MUTATIONS_PER_FILE = Integer.getInteger("mutations", 100);

  private static final long SEED = Long.getLong("mutation.seed", 42L);

  private static final List<Path> CORPUS =
      List.of(
          Path.of("examples/calculator/calculator.wsdl"),
          Path.of("examples/calculator-soap12/calculator-soap12.wsdl"),
          Path.of("examples/bookstore/bookstore.wsdl"),
          Path.of("examples/weather-rpc/weather.wsdl"),
          Path.of("src/test/resources/dual-binding.wsdl"));

  @Test
  void aDamagedWsdlIsRefusedCleanlyNeverACrash(@TempDir Path dir) throws Exception {
    List<String> crashes = new ArrayList<>();
    for (Path source : CORPUS) {
      String original = Files.readString(source, StandardCharsets.UTF_8);
      Random random = new Random(SEED);
      for (int i = 0; i < MUTATIONS_PER_FILE; i++) {
        String mutated = mutate(original, random);
        Path wsdl = dir.resolve("m.wsdl");
        Files.writeString(wsdl, mutated, StandardCharsets.UTF_8);
        try {
          new wsdl2plsql(
                  wsdl.toString(), "pk_m", dir.resolve("out" + i).toString(), NONE, NONE, 0, false)
              .withLenient(i % 2 == 0)
              .run();
        } catch (RuntimeException | StackOverflowError e) {
          Throwable root = e;
          boolean refused = false;
          for (Throwable t = e; t != null; t = t.getCause()) {
            refused |= t instanceof ParsingException;
            root = t;
          }
          if (refused) {
            continue; // refused with a reason: fine
          }
          StackTraceElement at = root.getStackTrace().length > 0 ? root.getStackTrace()[0] : null;
          Path keep = Path.of("target", "mutation-failures");
          Files.createDirectories(keep);
          Path saved = keep.resolve(source.getFileName() + "." + i + ".wsdl");
          Files.writeString(saved, mutated, StandardCharsets.UTF_8);
          crashes.add(
              source.getFileName()
                  + " #"
                  + i
                  + ": "
                  + root
                  + " at "
                  + at
                  + " (saved "
                  + saved
                  + ")");
        }
      }
    }
    if (!crashes.isEmpty()) {
      fail(
          crashes.size()
              + " damaged WSDLs crashed the generator (seed "
              + SEED
              + "):\n"
              + String.join("\n", crashes));
    }
  }

  private static String mutate(String xml, Random random) throws Exception {
    DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setNamespaceAware(true);
    factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
    factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
    Document doc = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));

    List<Element> elements = new ArrayList<>();
    collect(doc.getDocumentElement(), elements);
    Element target = elements.get(random.nextInt(elements.size()));
    if (target.getParentNode() instanceof Element && random.nextBoolean()) {
      target.getParentNode().removeChild(target);
    } else if (target.hasAttributes()) {
      target.removeAttributeNode(
          (org.w3c.dom.Attr)
              target.getAttributes().item(random.nextInt(target.getAttributes().getLength())));
    } else if (target.getParentNode() instanceof Element) {
      target.getParentNode().removeChild(target);
    }

    Transformer transformer = TransformerFactory.newInstance().newTransformer();
    transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");
    StringWriter out = new StringWriter();
    transformer.transform(new DOMSource(doc), new StreamResult(out));
    return out.toString();
  }

  private static void collect(Node node, List<Element> out) {
    NodeList children = node.getChildNodes();
    for (int i = 0; i < children.getLength(); i++) {
      if (children.item(i) instanceof Element e) {
        out.add(e);
        collect(e, out);
      }
    }
  }
}
