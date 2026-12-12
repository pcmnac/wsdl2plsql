package io.github.pcmnac.wsdl2plsql.parser;

import com.predic8.wsdl.AbstractBinding;
import com.predic8.wsdl.AbstractSOAPBinding;
import com.predic8.wsdl.Binding;
import com.predic8.wsdl.BindingOperation;
import com.predic8.wsdl.ExtensibilityOperation;
import com.predic8.wsdl.Operation;
import com.predic8.wsdl.Port;
import com.predic8.wsdl.PortType;
import com.predic8.wsdl.Service;
import io.github.pcmnac.wsdl2plsql.Context;
import io.github.pcmnac.wsdl2plsql.exception.ParsingException;
import java.util.Arrays;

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

              OperationParser parser = OperationParser.getInstance(context, operationStyle);

              parser.parse(port, operation, bindingOperation);
            }
          }
        }
      }
    }
  }
}
