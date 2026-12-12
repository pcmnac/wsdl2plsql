---
description: "Decision: Maven wrapper, exact dependency versions and the enforcer rules."
---

# 0001. Maven wrapper, exact versions and the enforcer

- Status: Accepted
- Date: 2026-12-09

## Context

The project lived under `code/wsdl2plsql` on a side branch, targeted Java 1.6, committed third-party jars, pulled
dependencies from a dead plain-HTTP repository, and had an internal-IP `distributionManagement` block.

## Decision

- Move the Maven project to the repository root and add the Maven wrapper; the distribution and the wrapper jar are verified by SHA-256.
- Java 21 (`maven.compiler.release`), Maven >= 3.9.
- Every dependency and plugin has an exact version, held in `pom.xml` properties; JUnit comes through its BOM.
- `maven-enforcer-plugin` enforces the Maven and Java versions, `requirePluginVersions` (no latest, release or snapshot),
  `banDynamicVersions` and `dependencyConvergence`.
- Dependencies come from Maven Central; no binaries are committed. `slf4j-api` is aligned on 2.x because `soa-model-core` asks for 1.7.
- `project.build.outputTimestamp` is fixed for reproducible jars.
- Dependabot proposes Maven updates weekly with a 3-day cooldown (7 days for majors); minor and patch are grouped.

## Consequences

- Builds need only a JDK; the wrapper fetches Maven.
- A dependency bump that breaks convergence fails the build and needs an explicit decision. Example: `soa-model-core` 2.2.0 moved
  `QName` to `groovy.namespace.QName`, so imports were updated in the same change.
- Old jars remain in git history (history was not rewritten).
