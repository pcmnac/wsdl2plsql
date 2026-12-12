package io.github.pcmnac.wsdl2plsql.type;

import io.github.pcmnac.wsdl2plsql.Context;

public abstract class Symbol {
  private Context context;

  public Symbol(Context context) {
    this.context = context;
  }

  public Context getContext() {
    return context;
  }

  public void setContext(Context context) {
    this.context = context;
  }
}
