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
