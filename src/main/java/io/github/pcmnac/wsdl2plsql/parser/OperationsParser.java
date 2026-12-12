package io.github.pcmnac.wsdl2plsql.parser;

import com.predic8.wsdl.AbstractBinding;
import com.predic8.wsdl.AbstractSOAPBinding;
import com.predic8.wsdl.AbstractSOAPBody;
import com.predic8.wsdl.Binding;
import com.predic8.wsdl.BindingElement;
import com.predic8.wsdl.BindingOperation;
import com.predic8.wsdl.ExtensibilityOperation;
import com.predic8.wsdl.Operation;
import com.predic8.wsdl.Port;
import com.predic8.wsdl.PortType;
import com.predic8.wsdl.Service;
import io.github.pcmnac.wsdl2plsql.Context;
import io.github.pcmnac.wsdl2plsql.exception.ParsingException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class OperationsParser {
  private Context context;

  public OperationsParser(Context context) {
    this.context = context;
  }

  public void parse() {
    for (Service service : context.getDefs().getServices()) {
      if (context.getServices() == null
          || context.getServices().length == 0
          || Arrays.asList(context.getServices()).contains(service.getName())) {
        for (Port port : service.getPorts()) {
          Binding binding = port.getBinding();
          if (binding == null) {
            throw new ParsingException("Port '" + port.getName() + "' refers to no binding.");
          }

          Object protocol = binding.getProtocol();
          if (protocol == null) {
            throw new ParsingException(
                "Binding '" + binding.getName() + "' is not a SOAP binding.");
          }

          AbstractBinding abstractBinding = binding.getBinding();

          if (protocol.equals(context.getProtocol())) {
            AbstractSOAPBinding soapBinding = (AbstractSOAPBinding) abstractBinding;

            String defaultStyle = (String) soapBinding.getStyle();
            PortType portType = binding.getPortType();
            if (portType == null) {
              throw new ParsingException(
                  "Binding '" + binding.getName() + "' refers to no port type.");
            }

            for (Operation operation : portType.getOperations()) {
              BindingOperation bindingOperation = binding.getOperation(operation.getName());
              if (bindingOperation == null || bindingOperation.getOperation() == null) {
                throw new ParsingException(
                    "Operation '"
                        + operation.getName()
                        + "' has no SOAP binding in '"
                        + binding.getName()
                        + "'.");
              }

              ExtensibilityOperation extensibilityOperation = bindingOperation.getOperation();

              String operationStyle =
                  extensibilityOperation.getStyle() != null
                      ? extensibilityOperation.getStyle()
                      : defaultStyle;

              if (usesEncoding(bindingOperation)) {
                // SOAP section 5 encoding (use="encoded") is not literal XML: the request would be
                // rejected by the server, so the operation is refused (or skipped with --lenient)
                context.unsupported(
                    "Operation '"
                        + operation.getName()
                        + "' uses SOAP encoding (use=\"encoded\"); only use=\"literal\" is supported.");
                continue;
              }

              OperationParser parser = OperationParser.getInstance(context, operationStyle);

              parser.parse(port, operation, bindingOperation);
            }
          }
        }
      }
    }
  }

  private static boolean usesEncoding(BindingOperation bindingOperation) {
    List<BindingElement> elements = new ArrayList<>();
    if (bindingOperation.getInput() != null) {
      elements.addAll(bindingOperation.getInput().getBindingElements());
    }
    if (bindingOperation.getOutput() != null) {
      elements.addAll(bindingOperation.getOutput().getBindingElements());
    }
    return elements.stream()
        .anyMatch(e -> e instanceof AbstractSOAPBody body && "encoded".equals(body.getUse()));
  }
}
