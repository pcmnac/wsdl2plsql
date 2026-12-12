package io.github.pcmnac.wsdl2plsql;

import com.predic8.schema.Element;
import com.predic8.schema.SimpleType;
import com.predic8.wsdl.Definitions;
import com.predic8.wsdl.Port;
import com.predic8.wsdl.Service;
import groovy.namespace.QName;
import io.github.pcmnac.wsdl2plsql.emitter.IKeywordEmitter;
import io.github.pcmnac.wsdl2plsql.emitter.ISymbolNameEmitter;
import io.github.pcmnac.wsdl2plsql.exception.ParsingException;
import io.github.pcmnac.wsdl2plsql.type.Exception;
import io.github.pcmnac.wsdl2plsql.type.Function;
import io.github.pcmnac.wsdl2plsql.type.Type;
import io.github.pcmnac.wsdl2plsql.type.def.ITypeDef;
import io.github.pcmnac.wsdl2plsql.util.K;
import io.github.pcmnac.wsdl2plsql.util.U;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.LoggerFactory;

/**
 * @author 04343650413
 */
public class Context {

  private String packageName;

  private List<Type> plTypes = new ArrayList<Type>();

  private List<Function> plFunctions = new ArrayList<Function>();

  private Map<String, Type> complexTypeMap = new HashMap<String, Type>();

  private Map<QName, SimpleType> simpleTypeMap = new HashMap<QName, SimpleType>();

  private Map<String, Exception> exceptions = new HashMap<String, Exception>();

  private List<String> usedCustomTypes = new ArrayList<String>();

  private List<String> functionsToGenerate = new ArrayList<String>();

  private List<String> usedExceptions = new ArrayList<String>();

  private IKeywordEmitter keywordEmitter;

  private ISymbolNameEmitter symbolNameEmitter;

  private Definitions defs;

  private String protocol;

  private boolean lenient;

  private final List<String> ignored = new ArrayList<>();

  private String soapFaultExceptionId;

  private String inputValidationExceptionId;

  private String xmlParsingExceptionId;

  private Map<String, String> namespacePrefixes = new HashMap<String, String>();

  private int exceptionId = 20000;

  private String[] services;

  private boolean debugging;

  public String getPackageName() {
    return packageName;
  }

  public void setPackageName(String packageName) {
    this.packageName = packageName;
  }

  public Context(Definitions defs) {
    this.defs = defs;
    mapNamespaces();
  }

  public List<Type> getPlTypes() {
    return plTypes;
  }

  public void setPlTypes(List<Type> plTypes) {
    this.plTypes = plTypes;
  }

  public List<Function> getPlFunctions() {
    return plFunctions;
  }

  private Map<String, Type> getComplexTypeMap() {
    return complexTypeMap;
  }

  public Map<QName, SimpleType> getSimpleTypeMap() {
    return simpleTypeMap;
  }

  public Definitions getDefs() {
    return defs;
  }

  public IKeywordEmitter getKeywordEmitter() {
    return keywordEmitter;
  }

  public void setKeywordEmitter(IKeywordEmitter keywordEmitter) {
    this.keywordEmitter = keywordEmitter;
  }

  public ISymbolNameEmitter getSymbolNameEmitter() {
    return symbolNameEmitter;
  }

  public void setSymbolNameEmitter(ISymbolNameEmitter symbolNameEmitter) {
    this.symbolNameEmitter = symbolNameEmitter;
  }

  public String getProtocol() {
    return protocol;
  }

  /**
   * When true, constructs the generator cannot represent are skipped with a warning, not rejected.
   */
  public void setLenient(boolean lenient) {
    this.lenient = lenient;
  }

  /**
   * Reports a schema construct that cannot be represented in PL/SQL. Generation stops with an
   * error, unless lenient mode was asked for: then it is logged and left out of the generated code.
   */
  public void unsupported(String what) {
    if (!lenient) {
      throw new ParsingException(
          what
              + " Fix the WSDL, or use --lenient to generate without it (the request will lack it).");
    }
    ignored.add(what);
    LoggerFactory.getLogger(Context.class).warn("Ignored, not supported: {}", what);
  }

  /**
   * A facet that is left unchecked in the generated code. Only a warning: the value is still sent,
   * the server validates it.
   */
  public void warn(String what) {
    LoggerFactory.getLogger(Context.class).warn("Not validated in PL/SQL: {}", what);
  }

  /** Constructs skipped in lenient mode. */
  public List<String> getIgnored() {
    return ignored;
  }

  /** The real envelope namespace of the SOAP version being generated. */
  public String getEnvelopeNamespace() {
    return K.Protocol.SOAP_1_2.equals(protocol) ? K.Uri.SOAP_12_ENVELOPE : K.Uri.SOAP_11_ENVELOPE;
  }

  public boolean isSoap12() {
    return K.Protocol.SOAP_1_2.equals(protocol);
  }

  public void setProtocol(String protocol) {
    this.protocol = protocol;
  }

  public boolean containsSimpleType(QName simpleTypeName) {
    return getSimpleTypeMap().containsKey(simpleTypeName);
  }

  public SimpleType getSimpleType(QName simpleTypeName) {
    return getSimpleTypeMap().get(simpleTypeName);
  }

  public boolean containsCustomType(String typeId) {
    return getComplexTypeMap().containsKey(typeId);
  }

  public Type getCustomType(String typeId) {
    return getComplexTypeMap().get(typeId);
  }

  public Collection<Type> getCustomTypes() {
    return getComplexTypeMap().values();
  }

  public void registerCustomType(Type type) {
    getComplexTypeMap().put(type.getId(), type);
  }

  public void registerFunction(Function function) {
    getPlFunctions().add(function);
  }

  public void registerException(Exception exception, String id) {
    if (!exceptions.containsKey(exception.getId())) {
      exceptions.put(id, exception);
    }
  }

  public void registerException(Exception exception) {
    registerException(exception, exception.getId());
  }

  public Collection<Exception> getExceptions() {
    return exceptions.values();
  }

  public void registerUsedType(ITypeDef type) {
    if (!usedCustomTypes.contains(type.getId())) {
      usedCustomTypes.add(type.getId());
    }
  }

  public boolean isElegible(Type type) {
    return usedCustomTypes.contains(type.getId());
  }

  public void registerUsedException(Exception exception) {
    if (!usedExceptions.contains(exception.getId())) {
      usedExceptions.add(exception.getId());

      if (exception.getType() != null) {
        registerUsedType(exception.getType());
      }
    }
  }

  public boolean isElegible(Exception exception) {
    return usedExceptions.contains(exception.getId());
  }

  public boolean isElegible(Function function) {
    return functionsToGenerate.contains(function.getElement().getName());
  }

  public void makeElegible(String functionName) {
    functionsToGenerate.add(functionName);
  }

  public void clear() {
    functionsToGenerate.clear();
    usedCustomTypes.clear();
    usedExceptions.clear();
    U.clear();
  }

  public Element findElement(Element element) {
    return U.findElement(element, getDefs());
  }

  /** A global attribute declaration, looked up in every schema of the WSDL; null when absent. */
  public com.predic8.schema.Attribute findAttribute(groovy.namespace.QName name) {
    for (com.predic8.wsdl.Types types : getDefs().getTypes()) {
      if (types == null) {
        continue;
      }
      for (com.predic8.schema.Schema schema : types.getAllSchemas()) {
        com.predic8.schema.Attribute attribute = schema.getAttribute(name);
        if (attribute != null) {
          return attribute;
        }
      }
    }
    return null;
  }

  public String getPrefix(String namespace) {
    return namespacePrefixes.containsKey(namespace) ? namespacePrefixes.get(namespace) : "";
  }

  @SuppressWarnings("unchecked")
  private void mapNamespaces() {
    Map<String, String> nsc = (Map<String, String>) getDefs().getNamespaceContext();

    int count = 1;
    for (String prefix : nsc.keySet()) {
      if ("".equals(prefix)) {
        prefix = "ns" + count++;

        while (namespacePrefixes.containsValue(prefix)) {
          prefix = "ns" + count++;
        }
        namespacePrefixes.put(nsc.get(""), prefix);
      } else {
        namespacePrefixes.put(nsc.get(prefix), prefix);
      }
    }

    if (!namespacePrefixes.containsKey(K.Uri.SOAP_ENVELOPE)) {
      String prefix = "soapenv";
      int i = 0;

      while (namespacePrefixes.containsValue(prefix)) {
        prefix = "soapenv" + i++;
      }

      namespacePrefixes.put(K.Uri.SOAP_ENVELOPE, prefix);
    }
  }

  public String toQName(String name, String namespace) {
    if (namespacePrefixes.containsKey(namespace)) {
      name = namespacePrefixes.get(namespace) + ":" + name;
    }

    return name;
  }

  public String generateNamespaceDeclarations() {

    StringBuilder decl = new StringBuilder();

    for (Map.Entry<String, String> entry : namespacePrefixes.entrySet()) {
      String uri = entry.getKey();
      if (K.Uri.SOAP_ENVELOPE.equals(uri)) {
        uri = getEnvelopeNamespace();
      }
      decl.append("xmlns:").append(entry.getValue()).append("=\"").append(uri).append("\" ");
    }

    return decl.toString();
  }

  public void registerSoapFaultException(Exception exception) {
    registerException(exception);
    soapFaultExceptionId = exception.getId();
  }

  public Exception getSoapFaultException() {
    return exceptions.get(soapFaultExceptionId);
  }

  public void registerInputValidationException(Exception exception) {
    registerException(exception);
    inputValidationExceptionId = exception.getId();
  }

  public Exception getInputValidationException() {
    return exceptions.get(inputValidationExceptionId);
  }

  public void registerXmlParsingException(Exception exception) {
    registerException(exception);
    xmlParsingExceptionId = exception.getId();
  }

  public Exception getXmlParsingException() {
    return exceptions.get(xmlParsingExceptionId);
  }

  /**
   * Chooses the SOAP version from the bindings of the WSDL. With no preference the newest version
   * found wins (1.2 over 1.1).
   *
   * @param preferredProtocol {@link K.Protocol#SOAP_1_1}, {@link K.Protocol#SOAP_1_2} or null
   * @param strict when true and the preferred version is not in the WSDL, fail instead of falling
   *     back to the other one
   */
  public void resolveProtocol(String preferredProtocol, boolean strict) {
    String[] supported = {K.Protocol.SOAP_1_2, K.Protocol.SOAP_1_1};

    if (getDefs().getServices().isEmpty()) {
      throw new ParsingException("The WSDL does not declare any service.");
    }

    Set<String> found = new LinkedHashSet<>();
    for (Service service : getDefs().getServices()) {
      for (Port port : service.getPorts()) {
        if (port.getBinding() == null) {
          throw new ParsingException("Port '" + port.getName() + "' refers to no binding.");
        }
        Object protocol = port.getBinding().getProtocol();
        if (protocol != null) {
          found.add(protocol.toString());
        }
      }
    }

    if (preferredProtocol != null && found.contains(preferredProtocol)) {
      setProtocol(preferredProtocol);
      return;
    }
    if (preferredProtocol != null && strict) {
      throw new ParsingException(
          "The WSDL has no "
              + K.Protocol.label(preferredProtocol)
              + " binding (found: "
              + found.stream().map(K.Protocol::label).toList()
              + ").");
    }
    for (String supportedProtocol : supported) {
      if (found.contains(supportedProtocol)) {
        setProtocol(supportedProtocol);
        return;
      }
    }
    throw new ParsingException("No supported protocol found in WSDL (SOAP 1.1 or 1.2 binding).");
  }

  public void resolveProtocol(String preferredProtocol) {
    resolveProtocol(preferredProtocol, false);
  }

  public int nextExceptionId() {
    return - ++exceptionId;
  }

  public String[] getServices() {
    return services;
  }

  public void setServices(String[] services) {
    this.services = services;
  }

  public void setDebuggingMode(boolean b) {
    this.debugging = b;
  }

  public boolean isDebuggingMode() {
    return this.debugging;
  }
}
