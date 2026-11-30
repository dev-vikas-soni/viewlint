# Finding Model & Deterministic Sorting

## Data Model (`ViewlintFinding`)
- `ruleId`: String identifier (e.g., `FF007`)
- `title`: Short summary of the risk
- `message`: Detailed description and context
- `severity`: `INFO`, `WARNING`, `ERROR`
- `confidence`: `LOW`, `MEDIUM`, `HIGH`
- `file`: Relative or absolute path to the source file
- `evidence`: Exact code snippet or attribute value triggering the finding
- `remediation`: Guidance on resolving the finding

## Deterministic Sorting
Findings are sorted deterministically by rule ID, file path, line number, and evidence substring to ensure reproducible report generation and stable baseline signatures.
