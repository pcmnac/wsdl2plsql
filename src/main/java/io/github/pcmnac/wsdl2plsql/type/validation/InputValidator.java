package io.github.pcmnac.wsdl2plsql.type.validation;

public interface InputValidator {
  public String emit(int indent, String varName);

  /**
   * A valid value, as PL/SQL source, for the generated test script. Always the same for the same
   * WSDL.
   */
  public String sampleValue();

  public String errorMessage(String varName);
}
