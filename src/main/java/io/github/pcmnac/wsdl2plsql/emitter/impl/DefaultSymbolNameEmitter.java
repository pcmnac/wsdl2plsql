package io.github.pcmnac.wsdl2plsql.emitter.impl;

import io.github.pcmnac.wsdl2plsql.emitter.ISymbolNameEmitter;
import io.github.pcmnac.wsdl2plsql.type.Parameter;
import io.github.pcmnac.wsdl2plsql.type.def.ITypeDef;
import io.github.pcmnac.wsdl2plsql.util.U;

public class DefaultSymbolNameEmitter implements ISymbolNameEmitter {

  @Override
  public String record(String namespacePrefix, String name) {
    return U.toUnderscored("tp_rc_" + name).toLowerCase();
  }

  @Override
  public String varray(String namespacePrefix, String name) {
    return U.toUnderscored("tp_va_" + name).toLowerCase();
  }

  @Override
  public String field(String namespacePrefix, String name, ITypeDef type, String recordName) {
    return U.toUnderscored("m_" + name).toLowerCase();
  }

  @Override
  public String function(String namespacePrefix, String name) {
    return U.toUnderscored("fc_" + name).toLowerCase();
  }

  @Override
  public String procedure(String namespacePrefix, String name) {
    return U.toUnderscored("pr_" + name).toLowerCase();
  }

  @Override
  public String param(
      String namespacePrefix,
      String name,
      Parameter.Direction direction,
      boolean header,
      ITypeDef type,
      String functionName) {
    return U.toUnderscored("wp_" + (header ? "Header" + direction.name() + "_" : "") + name)
        .toLowerCase();
  }

  @Override
  public String localVar(String namespacePrefix, String name, ITypeDef type, String functionName) {
    return U.toUnderscored("wl_" + name).toLowerCase();
  }

  @Override
  public String exception(String namespacePrefix, String name, ITypeDef type) {
    return U.toUnderscored("err_" + name).toLowerCase();
  }

  @Override
  public String exceptionVar(String prefix, String name, ITypeDef type) {
    return U.toUnderscored("ex_" + name).toLowerCase();
  }

  // private String ns(String prefix)
  // {
  // return prefix != null ? (prefix + "_") : "";
  // }

}
