package io.github.pcmnac.wsdl2plsql.writer;

import io.github.pcmnac.wsdl2plsql.Context;

public abstract class BaseWriter implements IWriter {

  protected static final int BODY_INDENT = 1;

  private Context context;

  protected static final int INDENT = 1;

  public BaseWriter(Context context) {
    this.context = context;
  }

  protected Context getContext() {
    return context;
  }
}
