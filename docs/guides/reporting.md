# Reports

Run `./gradlew viewlint` to generate reports. The default output directory is `build/reports/viewlint`; change it with `viewlint.outputDir`.

## Available formats

- **Console**: findings with severity, rule ID, path, evidence, message, confidence, and remediation when the Problems API is disabled or unavailable; otherwise per-finding diagnostics are delegated to Gradle's Problems API to avoid duplicate output. The console still prints score, category scores, baseline comparison, module attribution, and quality-gate status.
- **HTML**: interactive, self-contained report intended for local review.
- **JSON**: structured report for custom automation.
- **SARIF 2.1.0**: interoperable static-analysis format for supported code-scanning systems.

Select formats with:

```kotlin
viewlint {
    reportFormats = listOf("console", "html", "json", "sarif")
}
```

A report contains static-analysis results only. It does not include screenshots, runtime device evidence, or measured UI test coverage.


## Schema compatibility

- JSON report schema: **1.3**. Suppression summary, suppressed findings, audit entries, and source coordinates are additive fields.
- Quality Gate Input schema: **1.1**. Readers continue to accept existing **1.0** artifacts; missing source-coordinate fields default safely.
- SARIF remains **2.1.0**.

## Actionable finding guidance (M9)

Each built-in finding is enriched with deterministic, rule-specific guidance in the HTML, console, JSON, and SARIF reports:

- **Root cause** explains the source pattern represented by the matched rule.
- **User impact** describes a plausible adaptive-UI consequence, not a claim that a device reproduced it.
- **Recommended action** gives a concrete direction while preserving the need for design and source review.
- **Verification steps** suggest configurations to exercise after a change.
- **Configurations to review** identify relevant window, posture, and font-scale dimensions.

The guidance catalog covers FF001–FF011. Unknown/custom rule IDs retain the rule provider's remediation and receive deliberately conservative fallback guidance; ViewLint does not invent a root cause or user impact for a rule it does not understand.

These recommendations are review aids, not automatic code fixes. Validate them against the actual component hierarchy, parent constraints, design system, and product requirements. A static finding disappearing is not runtime verification. Keep scenario execution, screenshot comparison, and accessibility assertions as distinct evidence.

JSON consumers receive the additional per-finding `insight` object. Console output prints the root cause, user impact, recommended action, and verification checklist. SARIF consumers receive the same structured guidance in result properties. Existing top-level finding fields remain unchanged so downstream integrations can continue reading the original contract.

## Source suppressions and audit

Suppressions are scoped to source declarations/elements and never erase the finding from the report.

### Kotlin

Use `@Suppress` for a declaration or `@file:Suppress` for the whole file:

```kotlin
// viewlint: reason="Legacy screen is being migrated" expires=2027-03-31
@Suppress("FF009")
@Composable
fun LegacyScreen() {
    // ...
}
```

```kotlin
// viewlint: reason="Generated compatibility wrapper" expires=2027-03-31
@file:Suppress("FF009")
```

The metadata comment immediately before the suppression carries a human-readable reason and an optional ISO date expiry (`YYYY-MM-DD`). A missing reason is still honored for compatibility, but is shown in the audit.

### XML layouts

Use Android lint's `tools:ignore` attribute on the element to suppress findings on that element and its descendants. Optional ViewLint metadata records the reason and expiry:

```xml
<LinearLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools"
    xmlns:viewlint="https://viewlint.dev/schema"
    tools:ignore="FF003,FF004"
    viewlint:reason="Legacy layout pending redesign"
    viewlint:expires="2027-03-31">

    <!-- Descendant findings for the listed rules inherit this suppression. -->
</LinearLayout>
```

### Suppression audit behavior

- Unknown rule IDs are reported and do not suppress findings.
- Expired or malformed expiry dates do not suppress findings.
- Missing reasons are reported; the suppression remains active so existing projects can migrate without suddenly failing.
- Suppressions that no longer match any finding are reported as stale.
- Suppressed findings are excluded from score and quality-gate evaluation but remain visible in the HTML/JSON reports and as accepted suppressions in SARIF.

### Gradle Problems API

On Gradle versions exposing the Problems reporter accessor (Gradle 8.11 and newer), ViewLint can publish source-linked structured diagnostics to Gradle and IDE tooling. Gradle 8.11–8.12 use the incubating `reporting(Action)` form; Gradle 8.13 and newer use the `ProblemId`-based `report(ProblemId, Action)` API. The adapter detects the available API at runtime; older supported Gradle versions retain console and SARIF reporting. Disable the integration with:

```kotlin
viewlint {
    problemsApiEnabled = false
}
```

Custom rules can attach a verified single-file text edit with `ViewlintFinding.withFix(ViewlintFix(...))`; SARIF emits it under `result.fixes`. Built-in rules do not fabricate edits where the exact replacement is not provably safe.

SARIF remains the portable CI/code-scanning contract. The repository CI uploads `build/reports/viewlint/viewlint-report.sarif` to GitHub Code Scanning for same-repository pull requests; other consumers can use the same file with their supported SARIF upload action.

