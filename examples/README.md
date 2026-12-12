# Examples

Three small WSDLs, each with the PL/SQL that wsdl2plsql generates from it. Read the `generated/`
folders to see exactly what you get before you install anything.

| Example | Style | What it shows | Package |
|---|---|---|---|
| [calculator](calculator/) | document/literal | The smallest useful service: two integers in, one number out | `pk_calculator` |
| [calculator-soap12](calculator-soap12/) | document/literal, SOAP 1.2 | The same calculator with a `soap12` binding: 2003 envelope namespace, `application/soap+xml`, SOAP 1.2 fault | `pk_calculator_soap12` |
| [bookstore](bookstore/) | document/literal | Records, `VARRAY`s, a restricted simple type, dates, booleans, binary data, several operations | `pk_bookstore` |
| [weather-rpc](weather-rpc/) | RPC/literal, no `<types>` | Parts typed directly with XSD types and no schema section | `pk_weather` |

## Reproduce

```bash
./mvnw -B -ntp package
java -jar target/wsdl2plsql.jar -i examples/calculator/calculator.wsdl -n pk_calculator -o /tmp/out
```

Every file in `generated/` is produced by `scripts/regenerate-examples.sh`, and `ExamplesTest`
fails the build when a committed file no longer matches what the tool produces, so these folders
are always current.

## Each generation writes three files

| File | Content |
|---|---|
| `PK_X_spc.sql` | Package specification: types, exceptions, function signatures with documentation |
| `PK_X.sql` | Package body: XML building, the HTTP call, response parsing, fault handling |
| `PK_X_test.sql` | An anonymous block that calls every operation, to adapt into a real test |

The generated code needs the Oracle `UTL_HTTP` package and network access to the service (an ACL
entry on 11g and later). See the main [README](../README.md) for the full option list.
