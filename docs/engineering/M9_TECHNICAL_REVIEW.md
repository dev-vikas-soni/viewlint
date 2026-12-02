# M9 Recommendation Catalog — Technical Review

## Scope and review boundary

This is a source-level technical review of the deterministic recommendation text in
`FindingInsightEngine`, cross-checked against the intended rule categories and the
catalog's automated coverage. It is not a substitute for an Android application
review with positive, negative, and boundary fixtures. It does not establish detector
precision/recall or authorize marking the human sign-off matrix complete.

## Rule-by-rule review

| Rule | Recommendation review | Main misuse risk to guard against | Technical disposition |
|---|---|---|---|
| FF001 | Conditional removal of orientation lock; retain documented product constraints and test supported window states. | Removing an intentional orientation policy without product approval. | Guidance is conditional; human example review remains required. |
| FF002 | Review max-aspect-ratio cap and prefer responsive layouts; retain only documented constraints. | Removing a deliberate aspect-ratio policy. | Guidance is conditional; human example review remains required. |
| FF003 | Replace fixed root width only when the root should consume available width; allow qualified resources when design differs. | Applying `match_parent` where a constrained design width is intentional. | Parent-aware wording is appropriate; fixture review remains required. |
| FF004 | Replace large child dimensions with parent constraints or bounded sizing; preserve intentional design tokens. | Removing fixed dimensions that encode a valid design token. | Explicit exception is present; fixture review remains required. |
| FF005 | Treat missing recognized adaptive resource variants as a review prompt; verify custom/runtime adaptation before adding qualifiers. | False positives for adaptive behavior implemented outside resource qualifiers. | Conservative caveat is present; detector boundaries need human examples. |
| FF006 | Prefer constraint/relative placement over coordinate positioning and validate font/window changes. | Replacing deliberate overlay/coordinate composition without understanding parent semantics. | Direction is reasonable; overlay boundary fixtures are required. |
| FF007 | Prefer parent/window-derived Compose constraints, selecting modifiers according to design intent. | Mechanical replacement of every fixed dimension with `fillMaxWidth`. | Explicitly rejects mechanical replacement; human Compose review remains required. |
| FF008 | Bound required-size behavior or let parent allocate space; retain deliberate overflow only when tested. | Removing deliberate overflow/bleed effects. | Intentional-overflow caveat is present; fixture review remains required. |
| FF009 | Review recognized adaptive cues and verify custom design-system abstractions before changing code. | Treating absence of a recognized cue as proof that the screen is non-adaptive. | Explicit review-prompt semantics are present; custom-abstraction fixtures are required. |
| FF010 | Inspect combined modifier constraints and remove only redundant restrictions. | Removing a modifier whose purpose is not obvious from the local chain. | Advice is review-first; parent-constrained examples are required. |
| FF011 | Enable resizing when multi-window/large-screen support is expected; document intentional policy. | Enabling resizing where the product intentionally excludes multi-window. | Conditional guidance is present; product-policy review remains required. |

## Cross-cutting checks

- Recommendations are directions, not generated patches.
- Every built-in identifier FF001–FF011 maps to explicit guidance in the catalog.
- Unknown/custom identifiers preserve provider remediation and do not receive an invented impact statement.
- Verification steps are suggestions; they do not claim that a scenario has executed.
- FF005 and FF009 are especially sensitive to custom adaptive implementations and must remain review prompts, not definitive defect claims.

## Acceptance status

- [x] Source-level recommendation wording reviewed for unconditional or mechanically unsafe advice.
- [x] Known-rule catalog coverage and unknown-rule fallback are covered by automated tests.
- [ ] Independent human reviewer validates positive, negative, and boundary examples for each rule.
- [ ] Human reviewer records evidence references and approved/revision-required decisions in `M9_HUMAN_REVIEW_MATRIX.md`.

Do not change the human review matrix to approved based on this document alone.
