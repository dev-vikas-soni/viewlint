# Static-analysis reliability work (M1)

This document tracks the engineering standard for M1. It is deliberately separate from the historical
[v0.9 static-analysis audit](STATIC_ANALYSIS_AUDIT.md) and the historical
[cross-project validation report](CROSS_PROJECT_VALIDATION.md); neither historical report should be
read as a current production-accuracy claim.

## M1 principle

A finding is a source-backed risk signal, not proof of a runtime defect. A clean result means only that
the enabled rules did not match the analyzed inputs. When the analyzer cannot understand an input, that
uncertainty must not be silently interpreted as evidence that the UI is safe.

## Current parser boundary

The Compose frontend is a lightweight lexical/source-text analyzer, not a Kotlin compiler frontend,
PSI parser, or type-resolved semantic model. It supports block-bodied composables with default lambda
parameters and lexical call relationships across overloaded composables, but this is not semantic overload
resolution. Expression-bodied composables are not currently extracted.

The M1 lexical pre-pass masks line comments, nested block comments, regular string literals, raw
triple-quoted strings, and character literals while preserving source newlines and offsets. This
prevents declarations and modifier-like text inside those lexical regions from being mistaken for
executable composable source.

String-template interpolation is currently masked with its containing string. Calls or adaptive
logic that exist only inside `$...` / `${...}` interpolation are therefore not analyzed. Expression-bodied
composables are also skipped by the current extractor. These are known limitations, not positive safety
results. The non-FF `INPUT` diagnostic reports XML parse/security failures and tested source read/parse
errors, but does not yet identify every valid-but-unsupported Kotlin construct. Compiler-backed parsing
and broader unsupported-syntax diagnostics remain future work.

The XML layout frontend uses namespace-aware SAX traversal and maps elements back to their opening-tag
line, including multi-line start tags. Layout and manifest parsing now share one XML security utility
for both SAX and DOM: mandatory fail-closed protections disable DOCTYPE declarations, external
general/parameter entities, external DTD loading, XInclude, and external DTD/schema access. Required
features and properties are applied to both parser factories and the SAX reader itself. If the active
XML provider cannot apply a required setting, parser construction fails rather than silently weakening
protections.
Resource-reference resolution remains limited. FF003/FF005 currently use a narrow, explicit width-qualifier set (`w600dp`, `sw600dp`, `w720dp`, `sw720dp`) against default `layout/` resources; they do not implement the complete Android resource-selection algorithm.

## Regression corpus requirements

Each built-in rule must accumulate fixtures in these categories:

| Category | Expected result | Purpose |
|---|---|---|
| Positive risk | Finding with expected rule, evidence, and location | Prove the intended risk is detected |
| Negative control | No finding for that rule | Protect legitimate responsive patterns |
| Boundary | Explicit behavior at thresholds and syntax boundaries | Prevent accidental threshold drift |
| Adversarial | Similar-looking syntax in comments, strings, unrelated scopes, or unsupported constructs | Catch lexical false positives |
| Uncertain / unsupported | Explicitly documented limitation or diagnostic | Prevent unknown input from being treated as safe |

Fixture outcomes must be reviewed as TP, TN, FP, FN, or unverified. Unverified cases are not silently
counted as true positives or true negatives. Synthetic fixture metrics describe only that fixture
corpus; they are not estimates of accuracy on arbitrary production repositories.

## Required evidence for a rule change

- Detection contract: what syntax and context the rule recognizes.
- Positive, negative, boundary, and adversarial regression tests.
- Exact evidence string and source location assertions where applicable.
- XML Views and Compose impact review; a source-specific limitation must be stated rather than hidden.
- Known false-positive and false-negative examples.
- Runtime/platform assumptions and confidence rationale.
- Analyzer performance impact for broad scans.

## M1 work log

### Initial slice — Compose lexical masking

- Fixed the Kotlin source pre-pass so raw triple-quoted strings are masked as a single literal.
- Added nested block-comment handling and character-literal masking.
- Preserved line breaks and offsets so findings after comments/literals retain their source line.
- Added regression tests for fake composable declarations in raw strings, nested comments, ordinary strings,
  escaped quotes, and character literals.
- CI passed on JDK 17 and JDK 21 before the slice was squash-merged.

### XML source-location slice

- Replaced the DOM-only tree construction with a namespace-aware SAX traversal. Because SAX reports its cursor after consuming a start tag, the parser maps that cursor back to the opening token so multi-line attributes retain the element's actual first line.
- Preserved Android layout attribute lookup by namespace URI, including documents that use a non-`android` prefix for the Android namespace.
- Made XML parser security settings fail closed instead of silently ignoring unsupported hardening features; DOCTYPE declarations and external entity resolution are disabled.
- Propagated element lines into FF003, FF004, FF005, and FF006 findings.
- Added regression coverage for namespace aliases, element line numbers, finding line numbers, and DOCTYPE rejection.
- CI passed on JDK 17 and JDK 21 before the slice was squash-merged.

### Shared XML parser hardening slices

- Added one shared manifest DOM parser for FF001, FF002, FF011, and manifest platform-context resolution.
- Required namespace awareness, secure processing, DOCTYPE rejection, external entity/DTD disabling, XInclude disabling, and empty external DTD/schema access.
- Removed per-analyzer best-effort parser setup that silently ignored unsupported security settings.
- Extended the same fail-closed security contract to the SAX reader used by XML layout parsing; parser hardening is no longer configured independently in `LayoutParser`.
- Added DOM and SAX tests for ordinary Android namespace parsing and rejection of internal/external entity declarations.

### Merged follow-up slices

- Fixed FF001 handling for `userPortrait` and `userLandscape`, FF006 Android-namespace matching, FF009 fixed/adaptive grid semantics, FF003/FF005 width-qualifier behavior, and FF011 activity/application opt-out scope.
- Added boundary tests for FF001, FF003–FF006, FF009, and FF011; added same-name overload and default-lambda parameter regressions for Compose extraction.
- Added the non-FF `INPUT` diagnostic so XML parse/security failures and source-read/parse errors are visible instead of silently appearing clean.
- Added a pinned external source corpus across Google I/O Schedule, Android Architecture Components samples, Sunflower, and Now in Android. This is a curated file sample, not a full-project accuracy study.
- Added a per-analyzer/full-engine benchmark with p50/p95 latency and per-thread allocation measurements on JDK 17 and JDK 21. See [performance baseline](PERFORMANCE_AND_GRADLE_AUDIT.md).
- Published the [FF001–FF011 rule contract matrix](RULE_CONTRACT_MATRIX.md) and [M1 closeout audit](M1_CLOSEOUT_AUDIT.md).

### Remaining M1 investigations

1. Complete the per-rule boundary/adversarial fixture matrix, especially sparse XML and Compose cases.
2. Expand and independently review the pinned external corpus; reconcile TP/FP/FN/Unverified labels before making accuracy claims.
3. Repeat performance measurements on controlled hardware and a larger corpus; decide whether peak RSS is an M1 requirement.
4. Support expression-bodied composables or surface them through an explicit incomplete-analysis diagnostic.
5. Review manifest source provenance versus merged-manifest inheritance/override semantics and keep this limitation explicit.


