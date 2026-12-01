# Historical Cross-Project Validation — Not Current M1 Evidence

This report preserves an earlier ViewLint v0.9.3 validation exercise. Its repository revisions, source scopes, analyzer behavior, and result table predate the 1.1.1 implementation and subsequent rule changes.

**Do not use the historical counts or classifications below as evidence of current ViewLint accuracy.** In particular, the old table's totals do not reconcile cleanly, and its referenced project revisions and execution artifacts have not been revalidated against the current branch.

## What remains useful

The historical exercise established a review vocabulary for classifying findings:

- **TP:** a reviewer confirmed the finding represents a real adaptive-UI risk.
- **FP:** a reviewer confirmed the finding is not a risk in its actual source context.
- **FN:** a known risk in the reviewed scope was not reported.
- **Unverified:** source inspection alone did not establish design intent or runtime impact.

## Requirements for a current cross-project corpus

A replacement M1 corpus must:

1. Pin immutable upstream commit SHAs and record exact modules and file scopes.
2. Record ViewLint commit SHA, plugin/analyzer version, Gradle/JDK/AGP context, and invocation configuration.
3. Preserve raw findings and source locations as artifacts.
4. Have independent human review for TP/FP/FN/Unverified classification.
5. Record excluded files and the reason for each exclusion.
6. Reconcile all totals mechanically; do not infer accuracy from unreviewed findings.
7. Include both XML Views and Compose, and avoid treating the ViewLint repository's own fixtures as an independent production sample.

Until that corpus is refreshed and reviewed, synthetic fixture results are regression evidence only—not production precision or recall.

See [benchmark methodology](benchmark-methodology.md) and [M1 closeout audit](M1_CLOSEOUT_AUDIT.md).