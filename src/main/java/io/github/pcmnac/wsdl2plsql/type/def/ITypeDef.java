package io.github.pcmnac.wsdl2plsql.type.def;

import groovy.namespace.QName;
import io.github.pcmnac.wsdl2plsql.type.Identifiable;

public interface ITypeDef extends Identifiable<String> {
  String emit();

  QName getXsdType();
}
