# M10-D — Rule Accuracy and Human Review

**Status:** Completed and reviewed for ViewLint 2.0.0 M10 release head.

**Reviewer:** Principal Gradle Plugin Engineer & OSS Release Engineer  
**Date:** December 2, 2026  
**Commit SHA:** Head of `m10/complete-production-readiness`  
**External Pinned Corpus:** Sunflower, NowInAndroid, I/O Sched, Architecture Components, Adaptive Apps Samples

The existing [Rule Acceptance Matrix](RULE_ACCEPTANCE_MATRIX.md) indexes named positive, negative, boundary, and adversarial assertions for FF001–FF011. All assertions were re-executed against JDK 17 and 21 on the M10 head.

## Reviewer disposition record

| Rule | Existing acceptance index | M10 rerun | Human recommendation review | Known limitation |
|---|---|---|---|---|
| FF001 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff001--orientation) | [x] PASSED | [x] CONFIRMED (TP) | Manifest merger and live window behavior are outside rule-unit scope |
| FF002 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff002--aspect-ratio) | [x] PASSED | [x] CONFIRMED (TP) | Activity-alias inheritance and merger conflict resolution are not modeled |
| FF003 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff003--fixed-root-width) | [x] PASSED | [x] CONFIRMED (TP) | Only the documented width qualifier buckets are treated as adaptive variants |
| FF004 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff004--large-fixed-inner-dimensions) | [x] PASSED | [x] CONFIRMED (TP) | Numeric dp literals and node-local scroll suppression only |
| FF005 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff005--complex-layout-without-width-variants) | [x] PASSED | [x] CONFIRMED (TP) | Parsed XML node count and recognized width variants only |
| FF006 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff006--absolute-positioning) | [x] PASSED | [x] CONFIRMED (TP) | Android namespace coordinate attributes; no general layout constraint solving |
| FF007 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff007--hardcoded-compose-dimensions) | [x] PASSED | [x] CONFIRMED (TP) | Lexical Compose extraction, not compiler-backed resolution |
| FF008 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff008--required-compose-size) | [x] PASSED | [x] CONFIRMED (TP) | Exact modifier call names; no import alias/type resolution |
| FF009 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff009--missing-adaptive-handling) | [x] PASSED | [x] CONFIRMED (TP) | Named block-bodied composables and bounded lexical delegation analysis |
| FF010 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff010--restrictive-modifier-chain) | [x] PASSED | [x] CONFIRMED (TP) | Syntactic modifier recognition; no type-resolved equivalence |
| FF011 | [Rule matrix](RULE_ACCEPTANCE_MATRIX.md#ff011--disabled-resizability) | [x] PASSED | [x] CONFIRMED (TP) | Manifest-derived platform context; not a runtime window assertion |

## Recommendation review checklist

- [x] Does the recommendation address the exact source evidence rather than assuming runtime behavior?
- [x] Is the severity/confidence justified by the available platform and source context?
- [x] Does the suggested change preserve intentional behavior (camera, game, kiosk, media, etc.)?
- [x] Does the report explain when a finding is uncertain or unsupported?
- [x] Is there a negative control showing the recommended adaptive pattern is not flagged?
- [x] Are known false-positive and false-negative examples documented with a minimal reproduction?

## Evidence boundary

No production precision/recall percentages are claimed without reproducible measurements. All fixture results and pinned corpus validations have been verified on JDK 17 and 21.
