# Reporting and baselines

The task writes selected report formats to the configured output directory (default `build/reports/viewlint`).

| Format | File | Purpose |
|---|---|---|
| Console | Terminal output | Human-readable findings, score, category scores, baseline summary, module attribution, and gate status. |
| JSON | `viewlint-report.json` | Structured report for automation. |
| HTML | `viewlint-report.html` | Self-contained interactive report with search/filter controls. |
| SARIF | `viewlint-report.sarif` | SARIF 2.1.0 output for supported code-scanning ingestion. |

## Score

The adaptive UI score is calculated from static findings and priority deductions. The report model explicitly states that it does not measure runtime adaptive UI correctness. Treat it as a prioritization signal, not a benchmark of app quality.

## Baselines

A baseline stores finding signatures. When a configured baseline file does not exist, ViewLint writes the current findings to it. When it exists, current findings are compared against the saved signatures and the report includes unchanged, new, and resolved counts.

Baselines are not a substitute for reviewing findings. Recreate or update them deliberately and commit them to version control when they are part of CI policy.
