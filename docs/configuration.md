# Configuration reference

This page documents the repository's main-branch configuration. The published 2.0.0 artifact is the supported plugin coordinate documented here. Features in the 3.0 engineering programme are not part of 2.0.0 unless explicitly released; see the [roadmap](../ROADMAP.md).

## Static analysis extension

Apply the plugin before configuring its viewlint extension. Top-level values are mutable properties; nested sourceSets, qualityGate, and customRules values use Gradle provider-backed properties.

| Option | Type | Default | Meaning |
|---|---|---:|---|
| enabled | Boolean | true | Enables the ViewLint static tasks. |
| runOnCheck | Boolean | true | Wires the project-level viewlint task into check. |
| reportFormats | List<String> | console, json, html, sarif | Selects report writers. |
| outputDir | Any/File-like | build/reports/viewlint | Report output directory. |
| failOn | String | NEVER | Legacy severity gate: NEVER, ERROR, WARNING, or NEW. |
| baselineFile | File-like or null | null | Optional baseline path. |

## Basic static example

~~~kotlin
plugins {
    id("io.github.dev-vikas-soni.viewlint") version "2.0.0"
}

viewlint {
    enabled = true
    runOnCheck = true
    reportFormats = listOf("console", "json", "html", "sarif")
    outputDir = layout.buildDirectory.dir("reports/viewlint").get().asFile
    failOn = "NEVER"
    baselineFile = file("config/viewlint-baseline.txt")
}
~~~

The example uses the published 2.0.0 release coordinate. Unreleased engineering-programme work is validated separately and must not be assumed to exist in the published artifact.

## Source-set inclusion

The Kotlin source-set switches default to false:

~~~kotlin
viewlint {
    sourceSets {
        includeTests.set(false)
        includeAndroidTests.set(false)
        includeBenchmarks.set(false)
        includeSamples.set(false)
        includeDemos.set(false)
    }
}
~~~

These switches control Kotlin source discovery. Do not assume manifest and XML layout discovery has identical source-set filtering semantics.

## Quality gate

The nested qualityGate extension is disabled by default. It supports limits by priority, a minimum score, a new-finding policy, a severity threshold, and per-rule limits:

~~~kotlin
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
~~~

The legacy failOn setting also enables the quality gate when it is not NEVER. If the nested quality gate is enabled, its failOnSeverity value takes precedence over the legacy threshold. Priority caps and minimum score are evaluated against static findings in the report.

## Baselines

~~~kotlin
viewlint {
    baselineFile = file("config/viewlint-baseline.txt")
    failOn = "NEW"
}
~~~

If the configured baseline path does not exist, ViewLint writes the current findings to it. On later runs, it compares current findings with stored signatures. Keep the baseline under version control if the team wants consistent CI behavior. Android variants use isolated baseline paths derived from the configured baseline.

## Custom rules

Custom rules are configured through the customRules nested extension and the viewlintRules dependency configuration. See [Custom rules](custom-rules.md) for provider registration, rule disabling, and per-rule options.

## Static tasks

| Task | Purpose |
|---|---|
| viewlint | Runs the authoritative analysis and enforces the configured quality gate. |
| viewlintReport | Generates reports without failing the build for a quality-gate violation. |
| viewlintQualityGate | Enforces the gate outcome produced by analysis. |
| viewlintBaseline | Depends on authoritative analysis and produces/updates baseline data. |

On Android projects, lifecycle tasks schedule one analysis task per variant; on non-Android projects, the internal `viewlintAnalyze` task is the single project-level report-output owner. The report task does not depend on gate enforcement, so a report can be generated for diagnosis even when the configured gate would fail. See the [M10 migration note](release/M10_MIGRATION.md).

## Runtime extension on main

Runtime tasks are opt-in and are not attached to check or assemble. A runtime execution requires a ready local emulator, a selected M4 scenario-plan JSON file, an APK, an application ID, and one or more developer-authored ScenarioDriver providers.

For a non-Android project-level APK, configure apkFile and applicationId. Android variant runtime tasks can resolve their APK from the AGP variant artifact directory. In both cases, configure the selected plan and emulator serial.

~~~kotlin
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
~~~

The APK path is optional when an Android variant task supplies the variant APK artifact. Do not set uninstallAfterRun unless removing the installed app after the run is intentional; uninstall is false by default and app data is not cleared implicitly.

Scenario drivers are provided through the viewlintRuntimeDrivers dependency configuration and discovered with Java ServiceLoader. A scenario plan is the M4 planner output containing its selected list; runtime consumes that list and does not re-run planning.

## Runtime tasks on main

| Task | Purpose |
|---|---|
| viewlintRuntime | Aggregate runtime entry point. |
| viewlintRuntime<Variant> | Executes runtime verification for an Android application variant. |
| viewlintVerify | Explicit combined static and runtime verification entry point. |

Runtime tasks require an explicit emulator serial. The task validates the target before installation. A selected scenario without a supported driver is not counted as passed. See [M5 runtime contract](architecture/M5_RUNTIME_CONTRACT.md), [M6 visual verification](architecture/M6_VISUAL_VERIFICATION.md), and [M7 CI integration](architecture/M7_CI_ECOSYSTEM_INTEGRATION.md).

## Important boundaries

- Static analysis is not runtime validation.
- Runtime execution is not automatic UI crawling; it uses registered scenario drivers.
- Screenshot capture is disabled by default.
- Screenshot comparison requires matching image dimensions and does not resize or align images.
- UIAutomator hierarchy is not a complete Compose semantics/accessibility tree.
- Emulator-backed acceptance is still required independently of merged implementation.
- The published 1.1.1 artifact should not be assumed to contain main-branch runtime capabilities.
