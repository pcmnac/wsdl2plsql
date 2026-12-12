---
description: "Decision: Spotless formatting and SpotBugs analysis run in the verify phase."
---

# 0003. Spotless and SpotBugs in `verify`

- Status: Accepted
- Date: 2026-12-09

## Context

The legacy code had inconsistent formatting and no static analysis.

## Decision

- Spotless with google-java-format 2.0.0 and unused-import removal; `spotless:check` runs in the `verify` phase. The initial
  reformat was a single formatting-only commit.
- SpotBugs (effort Max, threshold Medium) runs in `verify` with `config/spotbugs-exclude.xml`.
- Real findings were fixed (namespace loop, unchecked `mkdirs`, `%n`).
- The exclude file lists, with comments, library-style noise (`EI_EXPOSE_REP*`, `CT_CONSTRUCTOR_THROW`), legacy names (the `wsdl2plsql`
  class, `type.Exception`), the catch-all at the CLI boundary, and a few legacy findings left untouched on purpose.

## Consequences

- `./mvnw verify` fails on unformatted code (use `./mvnw spotless:apply`) or on a new SpotBugs finding.
- Excluded legacy findings stay as known debt until someone changes that behavior.
