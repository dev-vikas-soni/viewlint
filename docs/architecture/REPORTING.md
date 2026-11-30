# Reporting & Baseline Subsystem

ViewLint supports multi-format report generation in `build/reports/viewlint/`:
- **Console Output**: Live CLI summary of findings.
- **JSON (`viewlint-report.json`)**: Structured summary and findings array for programmatic consumption.
- **HTML (`viewlint-report.html`)**: Interactive offline visual dashboard with search, filtering, severity/confidence badges, and Top Adaptive Risks ranking.
- **SARIF (`viewlint-report.sarif`)**: OASIS SARIF 2.1.0 format for native GitHub Code Scanning upload.
- **Baselines (`ViewlintBaseline`)**: Suppresses known technical debt by recording stable signatures (`ruleId:file:evidence`).
