---
description: "Decision: test the generator with golden files of the generated PL/SQL."
---

# 0002. Golden-file test of the whole generator

- Status: Accepted
- Date: 2026-12-09

## Context

The generator emits long PL/SQL text from a WSDL through many small classes. Unit tests on single writers do not show whether the
whole output changed, and the project had almost no tests.

## Decision

- `GeneratorGoldenTest` runs the same code path as the command line on `src/test/resources/sample-service.wsdl` and compares the three
  generated files (`PK_CALC_spc.sql`, `PK_CALC.sql`, `PK_CALC_test.sql`) with the files in `src/test/resources/golden`.
- A malformed WSDL must fail without writing code.
- Older tests were ported to JUnit 5 with AssertJ.
- When the output changes on purpose, regenerate the golden files with the documented command and review the diff.

## Consequences

- Any output change, including a dependency bump that alters generation, shows up as a test failure and a reviewable diff.
- The golden files cover only the one small sample WSDL; other inputs are not pinned by them.
