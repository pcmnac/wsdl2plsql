package io.github.pcmnac.wsdl2plsql.type;

import io.github.pcmnac.wsdl2plsql.Context;
import io.github.pcmnac.wsdl2plsql.util.U;

public class PreDefinedParameter extends Symbol {
  private String name;
  private String type;
  private String scope;

  public PreDefinedParameter(Context context, String name, String type, String scope) {
    super(context);
    this.name = name;
    this.type = type;
    this.scope = scope;
  }

  public String decl() {
    return String.format("%s %s", name(), type);
  }

  public String name() {
    return U.toPlIdentifier(
        getContext()
            .getSymbolNameEmitter()
            .param("", name, Parameter.Direction.IN, false, null, scope),
        null,
        scope);
  }
}
