# Roadmap

What is planned, in rough order. It is a statement of intent, not a promise; the [CHANGELOG](CHANGELOG.md) says what has shipped.

## Next

- **1.0.0 follow-up:** the release workflow reuses the jar for the container image (a first run hit the Maven Central rate limit).
- **Distribution:** the container image on GHCR is built by the release workflow from the first tag; then a Homebrew tap, and Maven Central if there is demand for using the generator as a library.

## Later

- **More of the WSDL/XSD space:** `xs:any` directly in a response message, `xs:group` references, simple content (text with
  attributes), repeating groups, `totalDigits`/`fractionDigits` and date-range facets, WS-Addressing headers.
- **Templates:** move more of the static PL/SQL of the writers into Mustache templates, with the golden tests as the safety net.
- **More Oracle versions in CI:** the integration job runs Oracle Database Free; add 19c if an image can be used in CI.
- **Real-world WSDL corpus:** tests against a larger set of published WSDLs, not only the examples.
- **A Maven plugin and an MCP server** so that build tools and AI assistants can call the generator directly.

## Not planned

- REST/JSON clients, MTOM/SwA attachments, WS-Security signing and encryption (the generated client supports HTTP Basic, extra
  headers and a wallet for TLS).

Ideas and corrections are welcome as [issues](https://github.com/pcmnac/wsdl2plsql/issues).
