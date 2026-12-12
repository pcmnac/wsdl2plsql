package io.github.pcmnac.wsdl2plsql.parser;

import com.predic8.schema.ComplexType;
import com.predic8.schema.Element;
import com.predic8.schema.ModelGroup;
import com.predic8.schema.Schema;
import com.predic8.schema.SchemaComponent;
import com.predic8.schema.TypeDefinition;
import com.predic8.wsdl.AbstractSOAPBody;
import com.predic8.wsdl.AbstractSOAPFault;
import com.predic8.wsdl.AbstractSOAPHeader;
import com.predic8.wsdl.BindingElement;
import com.predic8.wsdl.BindingFault;
import com.predic8.wsdl.BindingInput;
import com.predic8.wsdl.BindingOperation;
import com.predic8.wsdl.BindingOutput;
import com.predic8.wsdl.ExtensibilityOperation;
import com.predic8.wsdl.Fault;
import com.predic8.wsdl.Operation;
import com.predic8.wsdl.Part;
import com.predic8.wsdl.Port;
import com.predic8.wsdl.Types;
import groovy.namespace.QName;
import io.github.pcmnac.wsdl2plsql.Context;
import io.github.pcmnac.wsdl2plsql.exception.ParsingException;
import io.github.pcmnac.wsdl2plsql.type.ElementInfo;
import io.github.pcmnac.wsdl2plsql.type.Exception;
import io.github.pcmnac.wsdl2plsql.type.Function;
import io.github.pcmnac.wsdl2plsql.type.Parameter;
import io.github.pcmnac.wsdl2plsql.type.VarrayType;
import io.github.pcmnac.wsdl2plsql.type.def.ArrayTypeDef;
import io.github.pcmnac.wsdl2plsql.type.def.ComplexTypeDef;
import io.github.pcmnac.wsdl2plsql.type.def.ITypeDef;
import io.github.pcmnac.wsdl2plsql.type.def.SimpleTypeDef;
import io.github.pcmnac.wsdl2plsql.type.def.XsdTypeDef;
import io.github.pcmnac.wsdl2plsql.util.K;
import io.github.pcmnac.wsdl2plsql.util.U;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class OperationParser {
  private static final Logger L = LoggerFactory.getLogger(OperationParser.class);

  private Context context;

  protected OperationParser() {}

  public static OperationParser getInstance(Context context, String style) {
    OperationParser parser = null;

    if (style.equals(K.Style.RPC)) {
      parser = RpcStyleOperationParser.getInstance();
    } else if (style.equals(K.Style.DOCUMENT)) {
      parser = DocumentStyleOperationParser.getInstance();
    }

    if (parser != null) {
      parser.setContext(context);
    }

    return parser;
  }

  public Context getContext() {
    return context;
  }

  public void setContext(Context context) {
    this.context = context;
  }

  public void parse(Port port, Operation operation, BindingOperation bindingOperation) {
    BindingInput bindingInput = bindingOperation.getInput();
    if (bindingInput == null) {
      throw new ParsingException(
          "Operation '" + operation.getName() + "' has no input in its binding.");
    }
    ExtensibilityOperation extensibilityOperation = bindingOperation.getOperation();

    AbstractSOAPBody inputSoapBody = null;
    AbstractSOAPHeader inputSoapHeader = null;

    for (BindingElement bindingElement : bindingInput.getBindingElements()) {
      if (bindingElement instanceof AbstractSOAPBody) {
        inputSoapBody = (AbstractSOAPBody) bindingElement;
      } else if (bindingElement instanceof AbstractSOAPHeader) {
        inputSoapHeader = (AbstractSOAPHeader) bindingElement;
      }
    }

    // FUNCTION
    if (inputSoapBody == null) {
      throw new ParsingException(
          "Operation '" + operation.getName() + "' has no soap:body in its input binding.");
    }

    Function function = createFunctionAndInputParameters(operation, inputSoapBody);

    if (operation.getDocumentation() != null) {
      function.setDocumentation(operation.getDocumentation().getContent());
    }

    // INPUT HEADER

    if (inputSoapHeader != null) {
      Parameter inHeaderParameter =
          partToParam(inputSoapHeader.getPart(), function, Parameter.Direction.IN, true);
      function.setInputHeader(inHeaderParameter);
    }

    // OUTPUT

    AbstractSOAPBody outputSoapBody = null;
    AbstractSOAPHeader outputSoapHeader = null;

    BindingOutput bindingOutput = bindingOperation.getOutput();
    if (bindingOutput == null) {
      throw new ParsingException(
          "Operation '" + operation.getName() + "' has no output in its binding.");
    }

    for (BindingElement bindingElement : bindingOutput.getBindingElements()) {
      if (bindingElement instanceof AbstractSOAPBody) {
        outputSoapBody = (AbstractSOAPBody) bindingElement;
      } else if (bindingElement instanceof AbstractSOAPHeader) {
        outputSoapHeader = (AbstractSOAPHeader) bindingElement;
      }
    }

    if (outputSoapHeader != null) {
      Parameter outHeaderParameter =
          partToParam(outputSoapHeader.getPart(), function, Parameter.Direction.OUT, true);
      function.setOutputHeader(outHeaderParameter);
    }

    if (outputSoapBody != null) {
      if (outputSoapBody.getParts() == null || outputSoapBody.getParts().isEmpty()) {
        L.debug("Function output has no parts: {}", function.getElement().getName());
      } else if (outputSoapBody.getParts().size() == 1) {
        Part part = outputSoapBody.getParts().get(0);
        ComplexType responseRecord = multiChildResponse(part);
        if (responseRecord != null) {
          // Several child elements: the function returns one record with a field for each.
          Element wrapper = context.findElement(part.getElement());
          function.setReturnType(responseRecordType(wrapper, responseRecord));
          function.setReturnElement(new ElementInfo(wrapper));
          function.setReturnsResponseRecord(true);
        } else {
          function.setReturnType(extractReturnType(part));
          if (function.getReturnType() != null) {
            function.setReturnElement(getResultElement(part));
          }
        }
      } else {
        throw new ParsingException("Output Body message must have at most one part!");
      }
    } else {
      L.debug("Function without output: {}", function.getElement().getName());
    }

    // FAULTS

    processFaults(operation, bindingOperation, function);

    if (port.getAddress() == null) {
      throw new ParsingException("Port '" + port.getName() + "' has no address.");
    }
    function.setDefaultLocation(port.getAddress().getLocation());
    function.setSoapAction(extensibilityOperation.getSoapAction());

    getContext().registerFunction(function);
  }

  protected abstract Function createFunctionAndInputParameters(
      Operation operation, AbstractSOAPBody inputSoapBody);

  protected abstract ElementInfo getResultElement(Part part);

  protected ITypeDef getTypeDef(QName type) {
    ITypeDef def = null;

    if (U.isNativeSchemaType(type)) {
      def = new XsdTypeDef(context, type);
    } else if (context.containsSimpleType(type)) {
      def = new SimpleTypeDef(context, context.getSimpleType(type));
    } else {
      def = new ComplexTypeDef(context, type);
    }

    return def;
  }

  protected ITypeDef getTypeDef(TypeDefinition type) {
    return getTypeDef(type.getQname());
  }

  protected ComplexType getComplexType(Element element) {
    ComplexType complexType = null;

    if (element.getEmbeddedType() != null) {
      if (element.getEmbeddedType() instanceof ComplexType) {
        complexType = (ComplexType) element.getEmbeddedType();
      }
    } else if (element.getType() != null) {
      for (Types types : context.getDefs().getTypes()) {
        for (Schema schema : types.getAllSchemas()) {
          TypeDefinition typeDefinition = schema.getType(element.getType());
          if (typeDefinition != null && typeDefinition instanceof ComplexType) {
            complexType = (ComplexType) typeDefinition;
            break;
          }
        }
      }
    }

    return complexType;
  }

  /** The response type when the response element has more than one child element, else null. */
  private ComplexType multiChildResponse(Part part) {
    if (part.getType() != null || part.getElement() == null) {
      return null;
    }
    ComplexType complexType = getComplexType(context.findElement(part.getElement()));
    if (complexType != null && ContentModel.elementsOf(context, complexType).size() > 1) {
      ContentModel.rejectAttributes(context, complexType);
      return complexType;
    }
    return null;
  }

  /** Makes sure the response type has a record (an anonymous one is named after its element). */
  private ITypeDef responseRecordType(Element wrapper, ComplexType complexType) {
    if (complexType.getName() == null) {
      complexType.setName(wrapper.getName());
      complexType.setQname(new QName(complexType.getNamespaceUri(), wrapper.getName()));
      new TypesParser(context).dissectComplexType(complexType);
    }
    return new ComplexTypeDef(context, complexType.getQname());
  }

  protected ITypeDef extractReturnType(Part part) {
    ITypeDef returnType = null;
    if (part.getType() != null) {
      returnType = getTypeDef(part.getType());
    } else if (part.getElement() != null) {
      Element resultElement = context.findElement(part.getElement());
      ComplexType complexType = getComplexType(resultElement);
      if (complexType == null) {
        throw new ParsingException(
            "The response element '" + resultElement.getName() + "' must have a complex type.");
      }
      ContentModel.rejectAttributes(context, complexType);

      SchemaComponent schemaComponent = complexType.getModel();

      if (schemaComponent instanceof ModelGroup) {
        ModelGroup modelGroup = (ModelGroup) schemaComponent;
        if (modelGroup.getParticles().stream().anyMatch(p -> p instanceof com.predic8.schema.Any)) {
          context.unsupported(
              "the response element '"
                  + resultElement.getName()
                  + "' contains an xs:any wildcard directly (it is supported inside the types it contains).");
        }
        if (modelGroup.getElements().size() > 1) {
          throw new ParsingException(
              "Return complex type should be at most one child:" + complexType);
        }

        if (!modelGroup.getElements().isEmpty()) {
          Element partElement = complexType.getSequence().getElements().get(0);

          boolean isArray =
              partElement.getMaxOccurs().equals("unbounded")
                  || Integer.parseInt(partElement.getMaxOccurs()) > 1;

          returnType = getTypeDef(partElement.getType());

          if (isArray) {
            VarrayType arrayType = new VarrayType(getContext(), returnType);

            returnType = new ArrayTypeDef(getContext(), arrayType.getType());
          }
        }
      } else {
        throw new ParsingException("schemaComponent should be a valid model group:" + complexType);
      }
    }

    return returnType;
  }

  protected Parameter partToParam(
      Part part, Function function, Parameter.Direction direction, boolean header) {
    Parameter param = null;
    if (part.getType() != null) {
      param =
          new Parameter(getContext(), function, new ElementInfo(part.getName()), direction, header);
      param.setType(getTypeDef(part.getType()));

    } else if (part.getElement() != null) {
      Element element = getContext().findElement(part.getElement());

      boolean isArray =
          element.getMaxOccurs().equals("unbounded")
              || Integer.parseInt(element.getMaxOccurs()) > 1;

      param = new Parameter(getContext(), function, new ElementInfo(element), direction, header);

      ITypeDef parameterType = getTypeDef(element.getType());

      if (isArray) {
        VarrayType arrayType = new VarrayType(getContext(), parameterType);

        parameterType = new ArrayTypeDef(getContext(), arrayType.getType());
      }

      param.setType(parameterType);
    }

    if (param == null) {
      throw new ParsingException("Part doesn't have neither type nor element attributes");
    }

    return param;
  }

  protected void processFaults(
      Operation operation, BindingOperation bindingOperation, Function function) {

    for (BindingFault bindingFault : bindingOperation.getFaults()) {
      AbstractSOAPFault abstractSOAPFault = null;
      for (BindingElement bindingElement : bindingFault.getBindingElements()) {
        if (bindingElement instanceof AbstractSOAPFault) {
          abstractSOAPFault = (AbstractSOAPFault) bindingElement;
        }
      }

      if (abstractSOAPFault != null) {
        for (Fault fault : operation.getFaults()) {
          if (fault.getQName().equals(abstractSOAPFault.getQName())) {
            if (fault.getMessage().getParts().size() == 1) {
              Part part = fault.getMessage().getParts().get(0);
              Exception exception = null;

              if (part.getType() != null) {
                exception = new Exception(getContext(), new ElementInfo(part.getName()));
                exception.setType(getTypeDef(part.getType()));
              } else if (part.getElement() != null) {
                Element partElement = getContext().findElement(part.getElement());
                exception = new Exception(getContext(), new ElementInfo(partElement));
                exception.setType(getTypeDef(partElement.getType()));
              }

              if (exception != null) {
                function.addException(exception);
                getContext().registerException(exception);
              }
            } else {
              throw new ParsingException("Fault message MUST have a single part.");
            }
            break;
          }
        }
      }
    }
  }
}
