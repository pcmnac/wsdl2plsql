package io.github.pcmnac.wsdl2plsql.type.validation;

import io.github.pcmnac.wsdl2plsql.Context;

public abstract class BaseInputValidator implements InputValidator {
  private Context context;

  public BaseInputValidator(Context context) {
    this.context = context;
  }

  protected Context getContext() {
    return this.context;
  }
}
