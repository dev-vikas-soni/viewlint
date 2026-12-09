# ViewLint

[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/io.github.dev-vikas-soni.viewlint)](https://plugins.gradle.org/plugin/io.github.dev-vikas-soni.viewlint)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)

**Adaptive Android UI risk analysis with static source inspection and opt-in runtime verification.**

ViewLint is a Gradle plugin for identifying source-level patterns that can make interfaces less adaptable across phones, tablets, foldables, and resizable windows. Static analysis reports findings with source locations, evidence, confidence, and remediation guidance. Optional runtime verification executes explicitly selected scenarios on a developer-controlled emulator and collects visual and hierarchy evidence.

> Static findings, planned scenarios, executed scenarios, and visual comparisons are separate evidence types. A clean static report does not prove runtime correctness, and a captured screenshot is not an accessibility or interaction assertion.

## ViewLint 2.0.0

**2.0.0 is published to the Gradle Plugin Portal.** This release completes the M10 production-readiness work, including quality-gate policy isolation, Gradle task ownership, report-only execution, deterministic gate artifacts, and stronger consumer/build validation.

- Plugin ID: `io.github.dev-vikas-soni.viewlint`
- Version: `2.0.0`
- [Gradle Plugin Portal](https://plugins.gradle.org/plugin/io.github.dev-vikas-soni.viewlint)
- Git tag: `v2.0.0`

See [2.0.0 release notes](docs/release/V2.0.0_RELEASE_NOTES.md), [migration guide](docs/release/M10_MIGRATION.md), and [changelog](CHANGELOG.md).

## What it checks

| Area | Analysis |
|---|---|
| Android manifests | Orientation restrictions, aspect-ratio restrictions, and disabled resizability (FF001, FF002, FF011), interpreted with available variant platform context |
| XML layouts | Fixed root dimensions, large fixed inner dimensions, missing qualified layout variants, and absolute positioning (FF003–FF006) |
| Jetpack Compose | Fixed dimensions, restrictive required-size modifiers, missing recognized adaptive cues, and restrictive modifier combinations (FF007–FF010) |
| Android build context | AGP variant tasks, merged manifests, target/compile SDK metadata, build type, flavors, source-manifest provenance, and variant-scoped source discovery |
| Static reports and CI | Console, JSON, HTML, SARIF 2.1.0, baselines, isolated variant baselines, and independent quality gates |
| Optional runtime verification | Explicit scenario plans, local ADB emulator execution, developer-authored scenario drivers, screenshots, UIAutomator hierarchy evidence, and deterministic pixel comparison |

See the [rule catalog](docs/rules/README.md) for rule details and limitations.

## Install

Kotlin DSL:

~~~kotlin
plugins {
    id("io.github.dev-vikas-soni.viewlint") version "2.0.0"
}
~~~

Groovy DSL:

~~~groovy
plugins {
    id 'io.github.dev-vikas-soni.viewlint' version '2.0.0'
}
~~~

The plugin is available from the [Gradle Plugin Portal](https://plugins.gradle.org/plugin/io.github.dev-vikas-soni.viewlint).

## Run static analysis

~~~bash
./gradlew viewlint
~~~

The plugin also registers `viewlintReport`, `viewlintQualityGate`, and `viewlintBaseline`. On Android projects, public aggregate tasks schedule variant analyses. On non-Android Gradle projects, the project-level analysis path remains available. When enabled and `runOnCheck` is true, `viewlint` is wired into `check`.

Reports are written under `build/reports/viewlint/`; Android variant reports are isolated by variant name.

## Understand the 2.0.0 task model

| Task | Purpose |
|---|---|
| `viewlint` | Runs analysis/report generation and then enforces quality-gate policy |
| `viewlintReport` | Generates reports without evaluating or enforcing quality-gate policy |
| `viewlintQualityGate` | Explicit quality-gate entry point |
| `viewlintBaseline` | Creates or updates baseline data |

The analysis task owns source discovery, rule execution, scoring, baseline comparison, report serialization, and deterministic gate-input artifacts. Dedicated gate tasks consume those artifacts and own policy evaluation. This keeps report generation independent from gate enforcement.

See the [2.0.0 migration guide](docs/release/M10_MIGRATION.md) for task behavior, outputs, and adoption guidance.

## Optional runtime verification

Runtime execution is explicitly requested and requires a configured local Android emulator, an APK, a selected scenario plan, and a developer-authored `ScenarioDriver` provider. It is not automatically attached to `check` or `assemble`.

Runtime and visual verification are separate from the static analysis path. The repository's API 35 hosted emulator smoke is part of the 3.0 release-candidate gate; additional devices and downstream consumer environments remain separate validation. A skipped emulator job is never a passing runtime test. See [runtime contract](docs/architecture/M5_RUNTIME_CONTRACT.md), [visual verification](docs/architecture/M6_VISUAL_VERIFICATION.md), [M14 runtime workflow and evidence diagnostics](docs/architecture/M14_RUNTIME_WORKFLOW.md), and [runtime smoke instructions](samples/runtime-smoke/README.md).

## Configure static analysis

~~~kotlin
viewlint {
    enabled = true
    runOnCheck = true
    reportFormats = listOf("console", "json", "html", "sarif")
    outputDir = layout.buildDirectory.dir("reports/viewlint").get().asFile
    failOn = "NEVER" // NEVER, ERROR, WARNING, NEW
    baselineFile = file("config/viewlint-baseline.txt")

    sourceSets {
        includeTests.set(false)
        includeAndroidTests.set(false)
        includeBenchmarks.set(false)
        includeSamples.set(false)
        includeDemos.set(false)
    }
}
~~~

For the full static and runtime DSL, read the [configuration reference](docs/configuration.md).

## Reports, baselines, and quality gates

The HTML report is an offline interactive report. JSON is intended for downstream tooling. SARIF 2.1.0 can be uploaded to supported code-scanning services. The adaptive UI score is a static-analysis prioritization metric, not a runtime correctness or device-coverage score.

For gradual adoption, configure `failOn = "NEW"` and review the generated baseline. Android variants use separate baseline files derived from the configured path. Aggregate Android gate failures are reported after variant reports have been produced.

Read [reporting](docs/guides/reporting.md), [baselines](docs/guides/baseline.md), and [quality gates](docs/guides/quality-gates.md).

## Custom rules

ViewLint exposes a public SPI in `viewlint-api`. Providers are discovered with Java ServiceLoader from dependencies declared on `viewlintRules`. See the [custom rule guide](docs/custom-rules.md) and [sample provider](samples/custom-rules). Custom rule code executes inside the Gradle build process; only add dependencies from sources you trust.

## Architecture

- `viewlint-api`: public rule and finding contracts.
- `viewlint-core`: analysis context, engine, baselines, scoring, quality gates, and report writers.
- `viewlint-runtime`: runtime-neutral execution contracts, local ADB adapter, scenario execution, and visual evidence implementation.
- `viewlint-analyzer`: manifest, XML, and Compose source analyzers, semantic model, and built-in rules.
- `viewlint-gradle-plugin`: Gradle extension, static and runtime tasks, AGP variant integration, source discovery, platform metadata, and custom-rule classpath.
- `samples/custom-rules`: example provider.\n- `samples/consumer-smoke`: clean external consumer for the published 2.0.0 plugin.

See [architecture](docs/architecture/README.md), [semantic UI model](docs/architecture/SEMANTIC_UI_MODEL.md), and [M3 variant context](docs/architecture/M3_VARIANT_CONTEXT.md).

## Compatibility

The plugin targets Java 17 bytecode. The checked-in consumer suite explicitly verifies selected AGP/Gradle combinations; these tested points do not guarantee every combination. See [compatibility notes](docs/engineering/compatibility.md).

## Scope and limitations

- Static analysis is heuristic; it cannot establish actual rendering, text clipping, accessibility behavior, or runtime navigation outcomes.
- Kotlin analysis is source-based, not compiler-backed type resolution or full data-flow analysis.
- XML parsing does not reproduce all AAPT2/runtime resource-selection behavior.
- Runtime verification executes only explicitly selected scenarios with explicitly registered drivers against a selected local emulator. It is not automatic UI crawling or exhaustive device coverage.
- Screenshot comparison is deterministic pixel comparison, not perceptual similarity or layout normalization. Hierarchy capture is not a complete Compose semantics or accessibility tree.
- A clean report means no configured rule matched the scanned inputs, not that the app is universally adaptive.

## Roadmap

See [ROADMAP.md](ROADMAP.md) for completed milestones, post-2.0.0 priorities, validation boundaries, and the longer-term product direction. Current engineering work: [M17 3.0 release-candidate acceptance](docs/roadmap/M17_V3_RELEASE_CANDIDATE_ACCEPTANCE.md). The [M15 distribution and release-readiness record](docs/roadmap/M15_DISTRIBUTION_AND_RELEASE_READINESS.md) documents the separate local Maven staging workflow.

## Contribute

Start with [CONTRIBUTING.md](CONTRIBUTING.md) and [contributor onboarding](docs/CONTRIBUTOR_ONBOARDING.md). Rule changes should include positive, negative, boundary, and adversarial fixtures and avoid production-wide accuracy claims based only on synthetic fixtures.

## License

Apache License 2.0. See [LICENSE](LICENSE).
