package io.github.pcmnac.wsdl2plsql.type;

import com.predic8.schema.Element;
import io.github.pcmnac.wsdl2plsql.exception.ParsingException;

/**
 * @author 04343650413
 */
public class ElementInfo {
  private String name;

  private String namespace;

  private boolean optional;

  private boolean attribute;
  private boolean textContent;

  private boolean rawXml;

  private boolean nillable;

  private String xmlName;

  private java.util.List<String> rawSiblings = java.util.List.of();

  public ElementInfo(String name) {
    this(name, null);
  }

  public ElementInfo(String name, String namespace) {
    if (name == null) {
      throw new ParsingException("An element or attribute of the WSDL has no name.");
    }
    this.name = name;
    this.namespace = namespace;
  }

  public ElementInfo(Element element) {
    // this(element.getName(), (element.getSchema() != null &&
    // element.getSchema().getElementFormDefault()
    // .equals("qualified")) ? element.getSchema().getTargetNamespace() : null);

    this(element.getName());

    if (element.getSchema() != null) {
      if (element.isToplevel()) // element.getSchema().getElement(element.getQname()) != null)
      {
        setNamespace(element.getSchema().getTargetNamespace());
      } else {
        if (element.getSchema().getElementFormDefault().equals("qualified")
            || "qualified".equals(element.getForm())) {
          setNamespace(element.getSchema().getTargetNamespace());
        }
      }
    }

    // setNamespace((element.getSchema() != null &&
    // element.getSchema().getElementFormDefault().equals("qualified"))
    // ? element
    // .getSchema().getTargetNamespace() : null);

    setOptional(Integer.parseInt(element.getMinOccurs()) == 0);
    this.nillable = element.isNillable();

    if (element instanceof RawXmlElement raw) {
      this.rawXml = true;
      this.rawSiblings = raw.getSiblings();
    }
  }

  /** The name as written in the XML (with its prefix for a namespace-qualified attribute). */
  public String getXmlName() {
    return xmlName != null ? xmlName : name;
  }

  public void setXmlName(String xmlName) {
    this.xmlName = xmlName;
  }

  /** True when the schema declares {@code nillable="true"}. */
  public boolean isNillable() {
    return nillable;
  }

  /** True for an {@code xs:any} wildcard, carried as raw XML in a CLOB. */
  public boolean isRawXml() {
    return rawXml;
  }

  /** For a raw XML field: local names of the sibling elements, left out when reading a response. */
  public java.util.List<String> getRawSiblings() {
    return rawSiblings;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getNamespace() {
    return namespace;
  }

  public void setNamespace(String namespace) {
    this.namespace = namespace;
  }

  /** True for an XML attribute of the owning element rather than a child element. */
  public boolean isAttribute() {
    return attribute;
  }

  public void setAttribute(boolean attribute) {
    this.attribute = attribute;
  }

  /** True for the text of an element with simple content (text plus attributes). */
  public boolean isTextContent() {
    return textContent;
  }

  public void setTextContent(boolean textContent) {
    this.textContent = textContent;
  }

  public boolean isOptional() {
    return optional;
  }

  public void setOptional(boolean optional) {
    this.optional = optional;
  }

  @Override
  public String toString() {
    return (getNamespace() != null ? "{" + getNamespace() + "}" : "") + getName();
  }
}
