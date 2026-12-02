# ViewLint User Manual

**A practical guide to finding and reducing Android adaptive-UI risks**

This manual is written for Android developers using Kotlin DSL or Groovy DSL. It starts with a first successful analysis, then explains how to interpret findings, adopt ViewLint safely in an existing app, configure CI, and use the optional runtime workflow available in the repository's main branch.

> **Version boundary:** The examples in the static-analysis chapters describe the published 1.1.1 plugin behavior unless stated otherwise. The runtime, visual-evidence, and CI-runtime chapters describe capabilities merged to the repository's main branch. They must not be assumed to exist in a published plugin artifact until a release containing them is published. The planned 2.0.0 release must be validated and published before its coordinates are advertised as available.

## 1. What ViewLint does

Android apps run on more than one screen shape and size. A layout that looks correct on a standard phone can become difficult to use on a tablet, foldable, split-screen window, desktop-sized window, or landscape display. Large font settings can expose another set of layout problems.

ViewLint is a Gradle plugin that scans Android project source for patterns associated with those risks. It currently analyzes:

- Android manifest declarations that restrict orientation, aspect ratio, or window resizability.
- XML layout source for fixed dimensions, missing adaptive alternatives, and absolute positioning.
- Jetpack Compose source for hardcoded dimensions and restrictive sizing/modifier patterns.

It produces findings with a rule ID, source location, explanation, evidence, confidence, severity/priority, and remediation guidance. It can write console, JSON, HTML, and SARIF reports. Baselines and quality gates help teams adopt it gradually.

### What ViewLint does not prove

A static finding is a signal to review code, not proof that a screen is broken. A clean report is not proof that the app works on every device. Static analysis cannot render your UI, inspect every runtime state, or establish accessibility correctness.

The optional runtime workflow is a separate, explicitly configured workflow. It runs selected scenarios using a local emulator and registered scenario drivers; it is not automatic app crawling or exhaustive device testing.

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

The following is the currently published coordinate documented by this repository:

```kotlin
plugins {
    id("io.github.dev-vikas-soni.viewlint") version "1.1.1"
}
```

### Groovy DSL — build.gradle

```groovy
plugins {
    id 'io.github.dev-vikas-soni.viewlint' version '1.1.1'
}
```

When 2.0.0 is actually published, replace the version with `2.0.0`. Do not copy a planned version into a production build before the Plugin Portal release is available.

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

To run the normal Gradle verification lifecycle:

```bash
./gradlew check
```

The `viewlint` task is wired into `check` by default when `runOnCheck` is enabled. If your project has multiple Android variants, ViewLint schedules variant-scoped analysis through the Android Gradle Plugin integration.

### Where are the reports?

By default, reports are written under:

```text
build/reports/viewlint/
```

Open `viewlint-report.html` in a browser for the interactive report. JSON and SARIF files are intended for automation and code-scanning integrations. Android variant reports are separated by variant.

If you do not see a report, first confirm that the Gradle task completed successfully and check the task output for the configured output directory.

## 5. Understand a finding

A finding represents a source pattern matched by a rule. Read the whole finding before changing code.

| Field | How to use it |
|---|---|
| Rule ID | Identifies the rule. Open the matching page in the [rule catalog](../rules/README.md). |
| File and line | Takes you to the source location that triggered the rule. |
| Message | Describes the pattern detected. |
| Evidence | Shows the source fact or context used by the analyzer. |
| Severity and priority | Help order review work; they are not a guarantee of user impact. |
| Confidence | Indicates how strongly the available source evidence supports the match. |
| Remediation | Suggests a direction for improvement. Adapt it to your design system and product requirements. |

### A sensible review process

1. Open the source file at the reported line.
2. Read the rule documentation and its limitations.
3. Check the surrounding layout, parent constraints, resource qualifiers, and design-system conventions.
4. Consider the affected window sizes, orientations, and font scales.
5. Make the smallest appropriate change.
6. Run ViewLint and your existing UI tests again.
7. Where possible, verify the screen on actual emulator/device configurations.

Do not silence a finding solely to make the report green. If the rule is wrong for your code, preserve a minimal reproduction and report it so the detection can be improved.

## 6. What the built-in rules cover

ViewLint 1.1.1 documents eleven built-in rules:

| Rule | Area | What it looks for |
|---|---|---|
| FF001 | Manifest | Activity orientation restrictions |
| FF002 | Manifest | Activity aspect-ratio restrictions |
| FF003 | XML | Fixed width on a root layout |
| FF004 | XML | Large fixed inner dimensions |
| FF005 | XML | Complex layouts without recognized adaptive variants |
| FF006 | XML | Absolute positioning patterns |
| FF007 | Compose | Hardcoded dimensions in composables |
| FF008 | Compose | Restrictive required-size modifiers |
| FF009 | Compose | Missing recognized adaptive layout handling |
| FF010 | Compose | Combinations of restrictive modifiers |
| FF011 | Manifest | Disabled activity/window resizability |

The exact conditions, severity, evidence, examples, and limitations are documented on each [rule page](../rules/README.md). Rules are heuristic source checks. In particular, the absence of a recognized adaptive cue is not proof that a screen is not adaptive; a custom design system may provide behavior that a source heuristic cannot infer.

## 7. Configure static analysis

The plugin provides a `viewlint` extension. A practical starting configuration is:

### Kotlin DSL

```kotlin
viewlint {
    enabled = true
    runOnCheck = true
    reportFormats = listOf("console", "json", "html", "sarif")
    outputDir = layout.buildDirectory.dir("reports/viewlint").get().asFile
    failOn = "NEVER"
}
```

### Groovy DSL

```groovy
viewlint {
    enabled = true
    runOnCheck = true
    reportFormats = ['console', 'json', 'html', 'sarif']
    outputDir = layout.buildDirectory.dir('reports/viewlint').get().asFile
    failOn = 'NEVER'
}
```

### Main options

| Option | Default | Meaning |
|---|---|---|
| `enabled` | `true` | Enables ViewLint static tasks. |
| `runOnCheck` | `true` | Connects the project-level ViewLint task to Gradle's `check` lifecycle. |
| `reportFormats` | console, json, html, sarif | Selects the report formats to generate. |
| `outputDir` | `build/reports/viewlint` | Where reports are written. |
| `failOn` | `NEVER` | Legacy severity/baseline gate: `NEVER`, `ERROR`, `WARNING`, or `NEW`. |
| `baselineFile` | unset | Optional baseline file used for regression comparison. |

### Control source-set inclusion

Kotlin source inclusion switches default to false:

```kotlin
viewlint {
    sourceSets {
        includeTests.set(false)
        includeAndroidTests.set(false)
        includeBenchmarks.set(false)
        includeSamples.set(false)
        includeDemos.set(false)
    }
}
```

These switches control Kotlin source discovery. Do not assume manifest and XML resource discovery has identical filtering semantics.

For every available property and nested extension, use the [configuration reference](../configuration.md).

## 8. Adopt ViewLint in an existing app with a baseline

Large existing apps may start with many findings. Fixing all of them in one change is rarely practical. A baseline lets your team record the current state and focus CI on new findings.

### Step 1: Configure a baseline

```kotlin
viewlint {
    baselineFile = file("config/viewlint-baseline.txt")
    failOn = "NEW"
}
```

### Step 2: Generate the initial baseline

Run:

```bash
./gradlew viewlint
```

If the configured baseline does not exist, ViewLint writes the current findings to it. Review the generated file and commit it to version control.

### Step 3: Keep the baseline stable

On later runs, ViewLint compares current findings with the saved signatures. New findings can be distinguished from unchanged and resolved findings. With `failOn = "NEW"`, new findings can fail the task when a baseline comparison is available.

Do not regenerate the baseline automatically on every CI run. Update it only after reviewing and accepting the relevant changes.

### Android variants

Android variants use isolated baseline paths derived from the configured base path. For example, if the configured path is `config/viewlint-baseline.txt`, variants `demoDebug` and `prodRelease` use:

- `config/viewlint-baseline-demoDebug.txt`
- `config/viewlint-baseline-prodRelease.txt`

One variant's baseline is not reused for another variant.

## 9. Configure quality gates

Quality gates help teams move from visibility to enforcement. Start with a report-only phase, then introduce limits once the team understands its existing findings.

### Severity-based gate

```kotlin
viewlint {
    failOn = "WARNING"
}
```

Supported values:

- `NEVER`: do not fail based on finding severity.
- `ERROR`: fail when an ERROR finding exists.
- `WARNING`: fail when a WARNING or ERROR finding exists.
- `NEW`: fail when new findings are detected relative to an existing baseline.

### Priority and score gate

```kotlin
viewlint {
    qualityGate {
        enabled.set(true)
        maxCriticalFindings.set(0)
        maxHighFindings.set(5)
        maxMediumFindings.set(Int.MAX_VALUE)
        maxLowFindings.set(Int.MAX_VALUE)
        minimumScore.set(80)
        failOnNewFindings.set(true)
        failOnSeverity.set("NEVER") // NEVER, ERROR, WARNING, HIGH
        rulePolicies.put("FF007", 10)
    }
}
```

This example is illustrative, not a recommended universal threshold. Tune limits after reviewing your report and baseline. The adaptive UI score is a static-analysis prioritization metric; it is not a runtime correctness, accessibility, or device-coverage score.

On Android projects, gates are evaluated per variant. Aggregate tasks collect the variant outcomes and report failures after the variant analyses have produced their reports.

## 10. Use reports in code review and security/code-scanning workflows

Choose formats based on the consumer:

- Console output is useful for local development and CI logs.
- HTML is useful for interactive human review.
- JSON is useful when another tool needs structured findings.
- SARIF 2.1.0 is useful for supported code-scanning platforms.

Example:

```kotlin
viewlint {
    reportFormats = listOf("console", "html", "json", "sarif")
}
```

Only configure a CI upload step for formats you actually generate. A missing SARIF file is not evidence that the analysis passed.

## 11. Add ViewLint to CI

Static analysis does not require an emulator. A simple GitHub Actions job can run it on pull requests:

```yaml
name: ViewLint
on:
  pull_request:
  push:
    branches: [ main ]

jobs:
  adaptive-ui-analysis:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'
      - name: Run ViewLint
        run: ./gradlew viewlint
      - name: Upload SARIF
        if: always()
        uses: github/codeql-action/upload-sarif@v3
        with:
          sarif_file: build/reports/viewlint/viewlint-report.sarif
```

Ensure SARIF is included in `reportFormats`. Configure `failOn` or the nested `qualityGate` only when you want findings to fail the job.

For a team adopting ViewLint for the first time, a practical rollout is:

1. Run without a failing gate and review the findings.
2. Create and commit a baseline.
3. Enable `NEW` to prevent regressions.
4. Fix high-impact findings over time.
5. Tighten priority and score thresholds as the codebase improves.

## 12. Optional runtime verification (repository main branch)

> **Release note:** This section describes main-branch implementation. It is not a claim that the published 1.1.1 artifact contains these features. Confirm that the 2.0.0 release includes and validates the runtime implementation before relying on these instructions in a published build.

Static analysis examines source. Runtime verification can execute a selected scenario against a local Android emulator and collect execution evidence. It requires more setup and is deliberately opt-in.

### Requirements

- A local Android emulator that is already booted and reachable through ADB.
- An APK and its application ID, unless the Android variant task resolves the APK from AGP.
- A scenario-plan JSON file produced by the ViewLint scenario planner.
- A developer-authored scenario driver registered through Java `ServiceLoader`.
- The Android SDK platform tools (`adb`) available to the environment.

Runtime tasks are not automatically attached to `check` or `assemble`.

### Runtime configuration

```kotlin
viewlintRuntimeConfig {
    apkFile.set(layout.projectDirectory.file("app/build/outputs/apk/debug/app-debug.apk"))
    applicationId.set("com.example.app")
    scenarioPlanFile.set(layout.projectDirectory.file("viewlint-selected-scenarios.json"))
    emulatorSerial.set("emulator-5554")

    runTimeoutMillis.set(300_000L)
    scenarioTimeoutMillis.set(60_000L)
    commandTimeoutMillis.set(60_000L)
    uninstallAfterRun.set(false)

    captureVisualEvidence.set(false)
    visualBaselineDirectory.set(layout.projectDirectory.dir("viewlint-visual-baselines"))
    visualDiffAllowedChangedPixelRatio.set(0.0)
    sourceAnchorsFile.set(layout.projectDirectory.file("viewlint-source-anchors.json"))
}
```

For an Android variant runtime task, `apkFile` can be omitted when the task resolves the APK from the selected variant. The example serial is illustrative; use the serial reported by `adb devices` on your machine.

Keep `uninstallAfterRun` false unless you explicitly want the app uninstalled after execution. Uninstall is not performed by default.

### Provide scenario drivers

Runtime execution consumes the selected scenarios from the planner output. It does not silently re-run scenario planning. Drivers are supplied through the `viewlintRuntimeDrivers` dependency configuration and discovered through Java `ServiceLoader`.

A planned scenario without a matching supported driver must not be treated as a passing execution. Implement drivers for the scenarios your app can meaningfully exercise and validate their behavior on your own emulator.

### Run runtime tasks

The main-branch task names are:

- `viewlintRuntime`: aggregate runtime entry point.
- `viewlintRuntimeDebug`: example variant-specific runtime task; replace `Debug` with your Android variant name.
- `viewlintVerify`: explicit combined static and runtime verification entry point.

Before running, confirm that the intended emulator is booted and that the configured APK, application ID, plan, and driver provider match the app under test.

## 13. Optional screenshot and hierarchy evidence (main branch)

When `captureVisualEvidence` is enabled, the runtime workflow can capture:

- A PNG screenshot for an executed scenario.
- A UIAutomator hierarchy XML dump.
- Screenshot digests and scenario/variant/device provenance.
- A deterministic comparison against configured PNG baselines.
- Optional correlation using explicitly supplied source anchors.

Important limitations:

- Screenshot capture is disabled by default.
- The comparator requires matching image dimensions; it does not resize or align screenshots.
- Pixel comparison is deterministic, not perceptual visual similarity.
- A missing baseline is reported as missing, not as a passing comparison.
- UIAutomator hierarchy is not a complete Compose semantics or accessibility tree.
- A screenshot does not prove interaction behavior, accessibility, or correctness across all device configurations.

The M6 implementation still requires developer-controlled emulator validation. Treat the resulting evidence as one input to review, alongside UI tests and manual/device verification.

## 14. Custom rules

Teams can extend ViewLint through the public rule API and Java `ServiceLoader`.

At a high level:

1. Add the ViewLint API dependency that matches the SPI version.
2. Implement `ViewlintRule`.
3. Implement a `ViewlintRuleProvider` that returns your rule.
4. Register the provider in `META-INF/services/com.viewlint.api.ViewlintRuleProvider`.
5. Add the rules artifact to the consumer's `viewlintRules` configuration.
6. Configure custom rule options or disable a rule through the `customRules` extension.

Read the complete [custom rules guide](../custom-rules.md) and use the repository's `samples/custom-rules` module as the executable example.

Custom rule artifacts execute inside the Gradle build process. Only use code and dependencies you trust.

## 15. Troubleshooting

### Gradle says the plugin cannot be found

- Confirm the plugin ID is exactly `io.github.dev-vikas-soni.viewlint`.
- Confirm `gradlePluginPortal()` is available in plugin management repositories.
- Check that the version you requested has actually been published.
- Check proxy, repository mirror, and network settings.

### The task runs but no findings appear

- Confirm the plugin is applied to the module containing the source.
- Confirm the expected source files are inside that module's source tree.
- Check source-set inclusion configuration.
- Confirm the relevant pattern is covered by a built-in rule.
- Review the rule page for known detection limits.

No findings means no configured rule matched the scanned inputs; it does not mean the app is universally adaptive.

### A finding looks incorrect

- Read the rule page and inspect its assumptions.
- Check parent constraints, resource qualifiers, platform context, and custom design-system behavior.
- Keep a small reproducible sample and report the rule ID, source snippet, expected behavior, and actual report.
- Do not infer a universal false-positive rate from one example.

### A baseline does not behave as expected

- Confirm the configured file path is the one used by the current project/variant.
- Commit the initial baseline so local and CI runs compare against the same file.
- For Android variants, check the variant-suffixed baseline path.
- Update baselines only after review.

### A quality gate fails

- Open the report for the failing module or variant.
- Check whether the failure came from severity, priority limits, score, per-rule policy, or newly introduced findings.
- Avoid relaxing the gate before understanding which policy failed.

### Runtime cannot find or use the emulator

- Run `adb devices` and confirm the configured serial is listed and in the `device` state.
- Confirm the emulator has finished booting.
- Confirm the SDK platform-tools directory is on PATH.
- Confirm the APK exists and the application ID is correct.
- Check the runtime task output for the failing ADB command and timeout.

### Runtime reports that a scenario has no driver

- Confirm the provider is included in `viewlintRuntimeDrivers`.
- Confirm the provider's ServiceLoader registration file exists and contains the correct fully qualified class name.
- Confirm the driver supports the selected scenario ID.
- Do not interpret an unexecuted scenario as a pass.

### Screenshot comparison reports a missing baseline or dimension mismatch

- Confirm screenshot capture is enabled and the configured baseline directory is correct.
- Create and review a baseline from a known-good app state.
- Ensure the baseline and captured screenshot have identical dimensions.
- Remember that the comparator does not resize, align, or perform perceptual matching.

## 16. Recommended adoption checklist

- [ ] Apply ViewLint to the intended Android module.
- [ ] Run `./gradlew viewlint` and inspect the HTML report.
- [ ] Read the rule pages for findings that affect important screens.
- [ ] Configure report formats and output location for your workflow.
- [ ] Generate and commit a reviewed baseline if the project has existing findings.
- [ ] Add ViewLint to pull-request CI.
- [ ] Start with a `NEW` gate before enforcing broader thresholds.
- [ ] Fix findings based on product impact and source evidence.
- [ ] Validate important screens on representative phones, tablets, foldables, orientations, and font scales.
- [ ] Treat runtime and screenshot evidence as separate, opt-in validation—not a replacement for UI tests or accessibility testing.

## 17. Further reading

- [Installation](installation.md)
- [Quickstart](quickstart.md)
- [Configuration reference](../configuration.md)
- [Built-in rule catalog](../rules/README.md)
- [Reports](../guides/reporting.md)
- [Baselines](../guides/baseline.md)
- [Quality gates](../guides/quality-gates.md)
- [CI integration](../guides/ci-integration.md)
- [Custom rules](../custom-rules.md)
- [Architecture and module map](../architecture/README.md)
- [Compatibility notes](../engineering/compatibility.md)
- [Roadmap and release boundaries](../../ROADMAP.md)
