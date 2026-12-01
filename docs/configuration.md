# Configuration reference

Apply the plugin before configuring its `viewlint` extension. The examples below use Kotlin DSL; the top-level extension properties are ordinary mutable properties, while nested extension values use Gradle provider properties.

## Top-level options

| Option | Type | Default | Meaning |
|---|---|---:|---|
| `enabled` | Boolean | `true` | Enables the ViewLint tasks. |
| `runOnCheck` | Boolean | `true` | Adds the `viewlint` task as a dependency of `check`. |
| `reportFormats` | List<String> | `console, json, html, sarif` | Selects report writers. |
| `outputDir` | Any/File-like | `build/reports/viewlint` | Report output directory. |
| `failOn` | String | `NEVER` | Legacy severity gate: `NEVER`, `ERROR`, `WARNING`, or `NEW`. |
| `baselineFile` | File-like or null | `null` | Optional baseline path. |

## Basic example

```kotlin
plugins {
    id("io.github.dev-vikas-soni.viewlint") version "1.1.1"
}

viewlint {
    enabled = true
    runOnCheck = true
    reportFormats = listOf("console", "json", "html", "sarif")
    outputDir = layout.buildDirectory.dir("reports/viewlint").get().asFile
    failOn = "NEVER"
    baselineFile = file("config/viewlint-baseline.txt")
}
```

Valid report format names are `console`, `json`, `html`, and `sarif` (case-insensitive). The task writes the corresponding report files only for selected formats.

## Source-set inclusion

By default, Kotlin test, Android test, benchmark, sample, and demo sources are excluded from Kotlin source scanning. Enable them explicitly when they are part of the audit scope:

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

These switches affect Kotlin source discovery. Manifest and XML layout discovery follows the plugin's project-directory scanning rules and should not be assumed to have identical source-set filtering.

## Quality gate

The nested `qualityGate` extension is opt-in (default `enabled = false`). It supports limits by priority, a minimum score, a new-finding policy, a severity threshold, and per-rule limits:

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

The legacy `failOn` setting also enables the quality gate when it is not `NEVER`. If the nested quality gate is enabled, its `failOnSeverity` value takes precedence over the legacy threshold. Priority caps and minimum score are evaluated against the static findings in the report.

## Baselines

```kotlin
viewlint {
    baselineFile = file("config/viewlint-baseline.txt")
    failOn = "NEW"
}
```

If the configured baseline path does not exist, ViewLint writes the current findings to it. On later runs, it compares current findings with the stored signatures. Keep the baseline under version control if the team wants consistent CI behavior.

## Custom rules

Custom rules are configured through the `customRules` nested extension and the `viewlintRules` dependency configuration. See [Custom rules](custom-rules.md) for provider registration, rule disabling, and per-rule options.

## Tasks

| Task | Purpose |
|---|---|
| `viewlint` | Runs analysis and writes selected reports. |
| `viewlintReport` | Runs the same analysis/reporting task configuration. |
| `viewlintQualityGate` | Runs the same analysis and quality-gate evaluation. |
| `viewlintBaseline` | Depends on `viewlint`; it does not expose a separate baseline-only engine. |

## Important behavior

- The plugin currently uses `afterEvaluate` to resolve optional AGP metadata and wire `check`; it is not an AGP variant-per-task analyzer.
- The analysis task is marked not cacheable by design.
- The plugin scans project files; it does not consume merged manifest artifacts or execute an emulator.
