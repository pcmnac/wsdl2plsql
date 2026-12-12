# calculator-soap12

The [calculator](../calculator/) with a **SOAP 1.2** binding (`soap12` namespace). The generator picks the version from the WSDL, so
the output differs from the 1.1 example in four places:

- the envelope uses `http://www.w3.org/2003/05/soap-envelope`
- `Content-Type: application/soap+xml; charset=utf-8; action="..."` instead of `text/xml` plus a `SOAPAction` header
- faults are read from `Code/Value`, `Reason/Text`, `Node`, `Role` and surface as `ex_soap_fault.m_code`, `m_reason`, ...
- the same `err_soap_fault` exception is raised

```bash
java -jar target/wsdl2plsql.jar -i examples/calculator-soap12/calculator-soap12.wsdl -n pk_calculator_soap12 -o out
# force the other version when a WSDL declares both bindings:
java -jar target/wsdl2plsql.jar -i service.wsdl -n pk_service -o out -s 1.1
```
