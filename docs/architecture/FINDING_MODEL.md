# Finding model

Built-in and custom rules return `ViewlintFinding` records through the public API.

| Field | Meaning |
|---|---|
| `ruleId` | Stable rule identifier, such as `FF007`. |
| `title` | Short finding title. |
| `message` | Explanation of the matched condition. |
| `severity` | `INFO`, `WARNING`, or `ERROR`. |
| `confidence` | `LOW`, `MEDIUM`, or `HIGH`. |
| `priority` | Derived prioritization category. |
| `file` | Source file path. |
| `evidence` | Matched source or attribute evidence. |
| `remediation` | Suggested next step. |
| `line` | 1-based source line. |

Priority is derived from severity and confidence. In the current API, high-confidence errors are `CRITICAL`; other errors are `HIGH`; high-confidence warnings are `HIGH`; medium-confidence warnings are `MEDIUM`; remaining warnings and informational findings are `LOW`.

The Gradle task normalizes paths relative to the audited project where possible. A finding is a rule match, not a runtime reproduction.
