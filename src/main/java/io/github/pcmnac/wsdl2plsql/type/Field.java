package io.github.pcmnac.wsdl2plsql.type;

import io.github.pcmnac.wsdl2plsql.Context;
import io.github.pcmnac.wsdl2plsql.type.def.ITypeDef;
import io.github.pcmnac.wsdl2plsql.util.U;
import javax.xml.namespace.QName;

public class Field extends DerivedSymbol {
  private ITypeDef type;
  private RecordType owner;

  public Field(Context context, RecordType owner, ElementInfo element) {
    super(context, element);
    this.owner = owner;
  }

  public RecordType getOwner() {
    return owner;
  }

  public void setOwner(RecordType owner) {
    this.owner = owner;
  }

  public ITypeDef getType() {
    return type;
  }

  public void setType(ITypeDef type) {
    this.type = type;
  }

  public String decl() {
    return name() + " " + getType().emit();
  }

  public String name() {
    String prefix = getContext().getPrefix(getElement().getNamespace());
    return U.toPlIdentifier(
        getContext()
            .getSymbolNameEmitter()
            .field(
                prefix,
                (getElement().isAttribute() ? "attr_" : "") + getElement().getName(),
                getType(),
                getOwner().getId()),
        null,
        getOwner().getId());
  }

  public String comments() {
    if (getElement().isTextContent()) {
      return "text content";
    }
    if (getElement().isAttribute()) {
      return "@" + getElement().getName();
    }
    return new QName(
            getElement().getNamespace(),
            getElement().getName(),
            getContext().getPrefix(getElement().getNamespace()))
        .toString();
  }
}
