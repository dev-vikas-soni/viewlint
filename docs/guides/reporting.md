# Reports

Run `./gradlew viewlint` to generate reports. The default output directory is `build/reports/viewlint`; change it with `viewlint.outputDir`.

## Available formats

- **Console**: findings with severity, rule ID, path, evidence, message, confidence, and remediation; followed by score, category scores, baseline comparison, module attribution, and quality-gate status.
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
