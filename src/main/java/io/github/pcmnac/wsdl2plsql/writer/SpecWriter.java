package io.github.pcmnac.wsdl2plsql.writer;

import io.github.pcmnac.wsdl2plsql.Context;
import io.github.pcmnac.wsdl2plsql.emitter.IKeywordEmitter;
import io.github.pcmnac.wsdl2plsql.type.Exception;
import io.github.pcmnac.wsdl2plsql.type.Function;
import io.github.pcmnac.wsdl2plsql.type.Type;
import io.github.pcmnac.wsdl2plsql.util.SB;

public class SpecWriter extends BaseWriter {
  public SpecWriter(Context context) {
    super(context);
  }

  public String write() {
    SB spec = new SB();
    IKeywordEmitter ke = getContext().getKeywordEmitter();

    // TODO: tratar
    String packageName = getContext().getPackageName();

    // CREATE OR REPLACE PACKAGE packageName AS
    spec.l("%s %s %s %s\n", ke.createOrReplace(), ke.packageKey(), packageName, ke.as());

    // TODO: tratar
    spec.l(1, "-- TYPES\n");

    for (Type plType : getContext().getCustomTypes()) {
      if (getContext().isElegible(plType)) {
        spec.l(1, "-- " + plType.comments());
        spec.l(1, plType.forwardDecl() + "\n");
      }
    }

    for (Type plType : getContext().getCustomTypes()) {
      if (getContext().isElegible(plType)) {
        spec.l(1, "-- " + plType.comments());
        spec.l(plType.decl(1));
      }
    }

    spec.l(1, "-- EXCEPTIONS\n");

    for (Exception exception : getContext().getExceptions()) {
      if (getContext().isElegible(exception)) {
        spec.l(1, "-- %s", exception.comments());
        spec.l(1, "%s;", exception.decl());
        if (exception.getType() != null || exception.getNumber() != null) {
          if (exception.getType() != null) {
            // err_name EXCEPTION;
            spec.l(1, "%s;\n", exception.var());
          }

          if (exception.getNumber() != null) {
            // PRAGMA EXCEPTION_INIT(err_name, -20000);
            spec.l(
                1,
                "%s %s(%s, %d);\n",
                ke.pragma(),
                ke.exceptionInit(),
                exception.name(),
                exception.getNumber());
          }
        } else {
          spec.l();
        }
      }
    }

    // TODO: tratar
    spec.l(1, "-- FUNCTIONS\n");

    if (!getContext().getPlFunctions().isEmpty()) {
      for (Function function : getContext().getPlFunctions()) {
        if (getContext().isElegible(function)) {
          spec.a(function.doc(BODY_INDENT));
          spec.l(function.decl(BODY_INDENT, true) + ";\n");
        }
      }
    }

    spec.l(
        1,
        "-- CLIENT CONFIGURATION (applies to the session, for every function of this package)\n");
    spec.l(1, "-- Seconds to wait for the server; default 60.");
    spec.l(1, "PROCEDURE pr_set_timeout(wp_seconds IN INTEGER);\n");
    spec.l(1, "-- HTTP Basic authentication for the following calls; pr_clear_headers removes it.");
    spec.l(1, "PROCEDURE pr_set_basic_auth(wp_user IN VARCHAR2, wp_password IN VARCHAR2);\n");
    spec.l(1, "-- Oracle wallet with the certificates for https:// (UTL_HTTP.SET_WALLET).");
    spec.l(
        1, "PROCEDURE pr_set_wallet(wp_path IN VARCHAR2, wp_password IN VARCHAR2 DEFAULT NULL);\n");
    spec.l(1, "-- Extra HTTP header sent with every call, for example an API key.");
    spec.l(1, "PROCEDURE pr_set_header(wp_name IN VARCHAR2, wp_value IN VARCHAR2);\n");
    spec.l(1, "-- Forgets the extra headers and the Basic credentials.");
    spec.l(1, "PROCEDURE pr_clear_headers;\n");

    // END packageName;
    spec.l(String.format("%s %s;", ke.end(), packageName));
    // SQL*Plus and SQLcl only run a PL/SQL unit once the slash terminator is read.
    spec.l("/");

    return spec.toString();
  }
}
