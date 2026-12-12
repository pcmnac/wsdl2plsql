package io.github.pcmnac.wsdl2plsql.writer;

import io.github.pcmnac.wsdl2plsql.Context;
import io.github.pcmnac.wsdl2plsql.emitter.IKeywordEmitter;
import io.github.pcmnac.wsdl2plsql.exception.ParsingException;
import io.github.pcmnac.wsdl2plsql.type.ElementInfo;
import io.github.pcmnac.wsdl2plsql.type.Exception;
import io.github.pcmnac.wsdl2plsql.type.Field;
import io.github.pcmnac.wsdl2plsql.type.Function;
import io.github.pcmnac.wsdl2plsql.type.LocalVar;
import io.github.pcmnac.wsdl2plsql.type.Parameter;
import io.github.pcmnac.wsdl2plsql.type.RecordType;
import io.github.pcmnac.wsdl2plsql.type.VarrayType;
import io.github.pcmnac.wsdl2plsql.type.def.ArrayTypeDef;
import io.github.pcmnac.wsdl2plsql.type.def.ComplexTypeDef;
import io.github.pcmnac.wsdl2plsql.type.def.ITypeDef;
import io.github.pcmnac.wsdl2plsql.type.def.SimpleTypeDef;
import io.github.pcmnac.wsdl2plsql.util.K;
import io.github.pcmnac.wsdl2plsql.util.SB;
import io.github.pcmnac.wsdl2plsql.util.U;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;

public class FunctionBodyWriter extends BaseWriter {
  public FunctionBodyWriter(Context context) {
    super(context);
  }

  public String write() throws IOException {
    SB functions = new SB();
    IKeywordEmitter ke = getContext().getKeywordEmitter();

    // TODO: tratar
    String packageName = getContext().getPackageName();

    // CREATE OR REPLACE PACKAGE BODY packageName AS
    functions.l(
        "%s %s %s %s %s\n", ke.createOrReplace(), ke.packageKey(), ke.body(), packageName, ke.as());

    functions.a(generateUtilFunctions());
    functions.a("\n");

    if (!getContext().getPlFunctions().isEmpty()) {

      getContext().registerUsedException(getContext().getSoapFaultException());

      getContext().registerUsedException(getContext().getInputValidationException());

      getContext().registerUsedException(getContext().getXmlParsingException());

      for (Function function : getContext().getPlFunctions()) {
        if (getContext().isElegible(function)) {
          if (!function.isVoid()) {
            getContext().registerUsedType(function.getReturnType());
          }

          if (function.getInputHeader() != null) {
            getContext().registerUsedType(function.getInputHeader().getType());
          }

          if (function.getOutputHeader() != null) {
            getContext().registerUsedType(function.getOutputHeader().getType());
          }

          for (Parameter parameter : function.getParameters()) {
            getContext().registerUsedType(parameter.getType());
          }

          for (Exception exception : function.getExceptions()) {
            getContext().registerUsedException(exception);
          }

          // functions.l(INDENT, "-- " + function.comments(INDENT));
          functions.a(writeFunctionBody(function) + "\n");
        }
      }
    }

    // END packageName;
    functions.l("%s %s;", ke.end(), packageName);
    functions.l("/");

    return functions.toString();
  }

  private String toQName(ElementInfo element) {
    return getContext().toQName(element.getName(), element.getNamespace());
  }

  private String writeFunctionBody(Function function) {
    IKeywordEmitter ke = getContext().getKeywordEmitter();
    SB body = new SB();

    LocalVar varResult = null;
    if (!function.isVoid()) {
      varResult =
          new LocalVar(getContext(), "result", function.getReturnType().emit(), function.getId());
    }
    LocalVar varRequest = new LocalVar(getContext(), "request", ke.clob(), function.getId());
    LocalVar varResponseStatus =
        new LocalVar(getContext(), "responseStatus", ke.integer(), function.getId());
    LocalVar varResponseText =
        new LocalVar(getContext(), "responseText", ke.clob(), function.getId());
    LocalVar varResponse = new LocalVar(getContext(), "response", ke.xmlType(), function.getId());
    LocalVar varResponseHeader =
        new LocalVar(getContext(), "responseHeader", ke.xmlType(), function.getId());
    LocalVar varResponseBody =
        new LocalVar(getContext(), "responseBody", ke.xmlType(), function.getId());
    LocalVar varResponseFault =
        new LocalVar(getContext(), "responseFault", ke.xmlType(), function.getId());
    LocalVar varNsMap = new LocalVar(getContext(), "nsMap", ke.clob(), function.getId());
    LocalVar varTempNode = new LocalVar(getContext(), "tempNode", ke.xmlType(), function.getId());

    // FUNCTION ...
    body.l("%s", function.decl(INDENT, false));
    body.l(INDENT, ke.as());

    if (!function.isVoid()) {
      body.l(INDENT + 1, varResult.decl());
    }
    body.l(INDENT + 1, varRequest.decl());
    body.l(INDENT + 1, varResponseStatus.decl());
    body.l(INDENT + 1, varResponseText.decl());
    body.l(INDENT + 1, varResponse.decl());
    if (function.getOutputHeader() != null) {
      body.l(INDENT + 1, varResponseHeader.decl());
    }
    body.l(INDENT + 1, varResponseBody.decl());
    body.l(INDENT + 1, varResponseFault.decl());
    body.l(INDENT + 1, varTempNode.decl());
    body.l(INDENT + 1, varNsMap.decl("'" + getContext().generateNamespaceDeclarations() + "'"));

    body.l(INDENT, ke.begin());

    body.l(INDENT + 1, "%s := ", varRequest.name());
    body.l(INDENT + 2, "'<" + toQName(K.Elem.ENVELOPE) + " ' || " + varNsMap.name() + " || '>' ||");

    // Request header

    if (function.getInputHeader() != null) {
      body.l(INDENT + 3, "'<" + toQName(K.Elem.HEADER) + ">' ||");
      body.a(
          generateParameterRequestString(
              varRequest,
              "",
              function.getInputHeader().getType(),
              function.getInputHeader().name(),
              function.getInputHeader().getElement(),
              INDENT + 4));
      body.l(INDENT + 3, "'</" + toQName(K.Elem.HEADER) + ">' ||");
    } else {
      body.l(INDENT + 3, "'<" + toQName(K.Elem.HEADER) + "/>' ||");
    }

    body.l(INDENT + 3, "'<" + toQName(K.Elem.BODY) + ">' ||");
    body.a(INDENT + 4, "'<" + toQName(function.getElement()) + ">' ||");

    if (!function.getParameters().isEmpty()) {
      for (Parameter parameter : function.getParameters()) {
        body.a(
            generateParameterRequestString(
                varRequest,
                "",
                parameter.getType(),
                parameter.name(),
                parameter.getElement(),
                INDENT + 5));

        // U.a(body,
        // generateParameterRequestString(varRequest, "", function.getReturnType(),
        // varResult.emitName(),
        // function.getReturnElement(),
        // BODY_INDENT + 5));

      }
    }

    body.l();
    body.l(INDENT + 4, "'</" + toQName(function.getElement()) + ">' ||");
    body.l(INDENT + 3, "'</" + toQName(K.Elem.BODY) + ">' ||");
    body.l(INDENT + 2, "'</" + toQName(K.Elem.ENVELOPE) + ">';");
    body.l("\n");

    String soapAction =
        (function.getSoapAction() != null ? "'" + function.getSoapAction() + "'" : ke.nullKey());

    // responseStatus, responseText = post(url, request, soapAction);
    body.l(
        INDENT + 1,
        "pr_post(%s, %s, %s, %s, %s);",
        function.getUrlParam().name(),
        varRequest.name(),
        soapAction,
        varResponseStatus.name(),
        varResponseText.name());

    // begin
    body.l(INDENT + 1, "%s", ke.begin());

    //     response := XmlType.createXml(responseText);
    body.l(
        INDENT + 2,
        "%s := %s.createXml(%s);\n",
        varResponse.name(),
        ke.xmlType(),
        varResponseText.name());

    // exception
    body.l(INDENT + 1, "%s", ke.exception());

    //     when XmlParsingException then
    body.l(INDENT + 2, "when %s then", getContext().getXmlParsingException().name());

    //         raise_application_error(-20001, 'HTTP request failed with status ' ||
    // responseStatus);
    body.l(
        INDENT + 3,
        "raise_application_error(%s, 'HTTP request failed with status ' || %s);",
        getContext().getSoapFaultException().getNumber(),
        varResponseStatus.name());

    // end;
    body.l(INDENT + 1, "%s;", ke.end());

    // IF response.existsNode("/envelope/body/fault") THEN
    body.l(
        INDENT + 1,
        "%s %s.existsNode('/%s/%s/%s', %s) = 1 %s",
        ke.ifKey(),
        varResponse.name(),
        toQName(K.Elem.ENVELOPE),
        toQName(K.Elem.BODY),
        toQName(K.Elem.FAULT),
        varNsMap.name(),
        ke.then());

    String pathPrefix = String.format("/%s/%s", toQName(K.Elem.ENVELOPE), toQName(K.Elem.BODY));
    body.a(
        generateResultExtractString(
            varResponse,
            varNsMap,
            varTempNode,
            "",
            getContext().getSoapFaultException().getType(),
            getContext().getSoapFaultException().varName(),
            pathPrefix,
            K.Elem.FAULT,
            null,
            INDENT + 2));

    body.l();

    if (!function.getExceptions().isEmpty()) {
      for (int i = 0; i < function.getExceptions().size(); i++) {
        Exception exception = function.getExceptions().get(i);

        if (i == 0) {
          body.a(INDENT + 2, "%s ", ke.ifKey());
        }

        ElementInfo detailElement = null;
        if (getContext().getProtocol().equals(K.Protocol.SOAP_1_1)) {
          detailElement = K.Elem.DETAIL_1_1;
        } else if (getContext().getProtocol().equals(K.Protocol.SOAP_1_2)) {
          detailElement = K.Elem.DETAIL;
        }

        pathPrefix =
            String.format(
                "/%s/%s/%s/%s",
                toQName(K.Elem.ENVELOPE),
                toQName(K.Elem.BODY),
                toQName(K.Elem.FAULT),
                toQName(detailElement));

        // IF response.existsNode("/envelope/body/fault/detail/exception") THEN
        body.l(
            "%s.existsNode('%s/%s', %s) = 1 %s",
            varResponse.name(),
            pathPrefix,
            toQName(exception.getElement()),
            varNsMap.name(),
            ke.then());

        body.l(
            generateResultExtractString(
                varResponse,
                varNsMap,
                varTempNode,
                "",
                exception.getType(),
                exception.varName(),
                pathPrefix,
                exception.getElement(),
                null,
                INDENT + 3));

        // RAISE err
        body.l(INDENT + 3, "%s %s;\n", ke.raise(), exception.name());

        if (i < function.getExceptions().size() - 1) {
          // ELSIF
          body.a(INDENT + 2, "%s ", ke.elseif());
        } else {
          body.l(INDENT + 2, "%s\n", ke.elseKey());
        }
      }

      // RAISE err_fault
      body.l(INDENT + 3, "%s %s;\n", ke.raise(), getContext().getSoapFaultException().name());

      // END IF;
      body.l(INDENT + 2, "%s %s;\n", ke.end(), ke.ifKey());

    } else {
      String exceptionRecordName = getContext().getSoapFaultException().varName();

      String exceptionTypeId = getContext().getSoapFaultException().getType().getId();

      RecordType exceptionRecordType = (RecordType) getContext().getCustomType(exceptionTypeId);

      // SOAP 1.1: faultstring; SOAP 1.2: Reason/Text. The message is a CLOB, but
      // raise_application_error takes at most 2048 characters.
      String faultMessage =
          exceptionRecordName + "." + exceptionRecordType.getMembers().get(1).name();
      if (getContext().isSoap12()) {
        faultMessage += "." + getContext().getSymbolNameEmitter().field(null, "Text", null, null);
      }

      // RAISE err_fault
      body.l(
          INDENT + 2,
          "raise_application_error(%d, dbms_lob.substr(%s, 2000, 1));\n",
          getContext().getSoapFaultException().getNumber(),
          faultMessage);
    }

    // END IF;
    body.l(INDENT + 1, "%s %s;\n", ke.end(), ke.ifKey());

    // A 4xx/5xx answer that is not a SOAP fault must not be read as an empty result.
    body.l(
        INDENT + 1,
        "%s %s NOT BETWEEN 200 AND 299 %s",
        ke.ifKey(),
        varResponseStatus.name(),
        ke.then());
    body.l(
        INDENT + 2,
        "raise_application_error(%s, 'HTTP request failed with status ' || %s);",
        getContext().getSoapFaultException().getNumber(),
        varResponseStatus.name());
    body.l(INDENT + 1, "%s %s;\n", ke.end(), ke.ifKey());

    if (function.getOutputHeader() != null) {
      // responseHeader = response.extract("/envelope/header/*/")
      body.l(
          INDENT + 1,
          "%s := %s.extract('/%s/%s/child::node()', %s);",
          varResponseHeader.name(),
          varResponse.name(),
          toQName(K.Elem.ENVELOPE),
          toQName(K.Elem.HEADER),
          varNsMap.name());

      body.l(
          generateResultExtractString(
              varResponseHeader,
              varNsMap,
              varTempNode,
              "",
              function.getOutputHeader().getType(),
              function.getOutputHeader().name(),
              "",
              function.getOutputHeader().getElement(),
              null,
              INDENT + 1));
    }

    // responseBody = response.extract("/envelope/body/*/")
    body.l(
        INDENT + 1,
        "%s := %s.extract('/%s/%s/*/child::node()', %s);",
        varResponseBody.name(),
        varResponse.name(),
        toQName(K.Elem.ENVELOPE),
        toQName(K.Elem.BODY),
        varNsMap.name());

    if (function.isReturnsResponseRecord()) {
      // The record is the response element itself: each field is read from a child of the body.
      RecordType responseRecord =
          (RecordType) getContext().getCustomType(function.getReturnType().getId());
      for (Field field : responseRecord.getElementMembers()) {
        body.l(
            generateResultExtractString(
                varResponseBody,
                varNsMap,
                varTempNode,
                varResult.name() + ".",
                field.getType(),
                field.name(),
                "",
                field.getElement(),
                null,
                INDENT + 1));
      }

      body.l(INDENT + 1, "%s %s;", ke.returnKey(), varResult.name());
    } else if (!function.isVoid()) {
      body.l(
          generateResultExtractString(
              varResponseBody,
              varNsMap,
              varTempNode,
              "",
              function.getReturnType(),
              varResult.name(),
              "",
              function.getReturnElement(),
              null,
              INDENT + 1));

      body.l(INDENT + 1, "%s %s;", ke.returnKey(), varResult.name());
    }

    body.l(INDENT, "%s %s;", ke.end(), function.name());

    return body.toString();
  }

  private String generateParameterRequestString(
      LocalVar request, String prefix, ITypeDef type, String name, ElementInfo element, int level) {
    SB body = new SB();
    IKeywordEmitter ke = getContext().getKeywordEmitter();

    getContext().registerUsedType(type);

    if (type instanceof ComplexTypeDef) {
      RecordType recordType = (RecordType) getContext().getCustomType(type.getId());

      if (element.isOptional()) {
        body.l("'';");

        // DECLARE
        body.l(level, ke.declare());

        LocalVar recordXml = new LocalVar(getContext(), "recordXml" + level, ke.clob(), "");
        body.l(level + 1, recordXml.decl());

        // BEGIN
        body.l(level, ke.begin());

        body.l(level + 1, "%s := ", recordXml.name());

        for (Field field : recordType.getElementMembers()) {
          String fieldName = field.name();
          body.a(
              generateParameterRequestString(
                  recordXml,
                  prefix + name + ".",
                  field.getType(),
                  fieldName,
                  field.getElement(),
                  level + 1));
        }

        if (recordType.getTextMember() != null) {
          body.a(level + 1, textExpression(recordType, prefix + name));
        }
        body.l(level + 1, "'';");

        // IF temp IS NOT NULL THEN
        body.l(
            level + 1,
            "%s %s %s %s %s %s ",
            ke.ifKey(),
            recordXml.name(),
            ke.is(),
            ke.not(),
            ke.nullKey(),
            ke.then());

        body.l(
            level + 2,
            "%s := %s || '<%s' || %s || '>' || %s || '</%s>';",
            request.name(),
            request.name(),
            toQName(element),
            attributesExpression(recordType, prefix + name),
            recordXml.name(),
            toQName(element));

        // END IF;
        body.l(level + 1, "%s %s;", ke.end(), ke.ifKey());

        // END;
        body.l(level, "%s;", ke.end());

        // wl_request := wl_request ||
        body.l(level, "%s := %s ||\n", request.name(), request.name());
      } else {
        body.l();
        body.a(
            level,
            "'<"
                + toQName(element)
                + "' || "
                + attributesExpression(recordType, prefix + name)
                + " || '>' || ");

        for (Field field : recordType.getElementMembers()) {
          String fieldName = field.name();
          body.a(
              generateParameterRequestString(
                  request,
                  prefix + name + ".",
                  field.getType(),
                  fieldName,
                  field.getElement(),
                  level + 1));
        }

        if (recordType.getTextMember() != null) {
          body.a(level + 1, textExpression(recordType, prefix + name));
        }
        body.l();
        body.l(level, "'</" + toQName(element) + ">' ||");
      }
    } else if (type instanceof ArrayTypeDef) {
      VarrayType varrayType = (VarrayType) getContext().getCustomType(type.getId());

      int baseLevel = level - INDENT;
      body.l(level, "'';\n");

      String loopVarName = "i" + level;

      // IF varray IS NOT NULL AND varray.count > 0 THEN
      body.l(
          baseLevel + 1,
          "%s %s %s %s %s %s %s.%s > 0 %s",
          ke.ifKey(),
          prefix + name,
          ke.is(),
          ke.not(),
          ke.nullKey(),
          ke.and(),
          prefix + name,
          ke.count(),
          ke.then());

      // FOR item IN varray.FIRST..varray.LAST LOOP
      body.l(
          baseLevel + 1,
          "%s %s %s %s.%s..%s.%s %s",
          ke.forKey(),
          loopVarName,
          ke.in(),
          prefix + name,
          ke.first(),
          prefix + name,
          ke.last(),
          ke.loop());

      body.l(level + 2, "%s := %s ||", request.name(), request.name());
      body.a(
          generateParameterRequestString(
              request,
              prefix,
              varrayType.getType(),
              name + "(" + loopVarName + ")",
              element,
              level + 2));
      body.l(level + 2, "'';");

      // END LOOP;
      body.l(baseLevel + 2, "%s %s;", ke.end(), ke.loop());

      // END LOOP;
      body.l(baseLevel + 1, "%s %s;\n", ke.end(), ke.ifKey());

      body.l(level, "%s := %s ||\n", request.name(), request.name());

    } else if (element.isRawXml()) {
      // xs:any: the XML goes in as it is, without a wrapping element.
      body.l("'';\n");
      body.l(
          level,
          "%s %s %s %s %s",
          ke.ifKey(),
          prefix + name,
          ke.is() + " " + ke.not(),
          ke.nullKey(),
          ke.then());
      body.l(level + 1, "%s := %s || %s;", request.name(), request.name(), prefix + name);
      body.l(level, "%s %s;", ke.end(), ke.ifKey());
      body.a(level, "%s := %s || ", request.name(), request.name());

    } else if (type instanceof SimpleTypeDef) {
      SimpleTypeDef simpleTypeDef = (SimpleTypeDef) type;

      if (element.isOptional()) {
        body.l("'';\n");
        body.l(
            level,
            "%s %s %s %s %s %s\n",
            ke.ifKey(),
            prefix + name,
            ke.is(),
            ke.not(),
            ke.nullKey(),
            ke.then());

        if (simpleTypeDef.getInputValidator() != null) {
          body.l(simpleTypeDef.getInputValidator().emit(level + 1, prefix + name));
        }

        body.a(level + 1, "%s := %s || ", request.name(), request.name());
        body.l(
            "'<"
                + toQName(element)
                + ">' || "
                + U.baseTypeToString(type.getXsdType().getLocalPart(), prefix + name)
                + " || '</"
                + toQName(element)
                + ">';");

        body.l(level, "%s %s;", ke.end(), ke.ifKey());

        body.a(level, "%s := %s || ", request.name(), request.name());

      } else {
        if (simpleTypeDef.getInputValidator() != null) {
          // Close the running concatenation, validate, then start a new assignment: a bare
          // expression after the validator would not compile.
          body.l("'';\n");
          body.l(simpleTypeDef.getInputValidator().emit(level, prefix + name));
          body.a(level, "%s := %s ||\n", request.name(), request.name());
        } else {
          body.l();
        }

        body.a(level, scalarElement(element, type, prefix + name) + " || ");
      }

    } else {
      if (element.isOptional()) {
        body.l("'';\n");
        body.l(
            level,
            "%s %s %s %s %s %s",
            ke.ifKey(),
            prefix + name,
            ke.is(),
            ke.not(),
            ke.nullKey(),
            ke.then());

        body.a(level + 1, "%s := %s || ", request.name(), request.name());
        body.l(
            "'<"
                + toQName(element)
                + ">' || "
                + U.baseTypeToString(type.getXsdType().getLocalPart(), prefix + name)
                + " || '</"
                + toQName(element)
                + ">';");

        // END IF:
        body.l(level, "%s %s;", ke.end(), ke.ifKey());

        body.a(level, "%s := %s || ", request.name(), request.name());

      } else {
        body.l();
        body.a(level, scalarElement(element, type, prefix + name) + " || ");
      }
    }

    return body.toString();
  }

  private String generateResultExtractString(
      LocalVar response,
      LocalVar varNsMap,
      LocalVar varTempNode,
      String prefix,
      ITypeDef type,
      String name,
      String pathPrefix,
      ElementInfo element,
      String loopVar,
      int level) {
    SB body = new SB();
    IKeywordEmitter ke = getContext().getKeywordEmitter();
    getContext().registerUsedType(type);

    if (type instanceof ComplexTypeDef) {
      RecordType recordType = (RecordType) getContext().getCustomType(type.getId());
      if (recordType == null) {
        throw new ParsingException("An element refers to a complex type the WSDL does not define.");
      }
      String elementPath = pathPrefix + "/" + toXPathNode(element, loopVar);
      for (Field field : recordType.getElementMembers()) {
        String fieldName = field.name();
        body.a(
            generateResultExtractString(
                response,
                varNsMap,
                varTempNode,
                prefix + name + ".",
                field.getType(),
                fieldName,
                elementPath,
                field.getElement(),
                null,
                level));
      }
      Field text = recordType.getTextMember();
      if (text != null) {
        body.l();
        body.l(level, "-- extract the text of %s", toXPathNode(element, loopVar));
        body.l(
            level,
            "%s := %s.extract('%s/child::node()', %s);",
            varTempNode.name(),
            response.name(),
            elementPath,
            varNsMap.name());
        body.l(
            level,
            "%s %s %s %s %s %s",
            ke.ifKey(),
            varTempNode.name(),
            ke.is(),
            ke.not(),
            ke.nullKey(),
            ke.then());
        body.l(
            level + 1,
            "%s := %s;",
            prefix + name + "." + text.name(),
            U.stringToBaseType(
                text.getType().getXsdType().getLocalPart(),
                "dbms_xmlgen.convert("
                    + varTempNode.name()
                    + ".getClobVal()"
                    + ", dbms_xmlgen.entity_decode)"));
        body.l(level, "%s %s;", ke.end(), ke.ifKey());
      }
      for (Field attribute : recordType.getAttributeMembers()) {
        // tempNode := response.extract('path/@name');  IF tempNode IS NOT NULL THEN field := ...
        body.l();
        body.l(level, "-- extract attribute %s", attribute.getElement().getXmlName());
        body.l(
            level,
            "%s := %s.extract('%s/@%s', %s);",
            varTempNode.name(),
            response.name(),
            elementPath,
            attribute.getElement().getXmlName(),
            varNsMap.name());
        body.l(
            level,
            "%s %s %s %s %s %s",
            ke.ifKey(),
            varTempNode.name(),
            ke.is(),
            ke.not(),
            ke.nullKey(),
            ke.then());
        body.l(
            level + 1,
            "%s := %s;",
            prefix + name + "." + attribute.name(),
            U.stringToBaseType(
                attribute.getType().getXsdType().getLocalPart(),
                "dbms_xmlgen.convert("
                    + varTempNode.name()
                    + ".getClobVal()"
                    + ", dbms_xmlgen.entity_decode)"));
        body.l(level, "%s %s;", ke.end(), ke.ifKey());
      }
    } else if (type instanceof ArrayTypeDef) {
      VarrayType varrayType = (VarrayType) getContext().getCustomType(type.getId());
      int baseLevel = level - INDENT;

      String loopVarName = "i" + level;

      body.l();
      // DECLARE
      body.l(baseLevel + 1, ke.declare());
      // i number := 1;
      body.l(baseLevel + 2, "%s %s := 1;", loopVarName, ke.number());
      // BEGIN
      body.l(baseLevel + 1, ke.begin());

      body.l(baseLevel + 2, "-- initializes %s", prefix + name);
      body.l(baseLevel + 2, "%s := %s();\n", prefix + name, type.emit());

      // WHILE response.existsNode('path[i]') = 1 LOOP
      body.l(
          baseLevel + 2,
          "%s %s.existsNode('%s/%s[' || %s || ']', %s) = 1 %s",
          ke.whileKey(),
          response.name(),
          pathPrefix,
          toXPathNode(element, null),
          loopVarName,
          varNsMap.name(),
          ke.loop());

      // // IF varray IS NULL THEN
      // body.l();
      // body.l(baseLevel + 3, "-- if %s was not initialized yet...", prefix + name);
      // body.l(baseLevel + 3, "%s %s %s %s %s", ke.ifKey(), prefix + name, ke.is(), ke.nullKey(),
      // ke.then());
      // // varray = vaType();
      // body.l(baseLevel + 4, "-- initializes %s", prefix + name);
      // body.l(baseLevel + 4, "%s := %s();", prefix + name, type.emit());
      // // END IF;
      // body.l(baseLevel + 3, "%s %s;\n", ke.end(), ke.ifKey());

      body.l(baseLevel + 3, "-- extends varray %s", prefix + name);
      body.l(baseLevel + 3, "%s.extend(1);", prefix + name);

      body.a(
          generateResultExtractString(
              response,
              varNsMap,
              varTempNode,
              prefix,
              varrayType.getType(),
              name + "(" + loopVarName + ")",
              pathPrefix,
              element,
              loopVarName,
              level + 2));
      body.l(baseLevel + 3, loopVarName + " := " + loopVarName + " + 1;");
      // END LOOP;
      body.l(baseLevel + 2, "%s %s;", ke.end(), ke.loop());
      // END;
      body.l(baseLevel + 1, "%s;", ke.end());

    } else if (element.isRawXml()) {
      // xs:any: every child element of the enclosing element that no other field claimed.
      StringBuilder claimed = new StringBuilder();
      for (String sibling : element.getRawSiblings()) {
        claimed
            .append(claimed.length() == 0 ? "" : " or ")
            .append("local-name()=\"" + sibling + "\"");
      }
      String selector = claimed.length() == 0 ? "*" : "*[not(" + claimed + ")]";
      body.l();
      body.l(level, "-- extract the xs:any content");
      body.l(
          level,
          "%s := %s.extract('%s/%s', %s);",
          varTempNode.name(),
          response.name(),
          pathPrefix,
          selector,
          varNsMap.name());
      body.l(
          level,
          "%s %s %s %s %s %s",
          ke.ifKey(),
          varTempNode.name(),
          ke.is(),
          ke.not(),
          ke.nullKey(),
          ke.then());
      body.l(level + 1, "%s := %s.getClobVal();", prefix + name, varTempNode.name());
      body.l(level, "%s %s;", ke.end(), ke.ifKey());
    } else {
      // Utils.l(body, level, "IF wl_response_body.existsNode('" + elementPrefix + "/" +
      // toXPathNode(elementName,
      // loopVar) + "') = 1 THEN");

      // tempNode := response.extrac('path');
      body.l();
      body.l(level, "-- extract value of %s", toXPathNode(element, loopVar));
      body.l(
          level,
          "%s := %s.extract('%s/%s/child::node()', %s);",
          varTempNode.name(),
          response.name(),
          pathPrefix,
          toXPathNode(element, loopVar),
          varNsMap.name());
      // IF tempNode IS NOT NULL THEN
      body.l(
          level,
          "%s %s %s %s %s %s",
          ke.ifKey(),
          varTempNode.name(),
          ke.is(),
          ke.not(),
          ke.nullKey(),
          ke.then());

      // var := (tempNode.stringVal());
      body.l(
          level + 1,
          "%s := %s;",
          prefix + name,
          U.stringToBaseType(
              type.getXsdType().getLocalPart(),
              "dbms_xmlgen.convert("
                  + varTempNode.name()
                  + ".getClobVal()"
                  + ", dbms_xmlgen.entity_decode)"));
      // END IF;
      body.l(level, "%s %s;", ke.end(), ke.ifKey());
    }

    return body.toString();
  }

  /**
   * The text of an element with simple content, as a concatenation term; empty when it has none.
   */
  private String textExpression(RecordType recordType, String recordVar) {
    Field text = recordType == null ? null : recordType.getTextMember();
    if (text == null) {
      return "";
    }
    return U.baseTypeToString(
            text.getType().getXsdType().getLocalPart(), recordVar + "." + text.name())
        + " || ";
  }

  /**
   * PL/SQL expression that yields the attributes of a record's element, each one only when its
   * field is not null: {@code CASE WHEN x IS NOT NULL THEN ' id="' || value || '"' END}.
   */
  private String attributesExpression(RecordType recordType, String recordVar) {
    if (recordType == null) {
      throw new ParsingException("An element refers to a complex type the WSDL does not define.");
    }
    List<Field> attributes = recordType.getAttributeMembers();
    if (attributes.isEmpty()) {
      return "''";
    }
    StringBuilder expression = new StringBuilder();
    for (Field attribute : attributes) {
      String variable = recordVar + "." + attribute.name();
      if (expression.length() > 0) {
        expression.append(" || ");
      }
      expression
          .append("CASE WHEN ")
          .append(variable)
          .append(" IS NOT NULL THEN ' ")
          .append(attribute.getElement().getXmlName())
          .append("=\"' || ")
          .append(U.baseTypeToString(attribute.getType().getXsdType().getLocalPart(), variable))
          .append(" || '\"' END");
    }
    return expression.toString();
  }

  /**
   * The request text of a required simple element. A nillable one sent without a value carries
   * {@code xsi:nil="true"} instead of an empty (and, for most types, invalid) body.
   */
  private String scalarElement(ElementInfo element, ITypeDef type, String variable) {
    String qname = toQName(element);
    String filled =
        "'<"
            + qname
            + ">' || "
            + U.baseTypeToString(type.getXsdType().getLocalPart(), variable)
            + " || '</"
            + qname
            + ">'";
    if (!element.isNillable()) {
      return filled;
    }
    return "CASE WHEN "
        + variable
        + " IS NULL THEN '<"
        + qname
        + " xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xsi:nil=\"true\"/>' ELSE "
        + filled
        + " END";
  }

  private String toXPathNode(ElementInfo element, String loopVar) {
    return toQName(element) + (loopVar != null ? "[' || " + loopVar + " || ']" : "");
  }

  private String generateUtilFunctions() {
    HashMap<String, Object> templateVars = new HashMap<String, Object>();
    templateVars.put("debugging?", getContext().isDebuggingMode());
    templateVars.put("soap12?", getContext().isSoap12());

    return Templates.render("util-functions.txt.mustache", templateVars);
  }
}
