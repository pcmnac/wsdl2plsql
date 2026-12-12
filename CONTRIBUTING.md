# Contributing

## Setup

Requires JDK 21 or newer. Use the Maven wrapper (`./mvnw`); it downloads Maven and verifies its checksum.

## Check before a PR

```sh
./mvnw -B -ntp verify
```

Runs the enforcer rules, the tests (including the golden-file test), builds `target/wsdl2plsql.jar`, then Spotless and SpotBugs.
CI runs the same command. Run `./mvnw spotless:apply` to fix formatting.

## Flow

1. Branch from an up-to-date `main`.
2. Make the change, with a test when behavior changes. If the generated PL/SQL changes on purpose, regenerate
   `src/test/resources/golden/` (see README) and explain the diff in the PR.
3. Open a pull request to `main`. Do not push to `main` directly.

## Commits

Short, imperative messages in the form `<gitmoji> <type>(<scope>): <message>`, for example `✨ feat(parser): support xs:any` or `🐛 fix(writer): end scripts with a slash`. The full table of gitmojis and types is in [AGENTS.md](AGENTS.md). Dependabot uses `⬆️`.

## Dependencies

- Exact versions only, in `pom.xml` properties: no ranges, `LATEST`, `RELEASE` or SNAPSHOT. The enforcer fails the build otherwise.
- Do not commit jars or other binaries.
- GitHub Actions stay pinned by SHA.
- Never commit secrets or credentials.

## Security

Report vulnerabilities privately as described in [SECURITY.md](./SECURITY.md), not in public issues.

## Fuzzing

The `Fuzz` workflow (weekly, or run it by hand) damages the example WSDLs at random, 1500 times each, with a new seed every run, and
fails if the generator crashes instead of refusing the WSDL with a message. A failure uploads the crashing WSDLs; to repeat a run locally:
`./mvnw test -Dtest=MutationRobustnessTest -Dmutations=1500 -Dmutation.seed=<seed from the log>`.

## Releases (maintainers)

Update `CHANGELOG.md`, then push a tag such as `v1.0.0`. The `Release` workflow builds the jar, writes `SHA256SUMS`
and a CycloneDX SBOM, attests provenance, and opens a **draft** release; review and publish it by hand.
Verify a download with `gh attestation verify wsdl2plsql-<version>.jar --repo pcmnac/wsdl2plsql`.

How decisions are made: [GOVERNANCE.md](GOVERNANCE.md). What is planned: [ROADMAP.md](ROADMAP.md).
Everyone is expected to follow the [Code of Conduct](CODE_OF_CONDUCT.md).
