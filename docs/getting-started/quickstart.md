# Quickstart

## 1. Apply the plugin

```kotlin
plugins {
    id("io.github.dev-vikas-soni.viewlint") version "2.0.0"
}
```

## 2. Run the analysis

```bash
./gradlew viewlint
```

To run it through the normal verification lifecycle, keep `runOnCheck = true` (the default) and run:

```bash
./gradlew check
```

The `viewlint` lifecycle task runs analysis and then enforces the configured quality gate. Use `viewlintReport` when you want reports without gate enforcement, or `viewlintQualityGate` when you want an explicit gate step.

## 3. Open the report

The default output directory is `build/reports/viewlint/`. Open `viewlint-report.html` for the interactive report, or consume `viewlint-report.json` and `viewlint-report.sarif` in automation.

## 4. Understand a finding

A finding includes a rule ID, title, message, severity, confidence, priority, file path, evidence, remediation, and line number. Findings are static indications of potential adaptive-UI risk. Review the code and the rule's documented limitations before changing a layout.

## 5. Adopt incrementally

For an existing codebase, configure a baseline file and set `failOn = "NEW"`. Commit the generated baseline so subsequent runs can distinguish known findings from newly introduced ones.

Read the [configuration reference](../configuration.md) before enabling strict quality gates.
