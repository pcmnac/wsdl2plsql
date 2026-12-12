package io.github.pcmnac.wsdl2plsql.parser;

import com.predic8.schema.ComplexContent;
import com.predic8.schema.ComplexType;
import com.predic8.schema.Derivation;
import com.predic8.schema.Element;
import com.predic8.schema.Extension;
import com.predic8.schema.ModelGroup;
import com.predic8.schema.Schema;
import com.predic8.schema.SchemaComponent;
import com.predic8.schema.Sequence;
import com.predic8.schema.SimpleType;
import com.predic8.schema.TypeDefinition;
import com.predic8.wsdl.Types;
import groovy.namespace.QName;
import io.github.pcmnac.wsdl2plsql.Context;
import io.github.pcmnac.wsdl2plsql.exception.ParsingException;
import io.github.pcmnac.wsdl2plsql.type.ElementInfo;
import io.github.pcmnac.wsdl2plsql.type.Exception;
import io.github.pcmnac.wsdl2plsql.type.Field;
import io.github.pcmnac.wsdl2plsql.type.RecordType;
import io.github.pcmnac.wsdl2plsql.type.VarrayType;
import io.github.pcmnac.wsdl2plsql.type.def.ArrayTypeDef;
import io.github.pcmnac.wsdl2plsql.type.def.ComplexTypeDef;
import io.github.pcmnac.wsdl2plsql.type.def.ITypeDef;
import io.github.pcmnac.wsdl2plsql.type.def.SimpleTypeDef;
import io.github.pcmnac.wsdl2plsql.type.def.XsdTypeDef;
import io.github.pcmnac.wsdl2plsql.util.K;
import io.github.pcmnac.wsdl2plsql.util.U;
import java.util.ArrayList;
import java.util.List;

public class TypesParser {
  private Context context;
  private boolean defaultExceptionsAdded;

  public TypesParser(Context context) {
    this.context = context;
  }

  public void parse() {
    List<Types> allTypes = context.getDefs().getTypes();
    if (allTypes != null) {
      for (Types types : allTypes) {
        // RPC-style WSDLs may have no <types> at all; the model then yields a null entry.
        if (types == null || types.getSchemas() == null) {
          continue;
        }
        for (Schema schema : types.getSchemas()) {
          parse(schema);
        }
      }
    }
    // The SOAP fault / validation exceptions are always needed, even with no schema to parse.
    addDefaultExceptions();
  }

  private void parse(Schema schema) {
    if (schema.getImportedSchemas() != null) {
      for (Schema importedSchema : schema.getImportedSchemas()) {
        parse(importedSchema);
      }

      for (SimpleType simpleType : schema.getSimpleTypes()) {
        dissectSimpleType(simpleType);
      }

      addDefaultExceptions();

      for (ComplexType complexType : schema.getComplexTypes()) {
        dissectComplexType(complexType);
      }
    }
  }

  public void addDefaultExceptions() {
    if (defaultExceptionsAdded) {
      return;
    }
    defaultExceptionsAdded = true;

    ComplexType soapFaultComplexType = null;

    if (context.getProtocol().equals(K.Protocol.SOAP_1_1)) {
      soapFaultComplexType = buildSoap11FaultComplexType();
    } else if (context.getProtocol().equals(K.Protocol.SOAP_1_2)) {
      soapFaultComplexType = buildSoap12FaultComplexType();
    }

    dissectComplexType(soapFaultComplexType);

    Exception soapFaultException = new Exception(context, new ElementInfo("SoapFault"));
    soapFaultException.setNumber(context.nextExceptionId());
    soapFaultException.setType(new ComplexTypeDef(context, soapFaultComplexType.getQname()));

    context.registerSoapFaultException(soapFaultException);

    // Validation

    Exception inputValidationException = new Exception(context, new ElementInfo("InputValidation"));
    inputValidationException.setNumber(context.nextExceptionId());
    context.registerInputValidationException(inputValidationException);

    Exception xmlParsingException = new Exception(context, new ElementInfo("XmlParsing"));
    xmlParsingException.setNumber(-31011);
    context.registerXmlParsingException(xmlParsingException);
  }

  private ComplexType buildSoap11FaultComplexType() {
    ComplexType fault = new ComplexType();
    fault.setName("Fault");
    fault.setQname(new QName(K.Uri.SOAP_ENVELOPE, "Fault"));
    fault.setModel(new Sequence());

    Schema schema = new Schema();
    schema.setTargetNamespace(K.Uri.SOAP_ENVELOPE);
    schema.add(fault);

    Element faultCode = new Element();
    faultCode.setName("faultcode");
    faultCode.setType(new QName(K.Uri.XML_SCHEMA, "string"));
    fault.getSequence().add(faultCode);

    Element faultString = new Element();
    faultString.setName("faultstring");
    faultString.setType(new QName(K.Uri.XML_SCHEMA, "string"));
    fault.getSequence().add(faultString);

    Element faultActor = new Element();
    faultActor.setName("faultactor");
    faultActor.setType(new QName(K.Uri.XML_SCHEMA, "string"));
    fault.getSequence().add(faultActor);

    return fault;
  }

  private ComplexType buildSoap12FaultComplexType() {
    Schema schema = new Schema();
    schema.setTargetNamespace(K.Uri.SOAP_ENVELOPE);
    schema.setElementFormDefault("qualified");

    // SubCode
    ComplexType subCode = new ComplexType();
    subCode.setName("SubCode");
    subCode.setQname(new QName(K.Uri.SOAP_ENVELOPE, subCode.getName()));
    subCode.setModel(new Sequence());
    schema.add(subCode);

    Element valueElement = new Element();
    valueElement.setName("Value");
    valueElement.setType(new QName(K.Uri.XML_SCHEMA, "string"));
    valueElement.setSchema(schema);
    subCode.getSequence().add(valueElement);

    dissectComplexType(subCode);

    // Code
    ComplexType code = new ComplexType();
    code.setName("Code");
    code.setQname(new QName(K.Uri.SOAP_ENVELOPE, code.getName()));
    code.setModel(new Sequence());
    schema.add(code);

    code.getSequence().add(valueElement);

    Element subCodeElement = new Element();
    subCodeElement.setName(subCode.getName());
    subCodeElement.setType(subCode.getQname());
    subCodeElement.setSchema(schema);
    code.getSequence().add(subCodeElement);

    dissectComplexType(code);

    // Reason

    ComplexType reason = new ComplexType();
    reason.setName("Reason");
    reason.setQname(new QName(K.Uri.SOAP_ENVELOPE, reason.getName()));
    reason.setModel(new Sequence());
    schema.add(reason);

    Element textElement = new Element();
    textElement.setName("Text");
    textElement.setType(new QName(K.Uri.XML_SCHEMA, "string"));
    textElement.setSchema(schema);
    reason.getSequence().add(textElement);

    dissectComplexType(reason);

    // Fault

    ComplexType fault = new ComplexType();
    fault.setName("Fault");
    fault.setQname(new QName(K.Uri.SOAP_ENVELOPE, "Fault"));
    fault.setModel(new Sequence());

    schema.add(fault);

    Element codeElement = new Element();
    codeElement.setName(code.getName());
    codeElement.setType(code.getQname());
    codeElement.setSchema(schema);
    fault.getSequence().add(codeElement);

    Element reasonElement = new Element();
    reasonElement.setName(reason.getName());
    reasonElement.setType(reason.getQname());
    reasonElement.setSchema(schema);
    fault.getSequence().add(reasonElement);

    Element nodeElement = new Element();
    nodeElement.setName("Node");
    nodeElement.setType(new QName(K.Uri.XML_SCHEMA, "string"));
    nodeElement.setSchema(schema);
    fault.getSequence().add(nodeElement);

    Element roleElement = new Element();
    roleElement.setName("Role");
    roleElement.setType(new QName(K.Uri.XML_SCHEMA, "string"));
    roleElement.setSchema(schema);
    fault.getSequence().add(roleElement);

    dissectComplexType(fault);

    return fault;
  }

  private List<Element> getAllElements(ComplexType complexType) {
    List<Element> elements = new ArrayList<Element>();

    SchemaComponent schemaComponent = complexType.getModel();

    if (schemaComponent instanceof ComplexContent) {
      ComplexContent complexContent = (ComplexContent) schemaComponent;

      Derivation derivation = complexContent.getDerivation();

      if (derivation instanceof Extension) {
        Extension extension = (Extension) derivation;
        QName baseQName = extension.getBase();

        ComplexType baseComplexType = null;
        for (Types types : context.getDefs().getTypes()) {
          for (Schema schema : types.getAllSchemas()) {
            TypeDefinition typeDefinition = schema.getType(baseQName);
            if (typeDefinition != null && typeDefinition instanceof ComplexType) {
              baseComplexType = (ComplexType) typeDefinition;
              break;
            }
          }
          if (baseComplexType != null) {
            elements.addAll(getAllElements(baseComplexType));
            break;
          }
        }

        SchemaComponent extensionModel = extension.getModel();
        if (extensionModel instanceof ModelGroup) {
          elements.addAll(((ModelGroup) extensionModel).getElements());
        }
      }
    }
    // Choice, All ou Sequence
    else if (schemaComponent instanceof ModelGroup) {
      ModelGroup modelGroup = (ModelGroup) schemaComponent;

      elements.addAll(modelGroup.getElements());
    }

    return elements;
  }

  private void dissectComplexType(ComplexType complexType) {
    // System.out.println("Complex Type: " + complexType.getName());
    RecordType recordType = new RecordType(context, complexType);

    List<Element> elements = getAllElements(complexType);

    for (Element element : elements) {
      boolean isArray =
          element.getMaxOccurs().equals("unbounded")
              || Integer.parseInt(element.getMaxOccurs()) > 1;

      element = context.findElement(element);

      Field field = new Field(context, recordType, new ElementInfo(element));

      ITypeDef fieldType = null;

      if (element.getType() != null) {
        if (U.isNativeSchemaType(element.getType())) {
          fieldType = new XsdTypeDef(context, element.getType());
        } else if (context.containsSimpleType(element.getType())) {
          fieldType = new SimpleTypeDef(context, context.getSimpleType(element.getType()));
        } else {
          fieldType = new ComplexTypeDef(context, element.getType());
        }
      } else if (element.getEmbeddedType() != null) {
        if (element.getEmbeddedType() instanceof ComplexType) {
          ComplexType subComplexType = (ComplexType) element.getEmbeddedType();
          subComplexType.setName(element.getName());
          subComplexType.setQname(new QName(subComplexType.getNamespaceUri(), element.getName()));

          fieldType =
              new ComplexTypeDef(
                  context, new QName(subComplexType.getNamespaceUri(), element.getName()));

          dissectComplexType(subComplexType);
        }
      } else {
        throw new ParsingException(
            String.format(
                "Element <%s> must define its type. Complex type sub-elements must define their type.",
                element.getName()));
      }

      if (isArray) {
        VarrayType arrayType = new VarrayType(context, fieldType);

        fieldType = new ArrayTypeDef(context, arrayType.getType());

        if (!context.containsCustomType(arrayType.getId())) {
          // context.getPlTypes().add(arrayType);
          context.registerCustomType(arrayType);
        }
      }

      field.setType(fieldType);

      recordType.getMembers().add(field);
    }

    // context.getPlTypes().add(recordType);
    context.registerCustomType(recordType);
  }

  private void dissectSimpleType(SimpleType simpleType) {
    // System.out.println("Simple Type: " + simpleType.getName());
    // System.out.println(simpleType.getBuildInTypeName());
    // System.out.println(simpleType.getName());
    // System.out.println(simpleType.getQname());
    context.getSimpleTypeMap().put(simpleType.getQname(), simpleType);

    // BaseRestriction baseRestriction = simpleType.getRestriction();
    //
    // System.out.println("base: " + baseRestriction.getBase().getLocalPart());
    //
    // System.out.println(baseRestriction.getClass());
    // if (baseRestriction instanceof StringRestriction)
    // {
    // StringRestriction stringRestriction = (StringRestriction) baseRestriction;
    //
    // for (Facet facet : stringRestriction.getFacets())
    // {
    // System.out.println(facet);
    // }
    //
    // for (EnumerationFacet enumerationFacet : stringRestriction.getEnumerationFacets())
    // {
    // System.out.println(enumerationFacet.getValue());
    // }
    // }
    // else
    // {
    //
    // }
    //
    // for (Facet facet : baseRestriction.getFacets())
    // {
    // System.out.println(facet);
    // }
    //
    // for (EnumerationFacet enumerationFacet : baseRestriction.getEnumerationFacets())
    // {
    // System.out.println(enumerationFacet.getValue());
    // }

  }

  // private void sortTypes()
  // {
  // List<Type> sortedTypes = new ArrayList<Type>();
  //
  // for (Type plType : context.getPlTypes())
  // {
  // addType(plType, context.getComplexTypeMap(), sortedTypes);
  // }
  //
  // if (sortedTypes.size() != context.getPlTypes().size())
  // {
  // throw new RuntimeException();
  // }
  //
  // context.setPlTypes(sortedTypes);
  //
  // }

  // private void addType(Type plType, Map<String, Type> complexTypeMap, List<Type> target)
  // {
  // if (!plType.getDependencies().isEmpty())
  // {
  // for (String typeName : plType.getDependencies())
  // {
  // Type dependencyType = complexTypeMap.get(typeName);
  // if (!target.contains(dependencyType))
  // {
  // addType(dependencyType, complexTypeMap, target);
  // }
  // }
  // }
  //
  // if (!target.contains(plType))
  // {
  // target.add(plType);
  // }
  // }

}
