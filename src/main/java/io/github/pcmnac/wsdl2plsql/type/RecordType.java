package io.github.pcmnac.wsdl2plsql.type;

import com.predic8.schema.ComplexType;
import groovy.namespace.QName;
import io.github.pcmnac.wsdl2plsql.Context;
import io.github.pcmnac.wsdl2plsql.emitter.IKeywordEmitter;
import io.github.pcmnac.wsdl2plsql.exception.ParsingException;
import io.github.pcmnac.wsdl2plsql.type.def.XsdTypeDef;
import io.github.pcmnac.wsdl2plsql.util.K;
import io.github.pcmnac.wsdl2plsql.util.SB;
import io.github.pcmnac.wsdl2plsql.util.U;
import java.util.ArrayList;
import java.util.List;

public class RecordType extends Type {
  private List<Field> members = new ArrayList<Field>();

  private ComplexType complexType;

  public RecordType(Context context, ComplexType complexType) {
    super(context);
    this.complexType = complexType;
  }

  public ComplexType getComplexType() {
    return complexType;
  }

  /** The fields that are child elements (everything but the attributes). */
  public List<Field> getElementMembers() {
    List<Field> result = new ArrayList<Field>();
    for (Field field : members) {
      if (!field.getElement().isAttribute() && !field.getElement().isTextContent()) {
        result.add(field);
      }
    }
    return result;
  }

  /** The field holding the text of an element with simple content, or null. */
  public Field getTextMember() {
    for (Field field : members) {
      if (field.getElement().isTextContent()) {
        return field;
      }
    }
    return null;
  }

  /** The fields that are XML attributes of the record's element. */
  public List<Field> getAttributeMembers() {
    List<Field> result = new ArrayList<Field>();
    for (Field field : members) {
      if (field.getElement().isAttribute()) {
        result.add(field);
      }
    }
    return result;
  }

  public List<Field> getMembers() {
    return members;
  }

  @Override
  public String getId() {
    String namespace =
        complexType.getSchema() != null ? complexType.getSchema().getTargetNamespace() : "";
    if (complexType.getName() == null) {
      throw new ParsingException("A complex type of the WSDL has no name.");
    }
    return new QName(namespace, complexType.getName()).toString();
  }

  public Field getField(ElementInfo elementInfo) {
    Field result = null;

    for (Field field : getMembers()) {
      if (field.getElement().getName().equals(elementInfo.getName())) {
        result = field;
        break;
      }
    }

    return result;
  }

  @Override
  public String decl(int indent) {
    IKeywordEmitter ke = getContext().getKeywordEmitter();

    SB type = new SB();

    type.l(indent, "%s %s %s %s (", ke.type(), getName(), ke.is(), ke.record());

    if (getMembers().isEmpty()) {
      Field field = new Field(getContext(), this, new ElementInfo("id"));
      XsdTypeDef typeDef = new XsdTypeDef(getContext(), new QName(K.Uri.XML_SCHEMA, "string"));
      field.setType(typeDef);
      getMembers().add(field);
    }

    for (int i = 0; i < getMembers().size(); i++) {
      Field field = getMembers().get(i);

      type.l(indent + 1, "-- " + field.comments());
      type.a(indent + 1, field.decl());

      if (i < getMembers().size() - 1) {
        type.a(",");
      }
      type.l("");
    }

    type.l(indent, ");");

    return type.toString();
  }

  @Override
  public String forwardDecl() {
    return String.format("%s %s;", getContext().getKeywordEmitter().type(), getName());
  }

  @Override
  public String comments() {
    return getComplexType().getQname().toString();
  }

  private String getName() {
    ComplexType complexType = getComplexType();

    return U.toPlIdentifier(
        getContext()
            .getSymbolNameEmitter()
            .record(
                getContext().getPrefix(complexType.getQname().getNamespaceURI()),
                complexType.getQname().getLocalPart()));
  }
}
