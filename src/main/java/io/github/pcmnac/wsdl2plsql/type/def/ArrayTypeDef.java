package io.github.pcmnac.wsdl2plsql.type.def;

import io.github.pcmnac.wsdl2plsql.Context;
import io.github.pcmnac.wsdl2plsql.util.U;

public class ArrayTypeDef extends XsdTypeDef {
  private ITypeDef baseType;

  public ArrayTypeDef(Context context, ITypeDef baseType) {
    super(context, baseType.getXsdType());
  }

  public ITypeDef getBaseType() {
    return baseType;
  }

  @Override
  public String emit() {
    return U.toPlIdentifier(
        getContext()
            .getSymbolNameEmitter()
            .varray(getXsdType().getPrefix(), getXsdType().getLocalPart()));
  }

  @Override
  public String getId() {
    return "array-of-" + super.getId();
  }
}
