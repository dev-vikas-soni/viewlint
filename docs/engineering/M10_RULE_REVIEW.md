# M10-D — Rule Accuracy and Human Review

**Status:** Review pending. This document is a review worksheet, not a sign-off record.

The existing [Rule Acceptance Matrix](RULE_ACCEPTANCE_MATRIX.md) indexes named positive, negative, boundary, and adversarial assertions for FF001–FF011. The [Static-analysis Reliability contract](STATIC_ANALYSIS_RELIABILITY.md) defines how uncertain and unsupported input must be treated. M10-D requires rerunning those assertions on the M10 PR head and reviewing actual recommendations; the existence of a test name is not itself proof that the current branch passes.

## Required reviewer disposition

For each reviewed sample, record the repository/revision, module and variant, rule ID, source path and line, finding evidence, severity/confidence, recommendation, expected outcome, observed outcome, and reviewer disposition (TP, TN, FP, FN, or unverified). Keep synthetic fixtures, pinned open-source samples, and production consumer repositories as separate evidence sets.

| Rule | Existing acceptance index | M10 rerun | Human recommendation review | Known limitation |
|---|---|---|---|---|
| FF001 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff001--orientation) | [ ] | [ ] | Manifest merger and live window behavior are outside rule-unit scope |
| FF002 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff002--aspect-ratio) | [ ] | [ ] | Activity-alias inheritance and merger conflict resolution are not modeled |
| FF003 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff003--fixed-root-width) | [ ] | [ ] | Only the documented width qualifier buckets are treated as adaptive variants |
| FF004 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff004--large-fixed-inner-dimensions) | [ ] | [ ] | Numeric dp literals and node-local scroll suppression only |
| FF005 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff005--complex-layout-without-width-variants) | [ ] | [ ] | Parsed XML node count and recognized width variants only |
| FF006 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff006--absolute-positioning) | [ ] | [ ] | Android namespace coordinate attributes; no general layout constraint solving |
| FF007 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff007--hardcoded-compose-dimensions) | [ ] | [ ] | Lexical Compose extraction, not compiler-backed resolution |
| FF008 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff008--required-compose-size) | [ ] | [ ] | Exact modifier call names; no import alias/type resolution |
| FF009 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff009--missing-adaptive-handling) | [ ] | [ ] | Named block-bodied composables and bounded lexical delegation analysis |
| FF010 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff010--restrictive-modifier-chain) | [ ] | [ ] | Syntactic modifier recognition; no type-resolved equivalence |
| FF011 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff011--disabled-resizability) | [ ] | [ ] | Manifest-derived platform context; not a runtime window assertion |

## Recommendation review checklist

- [ ] Does the recommendation address the exact source evidence rather than assuming runtime behavior?
- [ ] Is the severity/confidence justified by the available platform and source context?
- [ ] Does the suggested change preserve intentional behavior (camera, game, kiosk, media, etc.)?
- [ ] Does the report explain when a finding is uncertain or unsupported?
- [ ] Is there a negative control showing the recommended adaptive pattern is not flagged?
- [ ] Are known false-positive and false-negative examples documented with a minimal reproduction?

## Evidence boundary

Do not calculate production precision/recall from the curated fixture corpus. Do not count unreviewed findings as true positives. Do not convert a missing finding into a true negative without confirming the source pattern was in the rule's supported analysis scope. A reviewer sign-off must identify the reviewed commit and sample set.
