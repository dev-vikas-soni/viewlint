# ViewLint User Manual

**A practical guide to finding and reducing Android adaptive-UI risks**

This manual is written for Android developers using Kotlin DSL or Groovy DSL. It starts with a first successful analysis, then explains how to interpret findings, adopt ViewLint safely in an existing app, configure CI, and use the optional runtime workflow.

> **Version:** These instructions target the published ViewLint 2.0.0 plugin. Runtime execution and visual-evidence workflows remain explicitly opt-in and require configured emulator infrastructure.

## 1. What ViewLint does

Android apps run on more than one screen shape and size. A layout that looks correct on a standard phone can become difficult to use on a tablet, foldable, split-screen window, desktop-sized window, or landscape display. Large font settings can expose another set of layout problems.

ViewLint is a Gradle plugin that scans Android project source for patterns associated with those risks. It currently analyzes:

- Android manifest declarations that restrict orientation, aspect ratio, or window resizability.
- XML layout source for fixed dimensions, missing adaptive alternatives, and absolute positioning.
- Jetpack Compose source for hardcoded dimensions and restrictive sizing/modifier patterns.

It produces findings with a rule ID, source location, explanation, evidence, confidence, severity/priority, and remediation guidance. It can write console, JSON, HTML, and SARIF reports. Baselines and quality gates help teams adopt it gradually.

### What ViewLint does not prove

A static finding is a signal to review code, not proof that a screen is broken. A clean report is not proof that the app works on every device. Static analysis cannot render your UI, inspect every runtime state, or establish accessibility correctness.

The optional runtime workflow is separate and explicitly configured. It runs selected scenarios using a local emulator and registered scenario drivers; it is not automatic app crawling or exhaustive device testing.

## 2. Before you start

You need:

- An Android project that uses Gradle.
- A supported Gradle/JDK/Android Gradle Plugin combination. Check the [compatibility notes](../engineering/compatibility.md); the repository's tested combinations are evidence, not a promise that every combination in a version range works.
- Network access to resolve the plugin from the Gradle Plugin Portal.
- Permission to edit the Gradle build file.

The plugin compiles to Java 17 bytecode. Use a JDK version supported by your Gradle version and Android Gradle Plugin.

## 3. Install the plugin

Apply ViewLint to the Android application or library module you want to analyze. Applying it to one module analyzes that module's project source; applying it to several modules creates separate module-scoped analyses.

### Kotlin DSL — build.gradle.kts

```kotlin
plugins {
    id("io.github.dev-vikas-soni.viewlint") version "2.0.0"
}
```

### Groovy DSL — build.gradle

```groovy
plugins {
    id 'io.github.dev-vikas-soni.viewlint' version '2.0.0'
}
```

If your organization uses plugin management in `settings.gradle.kts`, make sure the Gradle Plugin Portal is included in `pluginManagement.repositories`:

```kotlin
pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}
```

## 4. Run your first analysis

From the repository root, run:

```bash
./gradlew viewlint
```

On Windows, use `gradlew.bat viewlint`.

To run it through the normal verification lifecycle:

```bash
./gradlew check
```

The `viewlint` lifecycle task runs analysis and quality-gate enforcement when `runOnCheck` is enabled. For Android projects, ViewLint schedules variant-scoped analysis through the Android Gradle Plugin integration.

### Where are the reports?

By default, reports are written under:

```text
build/reports/viewlint/
```

Open `viewlint-report.html` in a browser for the interactive report. JSON and SARIF files are intended for automation and code-scanning integrations. Android variant reports are separated by variant.

## 5. Understand the 2.0.0 task model

| Task | Behavior |
|---|---|
| `viewlint` | Runs analysis/report generation, then enforces quality-gate policy |
| `viewlintReport` | Generates reports without evaluating or enforcing quality-gate policy |
| `viewlintQualityGate` | Explicit quality-gate entry point |
| `viewlintBaseline` | Creates or updates baseline data |

Analysis tasks emit deterministic gate-input artifacts. Dedicated project/variant gate tasks consume those artifacts and own policy evaluation. This separation means report-only generation can succeed even when configured gate thresholds would fail.

Read the [2.0.0 migration guide](../release/M10_MIGRATION.md) before changing existing CI task invocations.

## 6. Understand a finding

A finding represents a source pattern matched by a rule. Read the complete finding, evidence, confidence, and rule limitation before changing code. Treat it as a risk signal rather than proof of a runtime defect.

## 7. Reports, baselines, and quality gates

Use the HTML report for interactive review, JSON for automation, and SARIF for supported code-scanning integrations. For gradual adoption, configure a baseline and set `failOn = "NEW"` so existing findings do not block every build while newly introduced findings remain visible.

See [reporting](../guides/reporting.md), [baselines](../guides/baseline.md), and [quality gates](../guides/quality-gates.md).

## 8. Optional runtime verification

Runtime verification requires a configured local Android emulator, an APK, an explicitly selected scenario plan, and a registered `ScenarioDriver`. It is not automatically attached to `check` or `assemble`.

The workflow can collect runtime results, screenshots, and UIAutomator hierarchy XML. Screenshot comparison is deterministic pixel comparison; it is not perceptual matching or accessibility validation. CI execution requires a configured self-hosted runner labelled `android-emulator`. A skipped emulator job is not a passing runtime test.

See the [runtime contract](../architecture/M5_RUNTIME_CONTRACT.md), [visual verification guide](../architecture/M6_VISUAL_VERIFICATION.md), and [runtime smoke sample](../../samples/runtime-smoke/README.md).

## 9. Compatibility and troubleshooting

Compatibility depends on the Gradle, JDK, and Android Gradle Plugin combination. Use only the exact combinations listed in the [compatibility notes](../engineering/compatibility.md) as verified points. When reporting an issue, include the plugin version, Gradle wrapper, JDK, AGP, Kotlin Gradle Plugin, project type, and a reproducible error log.

## 10. Contribute

See [contributor onboarding](../CONTRIBUTOR_ONBOARDING.md), [development setup](../contributing/development-setup.md), and the [product roadmap](../../ROADMAP.md).
