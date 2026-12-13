# wsdl2plsql

[![CI](https://github.com/pcmnac/wsdl2plsql/actions/workflows/ci.yml/badge.svg)](https://github.com/pcmnac/wsdl2plsql/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/pcmnac/wsdl2plsql)](https://github.com/pcmnac/wsdl2plsql/releases/latest)
[![OpenSSF Scorecard](https://api.securityscorecards.dev/projects/github.com/pcmnac/wsdl2plsql/badge)](https://scorecard.dev/viewer/?uri=github.com/pcmnac/wsdl2plsql)
[![OpenSSF Best Practices](https://www.bestpractices.dev/projects/18098/badge)](https://www.bestpractices.dev/projects/18098)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

> **In short.** `wsdl2plsql` turns a WSDL (SOAP 1.1 or 1.2, document or RPC style) into an Oracle PL/SQL package that calls the service with `UTL_HTTP`:
> typed functions, records and collections for the messages, SOAP fault handling, input validation from the XSD facets, and a test script.
> Use it when an Oracle database must consume a SOAP web service. Do not use it for REST/JSON services, or when you need WS-Security
> signatures or MTOM attachments (not supported).
>
> ```sh
> java -jar wsdl2plsql.jar -i https://example.com/service?wsdl -n pk_service -o out   # then run out/PK_SERVICE_spc.sql and out/PK_SERVICE.sql in Oracle
> ```
>
> Documentation: <https://pcmnac.github.io/wsdl2plsql/> · for AI assistants: [llms.txt](https://pcmnac.github.io/wsdl2plsql/llms.txt), [llms-full.txt](https://pcmnac.github.io/wsdl2plsql/llms-full.txt)

Generates **PL/SQL client code for a SOAP service from its WSDL**. Given a WSDL, it writes an Oracle package (specification and
body) with one function per service operation, plus a test script skeleton. The generated code calls the service over HTTP with
`UTL_HTTP`, builds the SOAP request from typed PL/SQL parameters and maps the response back to PL/SQL values.

It is a plain Java command-line program (parsing is done with the `soa-model-core` library from predic8, templating with Mustache).

## Requirements

- JDK 21 or newer. Nothing else to install: the Maven wrapper downloads Maven itself and verifies it against the checksums in
  `.mvn/wrapper/maven-wrapper.properties`.
- An Oracle database with `UTL_HTTP` (and an ACL that allows it to reach the service) to run the generated code.

## Build and run

```sh
./mvnw -B -ntp verify             # tests, executable jar target/wsdl2plsql.jar, then Spotless and SpotBugs
java -jar target/wsdl2plsql.jar -n pk_calc -i src/test/resources/sample-service.wsdl -o out
```

Options (`-h` prints them):

| Option | Meaning |
| ------ | ------- |
| `-i`, `--wsdl-input <src>` | WSDL location: a local path or a URL |
| `-n`, `--package-name <name>` | PL/SQL package name |
| `-o`, `--output-dir <path>` | Output directory |
| `-s`, `--soap-version <1.1\|1.2\|auto>` | SOAP version of the client. Default `auto`: 1.2 when the WSDL has a SOAP 1.2 binding, otherwise 1.1 |
| `-l`, `--lenient` | Skip, with a warning, schema constructs that cannot be generated (`xs:any`, attributes, ...) instead of failing |
| `-d`, `--debug` | Generate the client with `dbms_output` debugging output |
| `-p`, `--operations-per-package <n>` | Split a big WSDL into several packages (`<name>_partNN`) to stay under PL/SQL program size limits |
| `-ws`, `--wsdl-services <s1,s2...>` / `-wsp <path>` | Only these services (inline or from a `.properties` file, one per line) |
| `-wo`, `--wsdl-operations <o1,o2...>` / `-wop <path>` | Only these operations (same two forms) |

The SOAP version follows the WSDL: a SOAP 1.2 binding produces a 1.2 client (2003 envelope namespace, `application/soap+xml`, 1.2 fault),
otherwise a 1.1 client. `-s` forces a version and fails if the WSDL has no such binding.

### Example

The repository includes a small WSDL, [`src/test/resources/sample-service.wsdl`](src/test/resources/sample-service.wsdl) (a one-operation
calculator). The command above writes three files:

- `PK_CALC_spc.sql`: package specification (record types, exceptions `err_soap_fault`, `err_xml_parsing`, `err_input_validation`, and
  the function `fc_ws_add_request_type(wp_int1, wp_url)`; `wp_url` defaults to the address in the WSDL)
- `PK_CALC.sql`: package body
- `PK_CALC_test.sql`: an anonymous block that calls each function and prints the result and the network time

The exact expected output is committed in [`src/test/resources/golden`](src/test/resources/golden) and checked by
`GeneratorGoldenTest`, which runs the same code path as the command line. If you change the generator on purpose, regenerate those
three files with the command above and review the diff.

## Layout

- `wsdl2plsql.java`: command-line entry point (`commons-cli`), runs the steps below.
- `parser/`: `TypesParser` turns the XSD types into PL/SQL records, varrays and exceptions; `OperationsParser` (with RPC-style and
  document-style variants) turns WSDL operations into functions.
- `type/`, `emitter/`, `Context`: the intermediate model, PL/SQL names and reserved-word handling.
- `writer/`: `SpecWriter`, `FunctionBodyWriter`, `TestsWriter`; shared helper functions (HTTP post, date conversion, base64) come from
  the Mustache template `src/main/resources/util-functions.txt.mustache`.

## Security notes for the generated code

The generated package is a starting point, not a hardened client. What it does and what you must provide:

- **HTTPS needs a wallet.** Call `pk_x.pr_set_wallet('file:/path/to/wallet', wallet_password)` in the session before the first call to an
  `https://` service (the sample's default URL is HTTPS), and keep the wallet password out of source code. Plain `http://` traffic is
  unencrypted.
- **No credentials in the generated code.** Nothing is stored. For HTTP Basic use `pk_x.pr_set_basic_auth(user, password)`, for API keys
  `pk_x.pr_set_header(name, value)`, with secrets read from a protected store; `pk_x.pr_clear_headers` forgets them. Do not paste secrets
  into the WSDL or the generated files.
- **XML injection.** String values are escaped with `dbms_xmlgen.convert(..., dbms_xmlgen.entity_encode)` before they are placed in the
  SOAP envelope, and values read from the response are decoded the same way. Other types are converted by type masks (numbers, dates).
  The element names come from the WSDL, so only generate from a WSDL you trust.
- **Bind variables.** The generated code builds XML, not SQL, so there is no dynamic SQL to bind. When you call the functions from your
  own code, pass values as bind variables or parameters, never by concatenating user input into a SQL string.
- **Network access.** `wp_url` is a function parameter. If your application lets users choose it, you are letting them choose where the
  database connects; keep it fixed or validate it, and use the Oracle network ACL (`DBMS_NETWORK_ACL_ADMIN`) to restrict the reachable hosts.
- The generator itself parses the WSDL and any schema it imports, possibly over the network. Run it only on WSDL files you trust.

Each package also declares `pr_set_timeout`, `pr_set_basic_auth`, `pr_set_wallet`, `pr_set_header` and `pr_clear_headers` to configure
the HTTP client per session (see the documentation site).

## Supply-chain protections

- Every dependency and Maven plugin has an exact version (properties in `pom.xml`); `maven-enforcer-plugin` bans dynamic versions
  and plugin versions left to Maven, and requires dependency convergence.
- The Maven wrapper pins the Maven distribution and the wrapper jar by SHA-256.
- GitHub Actions are pinned by commit SHA; CI has read-only permissions, CodeQL (Java) runs weekly and on pull requests, and pull
  requests get a dependency review.
- Dependabot proposes weekly updates for Maven, GitHub Actions and the hash-pinned documentation tooling (pip), with a 3-day cooldown (7 days for Maven majors).
- Secret scanning with push protection is on, `main` requires the CI check, and an OpenSSF Scorecard workflow tracks these practices.
- No third-party binaries are committed. (Old commits contain jars that were later removed; see the history.)

## History note

The code lives on the default branch since this reorganisation; earlier it was only on the `dev-root` branch under `code/wsdl2plsql`
(the default branch had just a README). Contributors in the history include Paulo Coutinho, Thiago Arrais and Fernando Costa; package
names (`br.gov.serpro...`) came from the original work and were moved to `io.github.pcmnac.wsdl2plsql` once the project was maintained independently.

## Documentation

[Documentation site](https://pcmnac.github.io/wsdl2plsql/), [examples/](./examples/README.md) (three WSDLs with the PL/SQL generated from each), [AGENTS.md](./AGENTS.md) (notes for coding agents), [docs/adr](./docs/adr/README.md) (decision records) and [CONTRIBUTING.md](./CONTRIBUTING.md).

## License

MIT, see [LICENSE](LICENSE). Copyright holder as in that file.
