# M10 migration note — Gradle task behavior

**Status:** Updated for ViewLint 2.0.0 M10 release head. Dedicated quality-gate policy evaluation is fully isolated behind gate tasks.

## Task behavior

| Task | Behavior |
|---|---|
| `viewlint` | Top-level lifecycle entry point. Runs analysis/report generation (`viewlintAnalyze` / `viewlint<Variant>`) and then enforces quality gate policy via `viewlintQualityGate`. |
| `viewlintReport` | Runs analysis and generates JSON, HTML, SARIF reports without evaluating or enforcing quality gate policy. Always succeeds regardless of policy thresholds. |
| `viewlintQualityGate` | Project-level aggregate gate entry point. Triggers variant/project gate evaluation tasks (`viewlintQualityGateProject` / `viewlintQualityGate<Variant>`) and `viewlintAggregateQualityGate`. |
| `viewlintAggregateQualityGate` | Internal aggregate gate task that consumes all variant gate result artifacts (`quality-gate/<variant>.txt`), verifies variant policy outcomes, and enforces build failure if any variant violated gate limits. |
| `viewlintBaseline` | Runs the authoritative analysis path used to create/update baseline data. |
| `viewlintAnalyze` | Internal non-Android project analysis task; produces `gate-input/project.json` and writes reports. |
| `viewlint<Variant>` | One Android analysis task per variant, producing variant-isolated reports and `gate-input/<variant>.json`. |

## Consumer guidance

- Keep `viewlint` in CI when the build should fail on policy violations.
- Use `viewlintReport` when collecting reports for review or triage without enforcing the gate in that invocation.
- Use `viewlintQualityGate` when a pipeline wants to make gate enforcement explicit as a separate Gradle step.
- Do not depend directly on the internal `viewlintAnalyze` task name.
- Android variants remain selected through AGP public variant/artifact APIs; consumers should invoke the project-level lifecycle tasks (`viewlint`, `viewlintReport`, `viewlintQualityGate`).

## Output ownership

Each Android variant writes to `build/reports/viewlint/<variant>/` and a variant-specific gate input (`build/intermediates/viewlint/gate-input/<variant>.json`) and quality-gate result file (`build/intermediates/viewlint/quality-gate/<variant>.txt`). The project-level non-Android analysis task owns `build/reports/viewlint/`. Lifecycle tasks do not declare overlapping report outputs.

## Gate result semantics

Analysis tasks (`viewlintAnalyze` / `viewlint<Variant>`) perform source discovery, rule execution, score calculation, baseline comparison, report serialization, and emit a deterministic `QualityGateInput` artifact. Dedicated gate tasks (`viewlintQualityGateProject` / `viewlintQualityGate<Variant>` and `viewlintAggregateQualityGate`) consume gate input artifacts, perform policy evaluation via `QualityGateEvaluator.evaluate`, and enforce build failures.

## Release and compatibility

This note describes the M10 implementation on branch `m10/complete-production-readiness`. No version bump, Plugin Portal publication, tag, or GitHub release is performed by this PR.
