# ViewLint

[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/io.github.dev-vikas-soni.viewlint)](https://plugins.gradle.org/plugin/io.github.dev-vikas-soni.viewlint)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)

**Adaptive Android UI risk analysis with static source inspection and opt-in runtime verification.**

ViewLint is a Gradle plugin for identifying source-level patterns that can make interfaces less adaptable across phones, tablets, foldables, and resizable windows. Static analysis reports findings with source locations, evidence, confidence, and remediation guidance. The repository's main branch also contains an optional local-emulator workflow for executing explicitly selected scenarios and collecting screenshot and hierarchy evidence.

> Static findings, planned scenarios, executed scenarios, and visual comparisons are separate evidence types. A clean static report does not prove runtime correctness, and a captured screenshot is not an accessibility or interaction assertion.

## What it checks

| Area | Analysis |
|---|---|
| Android manifests | Orientation restrictions, aspect-ratio restrictions, and disabled resizability (FF001, FF002, FF011), interpreted with available variant platform context |
| XML layouts | Fixed root dimensions, large fixed inner dimensions, missing qualified layout variants, and absolute positioning (FF003–FF006) |
| Jetpack Compose | Fixed dimensions, restrictive required-size modifiers, missing recognized adaptive cues, and restrictive modifier combinations (FF007–FF010) |
| Semantic analysis | Independent XML/Compose parsers project source facts into an internal semantic UI model; Compose FF007 consumes semantic nodes |
| Android build context | AGP variant tasks, merged manifests, target/compile SDK metadata, build type, flavors, source-manifest provenance, and variant-scoped source discovery |
| Static reports and CI | Console, JSON, HTML, SARIF 2.1.0, baselines, isolated variant baselines, and quality gates |
| Optional runtime verification (main branch) | Explicit M4 scenario plans, local ADB emulator execution, developer-authored scenario drivers, install/launch/cleanup, screenshot and UIAutomator hierarchy evidence, pixel comparison, and optional source/runtime correlation |

See the [rule catalog](docs/rules/README.md) for rule details and limitations.

## Release and branch boundaries

The documented published plugin version is **1.1.1**. The 1.1.1 release coordinate below provides the static-analysis capability shipped in that release. The repository's main branch has additional merged work for variant-aware analysis, scenario planning, and opt-in runtime/visual verification. Do not assume main-branch features are available from the published 1.1.1 artifact.

M5, M6, and M7 implementation work is merged to main. Developer-controlled emulator acceptance for runtime execution and visual evidence, and execution of the reusable runtime action on a configured self-hosted emulator runner, remain separate validation gates. The M8 Paparazzi/Roborazzi import proposal was closed without merging and is not a main-branch capability. See [ROADMAP.md](ROADMAP.md).

## Requirements and compatibility

The plugin targets Java 17 bytecode. The checked-in TestKit suite explicitly verifies AGP 8.7.3 with Gradle 8.9 and AGP 8.13.2 with Gradle 8.13. CI runs the repository suite on JDK 17 and JDK 21. These tested points do not guarantee every Gradle/AGP/JDK/Kotlin Gradle Plugin combination. See [compatibility notes](docs/engineering/compatibility.md).

## User manual

New to ViewLint? Start with the [complete user manual](docs/getting-started/USER_MANUAL.md), which walks through installation, first analysis, findings, configuration, baselines, quality gates, CI, runtime verification boundaries, and troubleshooting.

## Install

Kotlin DSL:

~~~kotlin
plugins {
    id("io.github.dev-vikas-soni.viewlint") version "1.1.1"
}
~~~

Groovy DSL:

~~~groovy
plugins {
    id 'io.github.dev-vikas-soni.viewlint' version '1.1.1'
}
~~~

This is the published release coordinate. Check the [changelog](CHANGELOG.md) and [roadmap](ROADMAP.md) before assuming a capability merged to main is included in that release.

## Run static analysis

~~~bash
./gradlew viewlint
~~~

The plugin also registers viewlintReport, viewlintQualityGate, and viewlintBaseline. On Android projects, public aggregate tasks schedule variant analyses. On non-Android Gradle projects, the project-level analysis path remains available. When enabled and runOnCheck are true, viewlint is wired into check.

Reports are written under build/reports/viewlint/; Android variant reports are isolated by variant name.

## Optional runtime verification on main

Runtime execution is explicitly requested and requires a configured local Android emulator, an APK, a selected M4 scenario plan, and a developer-authored ScenarioDriver provider. It is not automatically attached to check or assemble.

The main-branch tasks are:
- viewlintRuntime: aggregate runtime task.
- viewlintRuntime followed by the Android variant name (for example, viewlintRuntimeDebug): runtime task associated with an Android application variant.
- viewlintVerify: explicitly combines static analysis and runtime verification.

Runtime configuration is exposed through viewlintRuntimeConfig; drivers are supplied through viewlintRuntimeDrivers using Java ServiceLoader. See [M5 runtime contract](docs/architecture/M5_RUNTIME_CONTRACT.md), [M6 visual verification](docs/architecture/M6_VISUAL_VERIFICATION.md), and [M7 CI integration](docs/architecture/M7_CI_ECOSYSTEM_INTEGRATION.md). Emulator execution must be validated on a developer-controlled device; hosted CI does not imply an emulator is available.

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

For gradual adoption, configure failOn = "NEW" and review the generated baseline. Android variants use separate baseline files derived from the configured path. Aggregate Android gate failures are reported after variant reports have been produced.

Read [reporting](docs/guides/reporting.md), [baselines](docs/guides/baseline.md), and [quality gates](docs/guides/quality-gates.md).

## Custom rules

ViewLint exposes a public SPI in viewlint-api. Providers are discovered with Java ServiceLoader from dependencies declared on viewlintRules. See the [custom rule guide](docs/custom-rules.md) and [sample provider](samples/custom-rules). Custom rule code executes inside the Gradle build process; only add dependencies from sources you trust.

## Architecture

- viewlint-api: public rule and finding contracts.
- viewlint-core: analysis context, engine, baselines, scoring, quality gates, and report writers.
- viewlint-runtime: runtime-neutral execution contracts, local ADB adapter, scenario execution, and visual evidence implementation.
- viewlint-analyzer: manifest, XML, and Compose source analyzers, semantic model, and built-in rules.
- viewlint-gradle-plugin: Gradle extension, static and runtime tasks, AGP variant integration, source discovery, platform metadata, and custom-rule classpath.
- samples:custom-rules: example provider.

See [architecture](docs/architecture/README.md), [semantic UI model](docs/architecture/SEMANTIC_UI_MODEL.md), and [M3 variant context](docs/architecture/M3_VARIANT_CONTEXT.md).

## Scope and limitations

- Static analysis is heuristic; it cannot establish actual rendering, text clipping, accessibility behavior, or runtime navigation outcomes.
- Kotlin analysis is source-based, not compiler-backed type resolution or full data-flow analysis.
- XML parsing does not reproduce all AAPT2/runtime resource-selection behavior.
- Android analysis uses AGP variant inputs and merged manifests where available; the project-level path remains available outside Android variants.
- The semantic UI model is internal. Compose FF007 consumes semantic nodes; do not assume every built-in rule has migrated.
- Runtime verification executes only explicitly selected scenarios with explicitly registered drivers against a selected local emulator. It is not automatic UI crawling or exhaustive device coverage.
- Screenshot comparison is deterministic pixel comparison, not perceptual similarity or layout normalization. Hierarchy capture is not a complete Compose semantics or accessibility tree.
- A clean report means no configured rule matched the scanned inputs, not that the app is universally adaptive.

## Roadmap

See [ROADMAP.md](ROADMAP.md) for merged milestones, outstanding emulator acceptance, the published-release boundary, and the status of the unmerged M8 proposal.

## Contribute

Start with [CONTRIBUTING.md](CONTRIBUTING.md) and [contributor onboarding](docs/CONTRIBUTOR_ONBOARDING.md). Rule changes should include positive, negative, boundary, and adversarial fixtures and avoid production-wide accuracy claims based only on synthetic fixtures.

## License

Apache License 2.0. See [LICENSE](LICENSE).
