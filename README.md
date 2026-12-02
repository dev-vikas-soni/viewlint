# ViewLint

[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/io.github.dev-vikas-soni.viewlint)](https://plugins.gradle.org/plugin/io.github.dev-vikas-soni.viewlint)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)

**Static adaptive-UI risk analysis for Android XML layouts, Jetpack Compose source, and Android build variants.**

ViewLint is a Gradle plugin that identifies source-level patterns that can make interfaces less adaptable across phones, tablets, foldables, and resizable windows. It reports findings with source locations, evidence, confidence, and remediation guidance, and can enforce configurable quality gates in local builds and CI.

> ViewLint is static analysis. It does not launch an emulator, render screens, inspect runtime view hierarchies, or prove that an interface behaves correctly on every device.

## What it checks

| Area | Analysis |
|---|---|
| Android manifests | Orientation restrictions, aspect-ratio restrictions, and disabled resizability (FF001, FF002, FF011), evaluated with variant platform context where available |
| XML layouts | Fixed root dimensions, large fixed inner dimensions, missing qualified layout variants, and absolute positioning (FF003–FF006) |
| Jetpack Compose | Fixed dimensions, restrictive required-size modifiers, missing adaptive cues, and restrictive modifier combinations (FF007–FF010) |
| Semantic analysis | Independent XML/Compose parsers project source facts into an internal semantic UI model; Compose FF007 consumes semantic nodes |
| Android build context | Per-variant merged manifests, target/compile SDK metadata, build type, flavors, source-manifest provenance, and variant-scoped source discovery |
| CI and reporting | Console, JSON, HTML, SARIF 2.1.0, baselines, and quality gates, including isolated Android variant baselines and aggregate gate outcomes |

See the [rule catalog](docs/rules/README.md) for rule details and limitations.

## Requirements and compatibility

The plugin targets Java 17 bytecode. The checked-in TestKit suite explicitly verifies AGP 8.7.3 with Gradle 8.9 and AGP 8.13.2 with Gradle 8.13. CI runs the repository suite on JDK 17 and JDK 21. These tested points do not guarantee every Gradle/AGP/JDK/Kotlin Gradle Plugin combination. See [compatibility notes](docs/engineering/compatibility.md).

## Install

Kotlin DSL:

```kotlin
plugins {
    id("io.github.dev-vikas-soni.viewlint") version "1.1.1"
}
```

Groovy DSL:

```groovy
plugins {
    id 'io.github.dev-vikas-soni.viewlint' version '1.1.1'
}
```

The snippet uses the documented 1.1.1 release coordinate. Main may contain newer merged work not yet published under a new plugin version; check the [changelog](CHANGELOG.md) and [roadmap](ROADMAP.md) before assuming a release contains a main-branch capability.

## Run

```bash
./gradlew viewlint
```

The plugin also registers `viewlintReport`, `viewlintQualityGate`, and `viewlintBaseline`. On Android projects, public aggregate tasks schedule variant analyses. On non-Android Gradle projects, the project-level analysis path remains available. When `enabled` and `runOnCheck` are true, `viewlint` is wired into `check`.

Reports are written under `build/reports/viewlint/`; Android variant reports are isolated by variant name.

## Configure

```kotlin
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
```

For the full DSL, read the [configuration reference](docs/configuration.md).

## Reports, baselines, and quality gates

The HTML report is an offline interactive report. JSON is intended for downstream tooling. SARIF 2.1.0 can be uploaded to supported code-scanning services. The adaptive UI score is a static-analysis prioritization metric, not a runtime correctness or device-coverage score.

For gradual adoption, configure `failOn = "NEW"` and review the generated baseline. Android variants use separate baseline files derived from the configured path. Aggregate Android gate failures are reported after variant reports have been produced.

Read [reporting](docs/guides/reporting.md), [baselines](docs/guides/baseline.md), and [quality gates](docs/guides/quality-gates.md).

## Custom rules

ViewLint exposes a public SPI in `viewlint-api`. Providers are discovered with Java `ServiceLoader` from dependencies declared on `viewlintRules`. See the [custom rule guide](docs/custom-rules.md) and [sample provider](samples/custom-rules). Custom rule code executes inside the Gradle build process; only add dependencies from sources you trust.

## Architecture

- `:viewlint-api`: public rule and finding contracts.
- `:viewlint-core`: execution context, engine, baselines, scoring, quality gates, and report writers.
- `:viewlint-analyzer`: manifest, XML, and Compose source analyzers, semantic model, and built-in rules.
- `:viewlint-gradle-plugin`: Gradle extension, tasks, AGP variant integration, source discovery, platform metadata, and custom-rule classpath.

See [architecture](docs/architecture/README.md), [semantic UI model](docs/architecture/SEMANTIC_UI_MODEL.md), and [M3 variant context](docs/architecture/M3_VARIANT_CONTEXT.md).

## Scope and limitations

- Analysis is static and heuristic; it cannot establish actual rendering, text clipping, accessibility behavior, or runtime navigation outcomes.
- Kotlin analysis is source-based, not compiler-backed type resolution or full data-flow analysis.
- XML parsing does not reproduce all AAPT2/runtime resource-selection behavior.
- Android analysis is variant-scoped through AGP source providers and consumes each variant's merged manifest; it does not execute the app or inspect runtime views/resources.
- The semantic UI model is internal. Compose FF007 consumes semantic nodes; do not assume every built-in rule has migrated.
- A clean report means no configured rule matched the scanned inputs, not that the app is universally adaptive.

## Roadmap

See [ROADMAP.md](ROADMAP.md) for completed main-branch milestones, M4 scenario-planning scope, later runtime work, and the distinction between merged development and published releases. Scenario planning is next; emulator execution and screenshot verification are not available today.

## Contribute

Start with [CONTRIBUTING.md](CONTRIBUTING.md) and [contributor onboarding](docs/CONTRIBUTOR_ONBOARDING.md). Rule changes should include positive, negative, boundary, and adversarial fixtures and avoid production-wide accuracy claims based only on synthetic fixtures.

## License

Apache License 2.0. See [LICENSE](LICENSE).
