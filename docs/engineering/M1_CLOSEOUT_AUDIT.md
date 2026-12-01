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

## Exit-criteria gaps

| M1 exit criterion | Current evidence | Remaining work |
|---|---|---|
| Every built-in rule has a documented detection contract and limitations | Eleven rules are registered and documented in the rule catalog; individual contracts vary in depth. | Cross-check every rule page against implementation, including platform assumptions, false-positive and false-negative boundaries. |
| Every rule has positive, negative, and boundary tests | Existing unit and synthetic fixture suites cover many cases, but the 45-fixture benchmark is not a complete per-rule boundary matrix; FF011 and some XML/Compose boundaries need explicit matrix review. | Build an auditable per-rule fixture inventory and close uncovered cases. |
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