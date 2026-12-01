# ViewLint

[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/io.github.dev-vikas-soni.viewlint)](https://plugins.gradle.org/plugin/io.github.dev-vikas-soni.viewlint)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)

**Static adaptive-UI risk analysis for Android XML layouts, Jetpack Compose source, and Android manifests.**

ViewLint is a Gradle plugin that scans Android project source files for patterns that can make interfaces less adaptable across phones, tablets, foldables, and resizable windows. It reports findings with source locations, evidence, confidence, and remediation guidance, and can enforce configurable quality gates in local builds and CI.

> ViewLint 1.1.1 performs static source analysis. It does not launch an emulator, render screens, inspect runtime view hierarchies, or prove that an interface behaves correctly on every device.

## What it checks

| Area | Analysis |
|---|---|
| Android manifest | Activity orientation restrictions, aspect-ratio restrictions, and disabled resizability (FF001, FF002, FF011) |
| XML layouts | Fixed root dimensions, large fixed inner dimensions, missing qualified layout variants, and absolute positioning (FF003–FF006) |
| Jetpack Compose | Fixed dimensions, restrictive required-size modifiers, missing adaptive cues, and restrictive modifier combinations (FF007–FF010) |
| Platform context | Uses target SDK, game category, and compatibility opt-out metadata to interpret large-screen behavior where available |
| CI and reporting | Console, JSON, HTML, SARIF 2.1.0, baselines, and quality gates |

See the [rule catalog](docs/rules/README.md) for rule details and limitations.

## Requirements and compatibility

ViewLint is published as a Gradle plugin and is built with Kotlin/JVM targeting Java 17 bytecode. The repository contains Gradle TestKit coverage for plugin application, Android-like projects, Java-only projects, multi-module fixtures, custom rules, and configuration-cache reuse.

Do not interpret a broad version range as a guarantee for every combination of Gradle, AGP, JDK, and Kotlin Gradle Plugin. See the [compatibility notes](docs/engineering/compatibility.md) for the versions explicitly verified by the project. ViewLint does not require the consumer to apply the Kotlin plugin.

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

## Run

```bash
./gradlew viewlint
```

The plugin also registers `viewlintReport`, `viewlintQualityGate`, and `viewlintBaseline`. When `enabled` and `runOnCheck` are true, the `viewlint` task is wired into the project's `check` task.

By default, reports are written to `build/reports/viewlint/`:

- `viewlint-report.html`
- `viewlint-report.json`
- `viewlint-report.sarif`

The console report is printed during task execution.

## Configure

The extension uses ordinary Gradle properties (not `Property<T>` setters) for its top-level options:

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

For the full DSL, quality-gate settings, source inclusion, and baseline behavior, read the [configuration reference](docs/configuration.md).

## Reports and quality gates

The HTML report is an offline interactive report. JSON is intended for downstream tooling. SARIF 2.1.0 can be uploaded to supported code-scanning services. The adaptive UI score is a static-analysis prioritization metric; it is not a runtime correctness or device-coverage score.

For gradual adoption, configure a baseline and use `failOn = "NEW"`. Read [reporting](docs/guides/reporting.md), [baselines](docs/guides/baseline.md), and [quality gates](docs/guides/quality-gates.md).

## Custom rules

ViewLint exposes a public SPI in the `viewlint-api` module. Custom rule providers are discovered with Java `ServiceLoader` from dependencies declared on the `viewlintRules` configuration. See the [custom rule guide](docs/custom-rules.md) and the [sample provider](samples/custom-rules).

Only add custom rule dependencies from sources you trust: custom rule code executes inside the Gradle build process.

## Architecture

The repository is split into four production modules:

- `:viewlint-api`: public rule and finding contracts.
- `:viewlint-core`: execution context, engine, baselines, scoring, quality gates, and report writers.
- `:viewlint-analyzer`: manifest, XML, and Compose source analyzers and built-in rules.
- `:viewlint-gradle-plugin`: Gradle extension, tasks, source discovery, platform metadata adapter, and custom-rule classpath.

See [architecture](docs/architecture/README.md).

## Scope and limitations

- Analysis is static and heuristic. It cannot establish actual rendered layout, text clipping, accessibility behavior, or runtime navigation outcomes.
- Kotlin analysis is source-text based; it is not compiler-backed type resolution or full data-flow analysis.
- Manifest scanning operates on source manifests before AGP manifest merging. It may not see declarations introduced only by dependencies or variant-specific merge results.
- XML analysis scans source layout resource directories. It does not execute Android's resource selection algorithm or render the chosen layout.
- The task scans the project directory; it is not a per-variant runtime validation pipeline.
- A clean report means no configured rule matched the scanned sources, not that the app is universally adaptive.

## Roadmap

ViewLint is evolving from static adaptive-UI risk analysis toward opt-in Android UI compatibility verification. See the [product roadmap](ROADMAP.md) for shipped capabilities, planned milestones, and the target architecture. Runtime emulator execution and screenshot verification are not available in 1.1.1.

## Contribute

Start with [CONTRIBUTING.md](CONTRIBUTING.md) and [contributor onboarding](docs/CONTRIBUTOR_ONBOARDING.md). Every rule change should include positive, negative, and boundary fixtures and should avoid claims of production-wide accuracy based only on a synthetic corpus.

## License

Apache License 2.0. See [LICENSE](LICENSE).
