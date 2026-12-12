package io.github.pcmnac.wsdl2plsql.type;

import io.github.pcmnac.wsdl2plsql.Context;

public abstract class DerivedSymbol extends Symbol {
  private ElementInfo element;

  public DerivedSymbol(Context context, ElementInfo element) {
    super(context);
    this.element = element;
  }

  public ElementInfo getElement() {
    return element;
  }

  public void setElement(ElementInfo element) {
    this.element = element;
  }
}
