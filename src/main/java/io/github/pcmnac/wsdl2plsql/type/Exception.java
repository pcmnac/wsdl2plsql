package io.github.pcmnac.wsdl2plsql.type;

import io.github.pcmnac.wsdl2plsql.Context;
import io.github.pcmnac.wsdl2plsql.type.def.ITypeDef;
import io.github.pcmnac.wsdl2plsql.util.U;
import javax.xml.namespace.QName;

/**
 * @author 04343650413
 */
public class Exception extends DerivedSymbol implements Identifiable<String> {
  private ITypeDef type;

  private Integer number;

  public Exception(Context context, ElementInfo element) {
    super(context, element);
  }

  public ITypeDef getType() {
    return type;
  }

  public void setType(ITypeDef type) {
    this.type = type;
  }

  public Integer getNumber() {
    return number;
  }

  public void setNumber(Integer number) {
    this.number = number;
  }

  public String decl() {
    return name() + " " + getContext().getKeywordEmitter().exception();
  }

  public String var() {
    return varName() + " " + getType().emit();
  }

  public String varName() {
    String prefix = getContext().getPrefix(getElement().getNamespace());
    String name =
        U.toPlIdentifier(
            getContext()
                .getSymbolNameEmitter()
                .exceptionVar(prefix, getElement().getName(), getType()),
            null);

    return name;
  }

  public String name() {
    String prefix = getContext().getPrefix(getElement().getNamespace());
    return U.toPlIdentifier(
        getContext().getSymbolNameEmitter().exception(prefix, getElement().getName(), getType()),
        null);
  }

  public String comments() {
    return new QName(
            getElement().getNamespace(),
            getElement().getName(),
            getContext().getPrefix(getElement().getNamespace()))
        .toString();
  }

  @Override
  public String getId() {
    return getElement().getNamespace() + "/" + getElement().getName();
  }
}
