package io.github.pcmnac.wsdl2plsql.type;

import io.github.pcmnac.wsdl2plsql.Context;

public abstract class Type extends Symbol implements Identifiable<String> {

  public Type(Context context) {
    super(context);
  }

  public abstract String decl(int indent);

  public abstract String forwardDecl();

  public abstract String comments();
}
