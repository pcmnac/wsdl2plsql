package io.github.pcmnac.wsdl2plsql.type.validation;

public interface InputValidator {
  public String emit(int indent, String varName);

  public String randomValue();

  public String errorMessage(String varName);
}
