# Governance

wsdl2plsql is maintained by one person, [@pcmnac](https://github.com/pcmnac), who has the final say on direction and merges.
This page says how decisions are made so that contributors know what to expect.

## How changes happen

- Everything goes through a pull request to `main`; nobody, including the maintainer, pushes to `main`.
- A pull request needs the required checks green: build, tests, formatting and static analysis (`check`) and, once enabled, the
  Oracle integration job. Dependency review and CodeQL run on every pull request.
- Behavior of the generated PL/SQL changes only with a test and an explanation of the diff (see the golden files in
  [CONTRIBUTING.md](CONTRIBUTING.md)).
- Larger or hard-to-reverse choices (build tooling, template engine, supported Oracle versions) are recorded as
  [decision records](docs/adr/README.md) before they are implemented.

## Compatibility

- Versions follow [Semantic Versioning](https://semver.org/). Until 1.0.0 the command-line options and the shape of the generated
  PL/SQL may change in minor versions; every such change is in the [CHANGELOG](CHANGELOG.md).
- From 1.0.0, a change to an option or to the public signature of generated code (function, record and exception names, parameter
  order) is a major version.

## Security

Report vulnerabilities privately, as described in [SECURITY.md](SECURITY.md). Releases are built by a workflow from a tag, with a
checksum, an SBOM and a build-provenance attestation, and are published by the maintainer by hand.

## Becoming a maintainer

Contributors who have landed several reviewed changes and show care for the generated code's compatibility can be invited to
review and merge. Open an issue to say you are interested.

## Conduct

Everyone follows the [Code of Conduct](CODE_OF_CONDUCT.md).
