# Changelog

All notable changes are listed here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/);
versions follow [Semantic Versioning](https://semver.org/).

## [Unreleased]

## [1.1.0] - 2026-12-12

### Fixed
- An operation with `use="encoded"` (rpc/encoded) is refused with a message, or skipped with `--lenient`. Before, the tool generated literal XML that the server would reject.

### Added
- `xs:group` references (named groups) are expanded in place, in a type or as the whole content of a message element. The `minOccurs` of the reference itself is not exposed by the schema library, so a group is treated as present.
- `totalDigits` and `fractionDigits` facets on numeric types become input checks.
- Simple content (`<Price currency="USD">9.99</Price>`): the text becomes a `m_value` field next to the attribute fields. An element with attributes but no text is left out of the request.

### Changed
- The release workflow builds the jar once and reuses it for the container image and the release, so only one job reaches Maven Central.

## [1.0.0] - 2026-12-12

First release. From here on the compatibility policy in [GOVERNANCE.md](GOVERNANCE.md) applies.

### Added
- SOAP 1.2 support, chosen from the WSDL bindings or with `-s 1.1|1.2|auto`.
- `xs:choice`, nested groups, attributes and multi-element responses in the generated records.
- `--lenient` to skip, with a warning, schema constructs that cannot be generated; otherwise the tool fails with a clear message.
- Generated runtime configuration: `pr_set_timeout`, `pr_set_basic_auth`, `pr_set_wallet`, `pr_set_header`, `pr_clear_headers`.
- UTF-8 request bodies with a correct byte `Content-Length`; HTTP status checked after the fault block.
- `--version`.
- Oracle integration tests in CI against a strict SOAP mock, a documentation site, examples and ADRs.

- Input validation from the XSD facets `length`, `minLength`, `maxLength`, `pattern` and numeric ranges, besides `enumeration`.
- `xs:list` and `xs:union` simple types (sent as text) instead of crashing the generator.
- A WSDL that is incomplete or inconsistent (missing binding, port type, soap:body, names or references) is refused with a message that says what is wrong, instead of a stack trace.
- `xs:any` inside a type as a raw XML `CLOB` field.
- Attributes declared with `ref` (a global attribute, or `xml:lang`/`xml:space`) and attributes with an inline simple type.
- A required `nillable` element sent without a value carries `xsi:nil="true"`.
- `llms.txt`, `llms-full.txt`, Markdown copies of every page, per-page descriptions, JSON-LD and `robots.txt` on the documentation site; `CITATION.cff`.

### Changed
- Java package moved from `br.gov.serpro` to `io.github.pcmnac.wsdl2plsql`.
- Generated scripts end with `/` so they run in SQL*Plus and SQLcl.

### Fixed
- Several generated-code errors found by compiling and running the output on Oracle Free (see the git history).

[Unreleased]: https://github.com/pcmnac/wsdl2plsql/compare/v1.1.0...HEAD
[1.1.0]: https://github.com/pcmnac/wsdl2plsql/compare/v1.0.0...v1.1.0
[1.0.0]: https://github.com/pcmnac/wsdl2plsql/releases/tag/v1.0.0
