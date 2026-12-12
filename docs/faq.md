---
description: "Frequently asked questions and the exact limitations: supported Oracle versions, XSD constructs that are rejected, facets left to the server."
---

# FAQ and limitations

## Limitations

- **Constructs rejected with an error** (use `--lenient` to skip them): an `xs:any` directly in the response message and attributes of the message
  element itself (including simple content) and repeating groups. The error names the element or type, so nothing is dropped silently.
- **Not supported at all:** WS-Security (UsernameToken, signatures, encryption) and MTOM/SwA attachments. What the client offers is HTTP Basic
  authentication, extra HTTP headers (for example an API key) and TLS through an Oracle wallet; see [Security](security.md).
- **SOAP encoding (`use="encoded"`, typically `rpc/encoded`) is not supported.** It is not literal XML, so a request built from the schema would be refused by the server. An operation that uses it stops generation with a message; with `--lenient` it is skipped with a warning. Services that still publish `rpc/encoded` (some older Axis 1 and PHP services) need a literal binding.
- **Supported XSD types** are the ones in the [mapping table](concepts.md#type-mapping); anything else stops generation with
  `Unsupported type`.
- **Some facets are left to the server.** `whiteSpace`, range facets on dates, and patterns that use constructs Oracle regular expressions lack (`\p{…}`, `\i`, `\c`, character class subtraction) are not checked in PL/SQL. The generator logs a warning for each.
- **Messages with several body parts** are not supported ("Output Body message must have at most one part").
- **Verified on one Oracle version.** Besides comparing the generated text with the expected output, CI compiles every example in
  Oracle Database Free 23ai and calls the SOAP 1.1 and 1.2 calculators against a mock server (a sum and a fault each). Other Oracle
  versions are not tested: compile the output in your environment and report anything that does not.

## Which Oracle versions work?

The code uses `UTL_HTTP`, `XMLTYPE`, `DBMS_XMLGEN`, `DBMS_LOB` and `UTL_ENCODE`, all long-standing Oracle packages. The generated
specification also uses `BOOLEAN` record fields (PL/SQL only, not usable from plain SQL) and `VARRAY(100000)` collections. It was
written for Oracle 11g/12c-era databases and is tested on 23ai.

## Can I run it in the database?

No: the generator is a Java program that runs on a workstation or CI. Only the generated PL/SQL runs in Oracle.

## The WSDL needs authentication or a proxy

Fetch the WSDL yourself (with `curl`) and pass the local file to `-i`. For the calls at run time see [Security](security.md).

## A name looks wrong or collides with a keyword

Names are derived from the WSDL by [fixed rules](concepts.md). Rename the element in the WSDL, or edit the generated file.

## Why was it moved from `br.gov.serpro`?

The tool started inside an organisation that never maintained or used it. The packages now live under `io.github.pcmnac.wsdl2plsql`.

## How do I contribute?

See [CONTRIBUTING.md](https://github.com/pcmnac/wsdl2plsql/blob/main/CONTRIBUTING.md). Every change to generated output must come with
a regenerated example (`scripts/regenerate-examples.sh`) so the diff shows its effect.
