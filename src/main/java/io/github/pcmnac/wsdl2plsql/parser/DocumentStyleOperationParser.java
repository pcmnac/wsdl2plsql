package io.github.pcmnac.wsdl2plsql.parser;

import com.predic8.schema.ComplexType;
import com.predic8.schema.Element;
import com.predic8.wsdl.AbstractSOAPBody;
import com.predic8.wsdl.Operation;
import com.predic8.wsdl.Part;
import io.github.pcmnac.wsdl2plsql.exception.ParsingException;
import io.github.pcmnac.wsdl2plsql.type.ElementInfo;
import io.github.pcmnac.wsdl2plsql.type.Function;
import io.github.pcmnac.wsdl2plsql.type.Parameter;
import io.github.pcmnac.wsdl2plsql.type.VarrayType;
import io.github.pcmnac.wsdl2plsql.type.def.ArrayTypeDef;
import io.github.pcmnac.wsdl2plsql.type.def.ITypeDef;
import java.util.ArrayList;
import java.util.List;

public class DocumentStyleOperationParser extends OperationParser {
  private static final DocumentStyleOperationParser INSTANCE = new DocumentStyleOperationParser();

  private DocumentStyleOperationParser() {}

  public static DocumentStyleOperationParser getInstance() {
    return INSTANCE;
  }

  private List<Parameter> extractParameters(ComplexType message, Function function) {
    List<Parameter> parameters = new ArrayList<Parameter>();

    ContentModel.rejectAttributes(getContext(), message);
    {
      for (ContentModel.Particle particle : ContentModel.elementsOf(getContext(), message)) {
        Element element = getContext().findElement(particle.element());

        boolean isArray =
            element.getMaxOccurs().equals("unbounded")
                || Integer.parseInt(element.getMaxOccurs()) > 1;

        if (element.getType() != null) {
          ElementInfo elementInfo = new ElementInfo(element);
          if (particle.optional()) {
            elementInfo.setOptional(true);
          }
          Parameter parameter = new Parameter(getContext(), function, elementInfo);

          ITypeDef parameterType = getTypeDef(element.getType());

          if (isArray) {
            VarrayType arrayType = new VarrayType(getContext(), parameterType);

            parameterType = new ArrayTypeDef(getContext(), arrayType.getType());
          }

          parameter.setType(parameterType);
          parameters.add(parameter);
        }
      }
    }

    return parameters;
  }

  @Override
  protected Function createFunctionAndInputParameters(
      Operation operation, AbstractSOAPBody inputSoapBody) {
    Function function = null;

    if (inputSoapBody.getParts().size() == 1) {
      Part operationPart = inputSoapBody.getParts().get(0);

      if (operationPart.getElement() != null) {
        // Function

        Element operationElement = getContext().findElement(operationPart.getElement());
        ElementInfo operationElementInfo = new ElementInfo(operationElement);
        function = new Function(getContext(), operationElementInfo);

        ComplexType inputComplexType = getComplexType(operationElement);

        function.getParameters().addAll(extractParameters(inputComplexType, function));
      } else {
        throw new ParsingException(
            "document style message part must define \"element\" attribute!");
      }

    } else {
      throw new ParsingException("Body must have a single <part> element!");
    }

    return function;
  }

  @Override
  protected ElementInfo getResultElement(Part part) {
    ElementInfo elementInfo = null;

    if (part.getElement() != null) {
      Element resultElement = getContext().findElement(part.getElement());
      ComplexType complexType = getComplexType(resultElement);

      if (complexType.getSequence().getElements().size() != 1) {
        throw new ParsingException("Unknown format: Return complex type should be only one child");
      }

      elementInfo = new ElementInfo(complexType.getSequence().getElements().get(0));
    } else {
      throw new ParsingException(
          "In document/wrapped style, result part element must be a complex type with a single element");
    }

    return elementInfo;
  }
}
