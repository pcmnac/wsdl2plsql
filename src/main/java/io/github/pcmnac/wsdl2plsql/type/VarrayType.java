package io.github.pcmnac.wsdl2plsql.type;

import io.github.pcmnac.wsdl2plsql.Context;
import io.github.pcmnac.wsdl2plsql.emitter.IKeywordEmitter;
import io.github.pcmnac.wsdl2plsql.type.def.ITypeDef;
import io.github.pcmnac.wsdl2plsql.util.SB;
import io.github.pcmnac.wsdl2plsql.util.U;

public class VarrayType extends Type {
  private ITypeDef type;

  public VarrayType(Context context, ITypeDef type) {
    super(context);
    this.type = type;
  }

  public ITypeDef getType() {
    return type;
  }

  @Override
  public String getId() {
    return "array-of-" + getType().getId();
  }

  @Override
  public String decl(int indent) {
    SB arrayType = new SB();
    IKeywordEmitter ke = getContext().getKeywordEmitter();

    arrayType.l(
        indent,
        "%s %s %s %s(%s) %s %s;",
        ke.type(),
        getName(),
        ke.is(),
        ke.varray(),
        "100000",
        ke.of(),
        getType().emit());

    return arrayType.toString();
  }

  @Override
  public String forwardDecl() {
    return String.format("%s %s;", getContext().getKeywordEmitter().type(), getName());
  }

  @Override
  public String comments() {
    return "array of " + getType().getXsdType().toString();
  }

  private String getName() {
    return U.toPlIdentifier(
        getContext()
            .getSymbolNameEmitter()
            .varray(getType().getXsdType().getPrefix(), getType().getXsdType().getLocalPart()));
  }
}
