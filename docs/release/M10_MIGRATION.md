# ViewLint 2.0.0 migration guide

**Release:** 2.0.0  
**Milestone:** M10 — Gradle production readiness  
**Plugin ID:** `io.github.dev-vikas-soni.viewlint`

ViewLint 2.0.0 separates analysis/report generation from quality-gate policy evaluation. Most consumers can upgrade the plugin version without changing their configuration. Teams that invoke individual tasks in CI should review the task behavior below.

## Upgrade

Kotlin DSL:

```kotlin
plugins {
    id("io.github.dev-vikas-soni.viewlint") version "2.0.0"
}
```

Groovy DSL:

```groovy
plugins {
    id 'io.github.dev-vikas-soni.viewlint' version '2.0.0'
}
```

## Task behavior

| Task | Behavior |
|---|---|
| `viewlint` | Top-level lifecycle entry point. Runs analysis/report generation and then enforces quality-gate policy through dedicated gate tasks. |
| `viewlintReport` | Runs analysis and generates configured reports without evaluating or enforcing quality-gate policy. It is suitable for report collection and triage. |
| `viewlintQualityGate` | Explicit project-level aggregate gate entry point. Triggers project/variant gate evaluation and aggregate enforcement. |
| `viewlintBaseline` | Runs the authoritative analysis path used to create or update baseline data. |
| `viewlintAnalyze` | Internal non-Android project analysis task. Produces gate input and reports. |
| `viewlint<Variant>` | Internal Android variant analysis task. Produces variant-isolated reports and gate input. |

Use `viewlint` when CI should analyze and fail on configured policy violations. Use `viewlintReport` when the invocation should collect reports without gate enforcement. Use `viewlintQualityGate` when a pipeline wants a separate, explicit gate step.

Do not depend directly on internal task names such as `viewlintAnalyze` or variant task names. Prefer the public lifecycle entry points.

## Quality-gate ownership

Analysis tasks own source discovery, rule execution, score calculation, baseline comparison, report serialization, and deterministic `QualityGateInput` artifacts. Dedicated project/variant gate tasks consume those artifacts, evaluate policy, and write gate-result artifacts. The aggregate Android gate consumes variant results and reports variant-qualified failures.

This means:

- Report generation is independent of gate policy.
- A report-only invocation can complete even when configured thresholds would fail.
- Gate enforcement is performed by dedicated gate tasks rather than duplicated in analysis tasks.
- Android variants have isolated report and gate-result outputs.

## Output ownership

Android variants write reports under:

```text
build/reports/viewlint/<variant>/
```

Gate inputs and results are written under:

```text
build/intermediates/viewlint/gate-input/<variant>.json
build/intermediates/viewlint/quality-gate/<variant>.txt
```

The non-Android project analysis path owns the project-level report directory and project gate artifacts. Lifecycle tasks do not own overlapping report outputs.

## Compatibility and runtime notes

ViewLint targets Java 17 bytecode. Consult [compatibility notes](../engineering/compatibility.md) for exact tested Gradle/AGP combinations. Do not infer support for untested combinations.

Runtime verification remains opt-in. It requires a selected local emulator, APK, scenario plan, and registered scenario driver. It is not wired into `check` or `assemble`. See the [runtime smoke procedure](../../samples/runtime-smoke/README.md).

## Suggested upgrade validation

1. Update the plugin version to 2.0.0.
2. Run `./gradlew viewlintReport` and inspect generated reports.
3. Run `./gradlew viewlintQualityGate` and confirm the expected policy behavior.
4. Run `./gradlew check` to validate normal lifecycle integration.
5. In multi-variant projects, inspect variant-specific reports and gate results.
6. Confirm your CI uses public lifecycle tasks rather than depending on internal task names.
