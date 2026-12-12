package io.github.pcmnac.wsdl2plsql.type;

import com.predic8.schema.Element;
import groovy.namespace.QName;
import io.github.pcmnac.wsdl2plsql.util.K;
import java.util.ArrayList;
import java.util.List;

/**
 * Stands in for an {@code xs:any} wildcard: a CLOB that carries XML as it is. In a request the
 * value is inserted without a wrapping element; in a response it receives the child elements of the
 * enclosing element that no other field claimed.
 */
public class RawXmlElement extends Element {
  private final List<String> siblings = new ArrayList<>();

  public RawXmlElement(String name) {
    setName(name);
    setType(new QName(K.Uri.XML_SCHEMA, "anyType"));
    setMinOccurs("0");
    setMaxOccurs("1");
  }

  /** Local names of the elements next to the wildcard, which it must not swallow in a response. */
  public List<String> getSiblings() {
    return siblings;
  }
}
