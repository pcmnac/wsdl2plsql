# AGENTS.md

`wsdl2plsql`: a Java 21 command-line program that generates Oracle PL/SQL client code (package spec, body, test script) for a SOAP
service from its WSDL. Parsing uses `soa-model-core` (predic8), templating uses Mustache.

## Layout

- `src/main/java/br/gov/serpro/wsdl2pl/`: `wsdl2plsql.java` (CLI entry), `parser/`, `type/`, `emitter/`, `writer/`, `Context`, `util/`.
- `src/main/resources/util-functions.txt.mustache`: shared PL/SQL helper template.
- `src/test/`: JUnit 5 + AssertJ tests; `resources/sample-service.wsdl` and `resources/golden/` (expected generated output).
- `config/spotbugs-exclude.xml`: documented SpotBugs exclusions.
- `.mvn/wrapper/`: Maven wrapper (distribution and jar pinned by SHA-256).
- `.github/workflows/`: `ci.yml` (`./mvnw -B -ntp verify`, dependency review) and `codeql.yml`.
- `docs/adr/`: decision records.

## Commands

- `./mvnw -B -ntp verify`: enforcer, tests, fat jar, Spotless check, SpotBugs. This is what CI runs; run it before a PR.
- `./mvnw spotless:apply`: format sources with google-java-format.
- `java -jar target/wsdl2plsql.jar -n pk_calc -i src/test/resources/sample-service.wsdl -o out`: run the generator (`-h` for options).
- Always use `./mvnw`, not a system Maven.

## Conventions

- Every dependency and Maven plugin has an exact version, set in `pom.xml` properties. `maven-enforcer-plugin` bans dynamic versions,
  unpinned plugin versions and requires dependency convergence. Java release 21, Maven >= 3.9.
- Generator output is covered by a golden-file test (`GeneratorGoldenTest`). If output changes on purpose, regenerate the three
  files in `src/test/resources/golden` with the command above and review the diff.
- Dependabot commits use the `⬆️` prefix.
- Keep the legacy names (`wsdl2plsql` class, `br.gov.serpro` packages); SpotBugs exclusions say why.
- GitHub Actions are pinned by commit SHA with a `# vX.Y.Z` comment.

## Do not

- Do not use version ranges, `LATEST`, `RELEASE` or SNAPSHOT dependencies; do not loosen the enforcer rules.
- Do not commit jars or other binaries.
- Do not commit secrets or credentials; the generated PL/SQL must not embed any.
- Do not edit golden files by hand to make a test pass.
- Do not push to `main`; open a PR.
