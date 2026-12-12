package io.github.pcmnac.wsdl2plsql.type.def;

import groovy.namespace.QName;
import io.github.pcmnac.wsdl2plsql.Context;
import io.github.pcmnac.wsdl2plsql.util.U;

public class XsdTypeDef implements ITypeDef {

  private QName xsdType;

  private Context context;

  public XsdTypeDef(Context context, QName xsdType) {
    this.context = context;
    this.xsdType = xsdType;
  }

  @Override
  public QName getXsdType() {
    return xsdType;
  }

  public Context getContext() {
    return context;
  }

  public void setContext(Context context) {
    this.context = context;
  }

  @Override
  public String emit() {
    return U.baseTypeToPlType(getXsdType(), getContext());
  }

  @Override
  public String getId() {
    return getXsdType().toString();
  }
}
