# M1 Closeout Audit — Static Analysis Trust

**Audit basis:** ViewLint 1.1.1 source tree after PR #7 (merge commit b915404895974b34f4f78d96c8c8504e6f247102).

**Status: NOT COMPLETE.** The parser-hardening and manifest-scope fixes are merged, but the repository does not yet satisfy every M1 exit criterion. This audit deliberately separates completed engineering from evidence that is still missing.

## Completed M1 slices

| Area | Evidence | Status |
|---|---|---|
| Kotlin lexical masking | Compose pre-pass handles raw strings, nested block comments, character literals, escaped characters, and preserves offsets/line breaks; regression tests cover phantom code in literals/comments. | Complete for documented lexical cases |
| XML layout parsing | Namespace-aware SAX parsing, opening-tag line mapping for multiline tags, namespace-alias handling, and DOCTYPE rejection. | Complete for covered cases |
| XML parser security | Shared fail-closed DOM/SAX security configuration; required parser protections cannot silently degrade. | Complete for covered providers |
| Manifest parser security | FF001, FF002, FF011 and manifest platform resolution use shared secure DOM parsing. | Complete for covered cases |
| Manifest opt-out scope | Application properties are resolved from application direct children; activity overrides remain activity-scoped; PR #7 regression test protects sibling activities. | Complete for covered cases |
| CI compatibility | Merged reliability slices passed the repository CI matrix on JDK 17 and JDK 21. | Complete for tested matrix |

## Current synthetic benchmark inventory

Source: viewlint-analyzer/src/test/kotlin/com/viewlint/analyzer/benchmark/AccuracyBenchmarkTest.kt. In this fixture model, isPositiveFixture=true means valid code that should not trigger the target rule; false means a defect fixture expected to trigger it.

| Rule | Valid / no-finding controls | Defect / expected-finding fixtures | Total | Coverage note |
|---|---:|---:|---:|---|
| FF001 | 1 | 1 | 2 | Platform-specific API 36/37 behavior is additionally covered by unit tests. |
| FF002 | 1 | 1 | 2 | SDK 23/24/35/36 and manifest inheritance are additionally covered by unit tests. |
| FF003 | 2 | 1 | 3 | Root variant and fixed-width cases exist; more qualifier/threshold boundaries needed. |
| FF004 | 1 | 1 | 2 | Sparse; add dimension-unit and threshold boundaries. |
| FF005 | 1 | 1 | 2 | Sparse; add complexity threshold and qualifier/variant boundaries. |
| FF006 | 1 | 2 | 3 | AbsoluteLayout and coordinate cases exist; expand negative/adversarial coverage. |
| FF007 | 9 | 5 | 14 | Strongest synthetic coverage; dedicated tests cover 48/64/65/120/121dp boundaries. |
| FF008 | 1 | 3 | 4 | Role/severity tests exist; add explicit threshold and modifier interaction boundaries. |
| FF009 | 6 | 1 | 7 | Adaptive cue controls exist; broaden negative and delegated/cross-file boundaries. |
| FF010 | 3 | 3 | 6 | Dual-axis and leaf-control cases exist; broaden syntax and alias boundaries. |
| FF011 | 0 | 1 | 1 | Benchmark has no valid/no-finding control; unit tests cover true values and API 35/36 conditions. |
| **Total** | **26** | **20** | **46** | Synthetic regression corpus only; not production accuracy evidence. |

This inventory is a snapshot, not a claim that every rule has complete boundary coverage. The benchmark test itself currently has 46 fixtures; older historical documents that state 45 fixtures are stale.

## Exit-criteria gaps

| M1 exit criterion | Current evidence | Remaining work |
|---|---|---|
| Every built-in rule has a documented detection contract and limitations | Eleven rules are registered and documented in the rule catalog; individual contracts vary in depth. | Cross-check every rule page against implementation, including platform assumptions, false-positive and false-negative boundaries. |
| Every rule has positive, negative, and boundary tests | The current synthetic benchmark has 46 fixtures across FF001–FF011 (26 valid/no-finding controls and 20 defect/expected-finding cases). It is not a complete per-rule boundary matrix: FF011 has only one benchmark defect fixture and no benchmark negative control; FF004, FF005, FF006, and FF009 have sparse boundary coverage. Dedicated unit tests cover additional cases, but those are not yet inventoried against a common acceptance matrix. | Build and maintain an auditable per-rule fixture inventory, add explicit negative controls and threshold/platform boundaries where missing, and verify every rule's evidence/location assertions. |
| Regression tests cover known false positives and missed patterns | Compose Reddit-feedback regressions, lexical masking, XML namespace/line, parser security, and manifest opt-out regressions exist. | Expand adversarial fixtures across every rule and parser boundary. |
| Unsupported/unresolved constructs remain uncertainty, not silently safe | Parser limitations are documented, but not every unsupported or unresolved Kotlin/XML construct produces a first-class uncertainty diagnostic. | Define and implement explicit unsupported/unknown reporting where a silent miss would be misleading; otherwise state precise limitations. |
| Performance and memory baselines use repeatable project fixtures | Existing performance figures and cross-project validation are historical. The current script measures Gradle command timing over synthetic tests, not representative analyzer throughput or controlled memory. | Build a pinned cross-project corpus and current analyzer-time / memory measurements for both XML and Compose. |

## Evidence-quality corrections

- The old cross-project report is v0.9.3-era evidence; its fixture/review counts do not reconcile reliably and must not be presented as current accuracy.
- The old performance audit is based on a previous implementation/environment. Its timings and heap estimate are not current M1 baselines.
- The old Kotlin parsing compatibility matrix contradicted the merged lexical hardening; it has been updated to reflect current supported masking and its actual boundaries.
- The current built-in registry contains eleven rules, FF001–FF011. There is no FF012 in the current default registry.

## Completion gate

M1 can be marked **Complete** only after:
1. A rule-by-rule contract and fixture matrix is checked against all eleven registered rules.
2. Missing positive, negative, boundary, and adversarial cases are added and pass on JDK 17 and JDK 21.
3. The cross-project corpus is pinned, reproducible, reviewed, and its accounting reconciles.
4. Current analyzer throughput and memory baselines are measured and documented.
5. Unknown/unsupported behavior is either surfaced explicitly or bounded by precise documented limitations.

Until those conditions are met, M1 remains **In progress**. M2 should not use M1 completion as an assumed prerequisite without revisiting these gaps.

## Merged M1 reliability changes

- PR #3 — Compose lexical hardening.
- PR #4 — XML SAX parsing and source locations.
- PR #5 — Shared fail-closed manifest DOM parser.
- PR #6 — Shared DOM/SAX parser security configuration.
- PR #7 — Manifest compatibility opt-out scope correctness.

All were squash-merged. PR #7 merge commit: b915404895974b34f4f78d96c8c8504e6f247102.