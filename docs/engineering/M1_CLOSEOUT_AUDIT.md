# M1 Closeout Audit — Static Analysis Trust

**Audit basis:** ViewLint 1.1.1 main at `f5c1ce570fe53a3a76eb09cb51024e3b99860d1f`, including the M1 reliability, rule-contract, external-corpus, input-diagnostic, and analyzer-benchmark slices merged through PR #30.

**Status: IN PROGRESS — NOT READY TO CLOSE.** Core parser and rule-correctness defects have been fixed, and current source-level performance/allocation measurements now exist. The remaining gaps are evidence quality, breadth of validation, and unsupported-source boundaries.

## Completed M1 engineering

| Area | Evidence | Status |
|---|---|---|
| Kotlin lexical masking | Raw strings, nested block comments, character literals, escaped characters, and source-offset preservation; regressions for fake code in comments/literals. | Complete for documented cases |
| Compose function extraction | Default lambda parameters no longer terminate extraction early; overloaded composables are related by source line and body-scoped call matching. | Complete for tested block-body cases |
| Compose grid semantics | GridCells.Fixed is not an adaptive cue; adaptive staggered grids and lazy grid scroll semantics are recognized. | Complete for covered primitives |
| XML layout parsing | Namespace-aware SAX parsing, multiline opening-tag line mapping, Android namespace alias normalization, and DOCTYPE rejection. | Complete for covered cases |
| XML parser security | Shared fail-closed DOM/SAX configuration; required security features cannot silently degrade. | Complete for tested parser providers |
| Manifest parser/security | FF001, FF002, FF011, and manifest platform resolution use shared secure DOM parsing. | Complete for covered cases |
| Manifest property scope | Application properties and activity overrides remain scoped correctly; activity opt-outs cannot leak to siblings. | Complete for covered cases |
| Rule correctness fixes | FF001 userPortrait/userLandscape; FF003/FF005 width-qualifier semantics; FF006 Android-namespace matching; FF009 fixed/adaptive grid semantics and trigger boundaries; FF011 activity/application opt-out behavior. | Merged with regression tests |
| Incomplete-input reporting | Non-FF `INPUT` diagnostic reports XML layout parse/security failures and source-read/parse errors instead of silently presenting those inputs as clean. | Complete for tested failure modes |
| Rule contracts | [Implementation-accurate FF001–FF011 contract matrix](RULE_CONTRACT_MATRIX.md) records triggers, exclusions, severities, and limitations. | Published |
| External source corpus | Four pinned Apache-2.0 projects with XML Views and Compose source samples; source provenance and classifications documented. | Initial curated corpus merged |
| Analyzer performance | Per-analyzer and full-engine p50/p95 timings plus per-thread allocation volume measured on JDK 17 and JDK 21. | First baseline recorded |

## Synthetic benchmark inventory

Source: `viewlint-analyzer/src/test/kotlin/com/viewlint/analyzer/benchmark/AccuracyBenchmarkTest.kt`. Here, `isPositiveFixture=true` means valid code expected not to trigger the target rule; `false` means a defect expected to trigger it.

| Rule | Valid / no-finding controls | Defect / expected-finding fixtures | Total | Current note |
|---|---:|---:|---:|---|
| FF001 | 1 | 1 | 2 | Unit tests cover userPortrait/userLandscape and API 36/37 behavior. |
| FF002 | 1 | 1 | 2 | Unit tests cover SDK defaults, activity/application inheritance, and compatibility behavior. |
| FF003 | 2 | 1 | 3 | Unit tests cover default-layout baseline, width variants, and landscape-only non-suppression. |
| FF004 | 1 | 1 | 2 | Unit tests cover both-axis 300dp threshold and dp literal boundaries. |
| FF005 | 1 | 1 | 2 | Unit tests cover strict >15 node threshold, width variants, and landscape-only non-suppression. |
| FF006 | 1 | 2 | 3 | Unit tests cover Android namespace aliases and app/tools namespace negative controls. |
| FF007 | 9 | 5 | 14 | Strongest synthetic coverage; unit tests include 48/64/65/120/121dp boundaries. |
| FF008 | 1 | 3 | 4 | Role/severity unit tests exist; additional alias and modifier-interaction cases remain useful. |
| FF009 | 6 | 1 | 7 | Unit tests cover trigger thresholds, adaptive/fixed grids, and delegated adaptive cues. |
| FF010 | 3 | 3 | 6 | Dual-axis and leaf/input controls exist; more alias and nested-scroll boundaries remain useful. |
| FF011 | 1 | 1 | 2 | Unit tests cover activity overrides, app inheritance, and API 35/36 behavior. |
| **Total** | **27** | **20** | **47** | Synthetic regression corpus only; not production precision/recall evidence. |

Additional unit suites: `OrientationRestrictionAnalyzerTest` (13 tests), `AspectRatioAnalyzerTest` (12), `ResizabilityCompatibilityAnalyzerTest` (8), `LayoutAnalyzersTest` (12 across FF003–FF006), and `ComposeAnalyzersTest` (18 across FF007–FF010). These are not interchangeable with independent review labels.

## Pinned external source corpus

The checked-in corpus contains selected source files from four immutable upstream revisions:

| Project | Source scope | Intended evidence |
|---|---|---|
| Google I/O Schedule | Two base/width-qualified XML layout pairs | XML resource pairing and flexible layout negative controls |
| Android Architecture Components samples | `contributor_item.xml`, `repo_item.xml` | Data-binding/ConstraintLayout controls; `tools:layout_editor_absoluteX` must not trigger FF006 |
| Sunflower | `item_plant_description.xml`, `PlantListScreen.kt` | XML negative control; fixed two-column Compose screen retained as an unverified FF009 review candidate |
| Now in Android | `BookmarksScreen.kt` | Overloaded screen delegation to `StaggeredGridCells.Adaptive`; must not be reported as lacking adaptive handling |

See [external corpus provenance and reproduction](../../viewlint-analyzer/src/test/resources/external-corpus/README.md).

**Corpus limitation:** this is a curated source-file sample, not a complete scan/build of those repositories. The Sunflower FF009 candidate is explicitly unverified. The current labels are source-reviewed regression expectations, not independent double-review TP/FP/FN adjudications. No production precision/recall percentage is claimed.

## Current analyzer performance and allocation baseline

The benchmark runs 8 warmups and 30 measured invocations per analyzer on GitHub-hosted Ubuntu amd64 runners with 4 reported processors.

| Full engine metric | JDK 17.0.21.1 | JDK 21.0.13.1 |
|---|---:|---:|
| Files in combined context | 10 (1 manifest, 7 XML, 2 Kotlin) | 10 |
| p50 invocation duration | 15.96 ms | 14.35 ms |
| p95 invocation duration | 26.64 ms | 24.48 ms |
| p50 per-thread allocated bytes | 12.193 MB | 12.171 MB |

Per-rule values and raw JSON artifacts are recorded in [Performance and Gradle Integration Audit](PERFORMANCE_AND_GRADLE_AUDIT.md). These numbers include parsing and file I/O; allocated bytes are not retained heap or peak RSS. They are initial reference measurements, not regression thresholds.

## Remaining M1 gaps

| Exit criterion | Current evidence | Remaining work |
|---|---|---|
| Every built-in rule has a documented detection contract and limitations | FF001–FF011 are cross-checked in the rule contract matrix. | Keep docs/tests synchronized as rules change; review the matrix against any new false-positive reports. |
| Every rule has positive, negative, boundary, and adversarial tests | 47 synthetic fixtures plus unit and external-source tests. | Expand sparse per-rule cases, especially FF004/FF005/FF006/FF008/FF010, and verify source evidence/location assertions for each boundary. |
| External validation is pinned, reproducible, reviewed, and reconciled | Four projects, immutable SHAs, checked-in selected source files, deterministic CI tests. | Expand to larger project/module scopes; obtain independent review labels; reconcile raw finding counts before making precision/recall claims. |
| Performance and memory baselines are repeatable | First p50/p95 and allocation baselines exist on JDK 17/21. | Repeat on a controlled machine; add a larger corpus size; decide whether process-level peak RSS is required in addition to allocation volume. |
| Unknown/unsupported source remains visible or precisely bounded | `INPUT` reports tested XML parse/security and source read failures; Kotlin lexical limits are documented. | Expression-bodied composables are not extracted and are not yet surfaced by INPUT; decide whether to support them or add a targeted incomplete-analysis diagnostic. |

## Completion gate

M1 can be marked **Complete** only after:

1. The remaining per-rule boundary/adversarial cases are added and pass on JDK 17 and JDK 21.
2. The external corpus is expanded beyond selected files and independently reviewed, with raw results and reconciled TP/FP/FN/Unverified labels.
3. Performance results are repeated under controlled conditions with at least one larger corpus; peak RSS is either measured or explicitly excluded from the M1 contract with rationale.
4. Expression-bodied composables and other unsupported syntax are either analyzed or surfaced as incomplete analysis; documented limitations must match actual parser behavior.
5. The final rule contract, fixture inventory, external corpus, and benchmark report are cross-checked against the same source commit.

Until these conditions are met, M1 remains **In progress**. Do not mark M1 complete or treat M2 as unblocked by assumption.

## Merged M1 implementation and evidence slices

- PR #3 — Compose lexical hardening.
- PR #4 — XML SAX source locations and parser hardening.
- PR #5 — Shared fail-closed manifest DOM parser.
- PR #6 — Shared DOM/SAX XML security configuration.
- PR #7 — Manifest compatibility opt-out scope.
- PR #11–#19 — FF001/FF003/FF004/FF005/FF006/FF009/FF011 correctness and boundary coverage.
- PR #22 — Compose function body extraction with default lambda parameters.
- PR #24 and #29 — Pinned external project corpus and expansion.
- PR #26 — FF009 trigger boundaries.
- PR #28 — INPUT incomplete-source diagnostics.
- PR #30 — Analyzer throughput/allocation benchmark.

No version bump or release is part of M1 closeout.
