# Historical ViewLint 1.1.0 regression fixture matrix

> **Historical evidence only.** This matrix was written for the 1.1.0 Reddit-feedback regression work. It is not a current main-branch benchmark, production accuracy study, or release acceptance report. Do not quote its percentages as ViewLint's current precision or recall.

## Scope recorded by the original matrix

The original regression cases covered:
1. FF007 fixed dimensions on OTP input and small icon components.
2. FF007 fixed dimensions on a content container.
3. FF009 delegated adaptive handling and duplicate-finding behavior.
4. State-holder functions such as rememberNiaAppState.
5. Production/test/demo source separation.

The original table classified ten named scenarios (REDDIT-01 through REDDIT-10) as expected positives or negatives for that historical fixture set. Those labels describe expected outcomes for the fixtures, not independently adjudicated real-world Android applications.

## Important correction to the original summary

The previous version reported TP=15, TN=10, FP=0, FN=0 and 100% precision/recall. Those counts do not reconcile with the ten scenario rows shown in the same document, and the document does not provide a reproducible sample-level confusion-matrix dataset supporting those totals. The percentages are therefore withdrawn and must not be treated as a valid accuracy claim.

## How to use this document

- Treat the scenarios as historical regression intent only.
- Verify current rule behavior against the executable tests and current rule contract matrix.
- Add new positive, negative, boundary, and adversarial fixtures when behavior changes.
- If reporting precision/recall, publish the exact labelled corpus, sample counts, adjudication method, false-positive/false-negative examples, tool version, and reproducible evaluation command.
- Never extrapolate synthetic fixture performance to production accuracy.

Current references:
- [Rule contract matrix](RULE_CONTRACT_MATRIX.md)
- [Static-analysis reliability work](STATIC_ANALYSIS_RELIABILITY.md)
- [Benchmark methodology](benchmark-methodology.md)
- [Current rule catalog](../rules/README.md)
