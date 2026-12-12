# Roadmap

What is planned, in rough order. It is a statement of intent, not a promise; the [CHANGELOG](CHANGELOG.md) says what has shipped.

## Next

- **Distribution:** the jar, checksums and the container image on GHCR ship with each release. Next, a Homebrew tap. Maven Central only if someone needs the generator as a library or a Maven/Gradle plugin; a command-line tool does not need it.

## Later

- **More of the WSDL/XSD space:** `xs:any` directly in a response message, repeating groups, date-range facets, WS-Addressing headers.
- **Templates:** move more of the static PL/SQL of the writers into Mustache templates, with the golden tests as the safety net.
- **More Oracle versions in CI:** the integration job runs Oracle Database Free; add 19c if an image can be used in CI.
- **Real-world WSDL corpus:** tests against a larger set of published WSDLs, not only the examples.
- **A Maven plugin and an MCP server** so that build tools and AI assistants can call the generator directly.

## Not planned

- REST/JSON clients, SOAP section 5 encoding (`use="encoded"`), MTOM/SwA attachments, WS-Security signing and encryption (the generated client supports HTTP Basic, extra
  headers and a wallet for TLS).

Ideas and corrections are welcome as [issues](https://github.com/pcmnac/wsdl2plsql/issues).
