package io.github.pcmnac.wsdl2plsql.type.def;

import groovy.namespace.QName;
import io.github.pcmnac.wsdl2plsql.Context;
import io.github.pcmnac.wsdl2plsql.util.U;

public class ComplexTypeDef extends XsdTypeDef {
  public ComplexTypeDef(Context context, QName xsdType) {
    super(context, xsdType);
  }

  @Override
  public String emit() {
    return U.toPlIdentifier(
        getContext()
            .getSymbolNameEmitter()
            .record(getXsdType().getPrefix(), getXsdType().getLocalPart()));
  }

  @Override
  public String getId() {
    return super.getId();
  }
}
