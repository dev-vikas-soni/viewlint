# M10 migration note — Gradle task behavior

**Status:** Draft for the M10 development branch. This note describes the intended task behavior after M10-A; verify the final PR and published release before applying it to a consumer build.

## Task behavior

| Task | Behavior |
|---|---|
| `viewlint` | Runs analysis/report generation and then enforces the configured quality gate. |
| `viewlintReport` | Runs analysis/report generation without failing solely because the quality gate is not satisfied. |
| `viewlintQualityGate` | Consumes the analysis gate outcome and enforces it. |
| `viewlintBaseline` | Runs the authoritative analysis path used to create/update baseline data. |
| `viewlintAnalyze` | Internal non-Android project analysis task; not a consumer-facing compatibility contract. |
| `viewlint<Variant>` | One Android analysis task per variant, with variant-isolated report and gate-result outputs. |

## Consumer guidance

- Keep `viewlint` in CI when the build should fail on policy violations.
- Use `viewlintReport` when collecting reports for review or triage without enforcing the gate in that invocation.
- Use `viewlintQualityGate` when a pipeline wants to make gate enforcement explicit as a separate Gradle step.
- Do not depend directly on the internal `viewlintAnalyze` task name.
- Android variants remain selected through AGP public variant/artifact APIs; consumers should invoke the project-level lifecycle tasks rather than hard-code variant task names.

## Output ownership

Each Android variant writes to `build/reports/viewlint/<variant>/` and a variant-specific quality-gate result file. The project-level non-Android analysis task owns `build/reports/viewlint/`. Lifecycle tasks do not declare overlapping report outputs.

## Gate result semantics

The report includes a quality-gate status for diagnostics. The current M10-A implementation records that evaluated status during analysis and has a dedicated lifecycle task for enforcement. Moving all policy evaluation itself behind the gate task remains an explicit M10-A acceptance item; this draft must not be read as claiming that the computation has already been fully isolated.

## Release and compatibility

This note applies to the M10 development branch only. The published 1.1.1 artifact is unchanged. No version bump, Plugin Portal publication, tag, or GitHub release is performed by the M10 implementation PR.
