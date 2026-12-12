# FAQ and limitations

## Limitations

- **One output element per operation.** A response with several sibling child elements fails with "Return complex type should be at
  most one child". Wrap them in one element in the contract if you control it.
- **Supported XSD types** are the ones in the [mapping table](concepts.md#type-mapping); anything else stops generation with
  `Unsupported type`.
- **Only enumeration facets are enforced.** Length, pattern and range restrictions map to the base type with no check.
- **Messages with several body parts** are not supported ("Output Body message must have at most one part").
- **`Content-Length` counts characters, not bytes** (`length(wp_data)`), so non-ASCII payloads should be tested against your service.
- **Envelope version.** The generated envelope uses the `http://schemas.xmlsoap.org/soap/envelope/` namespace and a `text/xml`
  content type. Check it against your service if it requires another SOAP version.
- **Exit status.** On a generation error the command prints the problem and exits with status 0 (see [CLI](cli.md#exit-status-and-errors)).
- **Not compiled in CI.** The tests compare the generated text with the expected output; the PL/SQL is not yet compiled against an
  Oracle database in this repository's CI. Compile it in your environment, and report anything that does not.

## Which Oracle versions work?

The code uses `UTL_HTTP`, `XMLTYPE`, `DBMS_XMLGEN`, `DBMS_LOB` and `UTL_ENCODE`, all long-standing Oracle packages. The generated
specification also uses `BOOLEAN` record fields (PL/SQL only, not usable from plain SQL) and `VARRAY(100000)` collections. It was
written for Oracle 11g/12c-era databases; compile it on your version and report problems.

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
