# M1 Closeout Audit — Static Analysis Trust

**Current audit basis:** `main` at `de014f8345719290cabc4f0d6a53c5dc0f3adb13` (M1-D merge, 2026-12-01).
**M1-E outcome: BLOCKED — M1 remains in progress. Do not start M2.**

This reconciliation supersedes conflicting status statements in the historical audit detail below. It records the current state of M1-A through M1-D and the evidence checked for M1-E. A green build is necessary but does not override outstanding acceptance and corpus-review criteria.

## M1-E milestone reconciliation

| Slice | Current evidence | Audit decision |
|---|---|---|
| M1-A — Rule acceptance matrix | PR #39 merged. `RULE_ACCEPTANCE_MATRIX.md` maps FF001–FF011 to canonical tests and explicitly lists unresolved boundary/adversarial cases. | **Open.** The matrix is useful and auditable, but it still records gaps that must be covered by assertions or resolved as explicit bounded non-goals. |
| M1-B — External corpus | PR #40 merged. Five pinned Apache-2.0 projects; 7 XML resources and 4 Kotlin/Compose sources. Offline regression tests cover selected XML rules and FF009 adaptive controls. | **Open.** The corpus is expanded, but the corpus README explicitly says independent double review has not happened. The Sunflower fixed-grid FF009 result remains unverified. Do not publish precision/recall. |
| M1-C — Scale and memory | PR #41 merged. Deterministic 1/10/50-module full-engine points (5/50/250 input files), repeated measurements, per-thread allocation, and sampled aggregate Gradle JVM RSS. | **Complete for M1.** The documented decision accepts sampled aggregate RSS for this milestone. Unsampled process-tree peak, retained heap, and native allocation remain out of scope and must not be implied by the measurements. |
| M1-D — Parser uncertainty | PR #42 merged. `ComposeParseStatus` exposes `FAILED`, `PARTIAL`, and `NO_KNOWN_GAPS`; INPUT diagnostics consume that status; unsupported lexical cases are bounded in the parser contract. | **Complete for the documented lexical contract.** This is not Kotlin compiler validation, and absence of INPUT is not proof of complete discovery or safety. |
| M1-E — Final audit | Reconciles merged evidence, current gaps, benchmark decisions, and the latest compatibility CI. | **Audit performed; closeout blocked** by M1-A and M1-B. |

## Current CI evidence

- Main push CI run **#124** (`46632694892`) on commit `de014f8`: both **JDK 17** and **JDK 21** jobs completed successfully.
- M1-D pull-request CI run **#123** (`46632353695`): both JDK jobs completed successfully.
- M1-C main push CI run **#122** (`46631808356`): both JDK jobs completed successfully, including the scale/memory benchmark step.
- The workflow runs `./gradlew check viewlint` and the scale/memory benchmark script in each JDK matrix job. These results validate the current merged tree; they do not close the remaining evidence-review gaps.

## Remaining M1 exit work

### M1-A — Resolve the acceptance-matrix gaps

The current matrix still calls out work that must be made auditable. At minimum, review and either add named assertions or explicitly bound the behavior for:

- **FF001 / FF002:** orientation constants, target-SDK branches, inheritance, and platform downgrade paths.
- **FF003–FF006:** qualifier pairing, exact 299/300dp two-axis boundaries, exact 15/16-node boundaries, and namespace/resource-reference adversarial cases.
- **FF008:** paired 48dp/49dp role-boundary assertions and argument-expression handling.
- **FF009:** exact 250/251-character body boundary and explicit same-file versus multi-file delegation expectations.
- **FF010:** modifier-order permutations and mixed required/fixed/bounded chains.
- **FF011:** application false inheritance, activity true override, and explicit activity false as separately asserted cases.

A row is not closed merely because a general test exists. The matrix must point to the exact assertion, or clearly state why the case is a bounded non-goal.

### M1-B — Independently adjudicate the pinned corpus

- Perform a second review of the pinned source scopes and recorded analyzer output; distinguish this from the original source review.
- Record per-file/per-rule expected outcomes with evidence and reviewer disposition.
- Resolve the Sunflower Compose FF009 candidate as TP, FP, FN, or Unverified; retain Unverified if evidence is insufficient.
- Reconcile TP/FP/FN/Unverified totals. Do not calculate or market precision/recall from the current selected negative-control subset.

## M1 completion decision

**M1 is not complete.** M1-C, M1-D, and the JDK 17/21 CI gate are evidenced as complete for their documented scope. M1-A still has explicit acceptance-matrix gaps, and M1-B still lacks independent corpus adjudication. Keep the roadmap status as **In progress** and do not start M2 until both blockers are resolved and this audit is refreshed against the resulting commits and CI runs.

---

## Historical audit detail

The sections below retain the earlier detailed inventory and benchmark evidence. Where an earlier status or completion statement conflicts with the M1-E reconciliation above, the reconciliation above is authoritative.

**Audit basis:** ViewLint main after PR #34 (squash commit 480136d925154badccd8a8a8d47d70f45f958c05).

**Status: NOT COMPLETE.** M1 has made substantial progress in parser correctness, rule contracts, external-source regression coverage, incomplete-input reporting, and analyzer benchmarking. The remaining gaps are evidence quality, parser uncertainty boundaries, and scale/memory characterization. This audit intentionally does not convert partial evidence into a completion claim.

## Completed M1 slices

| Area | Evidence | Status |
|---|---|---|
| Kotlin lexical masking | Compose pre-pass masks raw strings, nested block comments, character literals, escaped characters, and preserves offsets/line breaks. Phantom declarations inside comments/literals are covered. | Complete for documented lexical cases |
| Compose declaration boundaries | PR #22 fixes default lambda parameters being mistaken for function-body braces; regression covers a delegated adaptive staggered grid. | Complete for covered signature forms |
| XML layout parsing | Namespace-aware SAX parsing, opening-tag line mapping for multiline tags, Android namespace-alias normalization, and DOCTYPE rejection. | Complete for covered cases |
| XML parser security | Shared fail-closed DOM/SAX security configuration; required protections cannot silently degrade. | Complete for covered providers |
| Manifest parser security and scope | FF001, FF002, FF011 and manifest platform resolution use shared secure DOM parsing. Application compatibility properties remain application-scoped; activity overrides do not leak to siblings. | Complete for covered cases |
| Rule contracts | PR #21 adds an implementation-checked contract matrix for FF001–FF011, including trigger conditions, suppressions, platform assumptions, and known limitations. | Complete as a contract snapshot |
| Rule correctness regressions | Merged fixes cover XML Android-namespace aliases (FF006), adaptive qualifier semantics (FF003/FF005), adaptive Compose grid semantics (FF009), delegated Compose overloads (FF009), and user-constrained orientation behavior (FF001). | Complete for reported regressions |
| Boundary tests | Dedicated tests cover FF004's 300dp/two-axis threshold, FF005's strict greater-than-15 node threshold and width variants, FF006 namespace boundaries, and FF009 modifier-count/substantial-body triggers. | Expanded; not exhaustive |
| Input completeness | Non-FF INPUT diagnostic reports XML layouts that fail secure parsing and Kotlin sources that cannot be read/lexically processed. | Complete for explicit parse/read failures; not general syntax uncertainty |
| External source corpus | PRs #24 and #29 plus M1-B pin selected source files from Google I/O Schedule, Now in Android, Android Architecture Components samples, Sunflower, and Adaptive Apps Samples. | Expanded curated corpus; independent double review remains open |
| Analyzer performance | PR #30 adds per-analyzer and full-engine p50/p95 latency and per-thread allocation reports on JDK 17 and JDK 21. PR #34 adds an analysis-scoped cache for XML, manifest DOM, and Compose parse results. | Repeatable baseline captured and repeated parsing reduced |
| CI compatibility | Reliability, corpus, diagnostic, boundary, and benchmark changes pass the repository matrix on JDK 17 and JDK 21. | Complete for tested matrix |

## Current synthetic benchmark inventory

Source: viewlint-analyzer/src/test/kotlin/com/viewlint/analyzer/benchmark/AccuracyBenchmarkTest.kt. Here, isPositiveFixture=true means valid code expected not to trigger the target rule; false means a defect expected to trigger it.

| Rule | Valid / no-finding controls | Defect / expected-finding fixtures | Total | Coverage note |
|---|---:|---:|---:|---|
| FF001 | 1 | 1 | 2 | API 36/37 behavior has additional unit coverage. |
| FF002 | 1 | 1 | 2 | SDK 23/24/35/36 and manifest inheritance have additional unit coverage. |
| FF003 | 2 | 1 | 3 | Root variant and fixed-width cases; dedicated qualifier and boundary tests add coverage. |
| FF004 | 1 | 1 | 2 | Dedicated tests cover the strict 300dp threshold and require both dimensions. |
| FF005 | 1 | 1 | 2 | Dedicated tests cover the strict greater-than-15 node threshold and width-variant behavior. |
| FF006 | 1 | 2 | 3 | Dedicated tests cover custom namespace negatives and Android namespace aliases. |
| FF007 | 9 | 5 | 14 | Strongest synthetic coverage; dedicated tests include 48/64/65/120/121dp boundaries. |
| FF008 | 1 | 3 | 4 | Role/severity tests exist; more threshold and modifier-interaction boundaries remain useful. |
| FF009 | 6 | 1 | 7 | Added fixed-vs-adaptive grid, delegated adaptive, modifier-count, and substantial-body cases; broader syntax/cross-file coverage remains. |
| FF010 | 3 | 3 | 6 | Dual-axis and leaf-control cases exist; broaden syntax and alias boundaries. |
| FF011 | 1 | 1 | 2 | Explicit true/false declarations; unit tests cover API 35/36 conditions. |
| **Total** | **27** | **20** | **47** | Synthetic regression corpus only; not production accuracy evidence. |

This inventory is a snapshot, not a claim of complete boundary coverage. Older documents stating 45 or 46 fixtures are stale. The default registry contains eleven FF rules (FF001–FF011) plus the non-FF INPUT diagnostic; there is no FF012.

## Pinned external corpus

The checked-in corpus is described in viewlint-analyzer/src/test/resources/external-corpus/README.md.

| Project | Pinned revision | Included source subset | Classification |
|---|---|---|---|
| Google I/O Schedule | 738e1e008096fad5f36612325275e80c33dbe436 | 4 XML resources (two base/width-qualified pairs) | Negative controls for selected XML layout rules |
| Now in Android | 2982e63cb691ad49cd009aab43dc206fee6699c2 | 1 Compose source | Negative control for delegated adaptive handling (FF009) |
| Android Architecture Components samples | e849ce3004ccd1132a121cf513bbcb7996d95c30 | 2 XML resources | Negative controls, including a design-time tools: coordinate attribute |
| Sunflower | 2a357a31551bb53f3fe80382a9ce6d30bcc8b960 | 1 XML resource and 1 Compose source | XML negative control; fixed-column Compose screen is an unverified FF009 review candidate |
| Adaptive Apps Samples | fd63bdc8ea013a526d8f651c1c52ba1b428bf257 | 2 Compose sources | Source-reviewed FF009 negative controls for NavigationSuiteScaffold and WindowSizeClass/GridCells.Adaptive handling |

**Accounting:** 7 XML resources, 4 Kotlin/Compose sources, 5 upstream projects. Tests run against checked-in files; they do not build upstream projects or execute emulator scenarios.

This is source-level regression evidence, not a statistically representative production corpus. The Sunflower Compose finding is explicitly unverified and must not be counted as a true positive. The current corpus has not undergone independent double review and does not support precision/recall claims.

## Current analyzer performance baseline

Sources: before-cache artifacts from CI run 46619530274 (commit c6d9efc58ecd426e0fc6bad9456e84e0f9eae745) and after-cache artifacts from CI run 46621327928 (PR head 76380b81a772c9bcbaa5944701471d82c8eba097; merged as PR #34). Both used Linux amd64 runners with 4 available processors, 8 warmups, and 30 measured invocations per analyzer case.

| Full engine metric | JDK 17 before cache | JDK 17 after cache | JDK 21 before cache | JDK 21 after cache |
|---|---:|---:|---:|---:|
| p50 latency | 17.72 ms | 6.52 ms | 19.37 ms | 5.28 ms |
| p95 latency | 27.35 ms | 7.08 ms | 28.96 ms | 5.66 ms |
| p50 current-thread allocation | 12.28 MB | 2.66 MB | 12.13 MB | 2.62 MB |
| p95 current-thread allocation | 12.28 MB | 2.66 MB | 12.15 MB | 2.62 MB |
| Files per second at p50 | 564.26 | 1,533.22 | 516.33 | 1,894.56 |

On this input set, the engine p50 fell by approximately 63% on JDK 17 and 73% on JDK 21. Current-thread allocated bytes fell by approximately 78% on both JDKs.

The full-engine case processes a combined context containing one generated manifest, 7 XML resources, and 2 Kotlin sources. The analysis-scoped cache reuses XML layout trees, manifest DOM documents, individual Compose parse results, and resolved multi-file Compose source sets only during one ViewlintEngine.analyze call. The cache is cleared after the call; there is no cross-invocation retention. Per-rule measurements are recorded in the downloadable CI JSON artifacts.

These values are for this specific curated input set and CI environment. They are not peak RSS, retained heap, native allocation, whole-project performance, or a universal performance guarantee. The benchmark includes file I/O. The per-rule cases invoke analyzers directly; the ENGINE case measures the analysis-scoped cache path.

## M1-C multi-module scale and process-memory benchmark

`AnalyzerScaleBenchmarkTest` adds deterministic generated project-scale points at 1, 10, and 50 modules. Each module contributes one manifest, three XML layout resources, and one Kotlin/Compose source: 5, 50, and 250 input files respectively. The test measures the full default ViewLintEngine path with 2 warmups and 5 measured invocations per point, reporting p50/p95 latency, per-thread allocated bytes, and stable finding counts. These generated fixtures characterize scaling; they are not external-project accuracy evidence.

`benchmarks/run_scale_memory_benchmark.sh` runs the scale test in a fresh `--no-daemon` Gradle invocation and samples aggregate RSS across Gradle launcher/daemon/test-worker JVM processes at 100ms intervals. The companion report records the maximum sampled aggregate RSS and sample count. This is a process-memory characterization; summing per-process RSS can double-count shared pages, and 100ms sampling can miss short peaks. It is not an unsampled OS-level process-tree peak, retained heap, or native-allocation measurement.

CI run #118 (`46631041487`, commit `8aea988ccba8bbbe49d677cfb8a9a60eed613044`) captured both JDK artifacts on Ubuntu 26.04 runners with 4 available processors (Temurin 17.0.21.1 and 21.0.13.1).

| Modules | Input files | JDK 17 p50 / p95 | JDK 17 p50 allocation | JDK 21 p50 / p95 | JDK 21 p50 allocation |
|---:|---:|---:|---:|---:|---:|
| 1 | 5 | 9.29 / 12.96 ms | 0.74 MiB | 7.25 / 8.93 ms | 0.73 MiB |
| 10 | 50 | 39.45 / 40.82 ms | 7.07 MiB | 30.85 / 35.71 ms | 6.90 MiB |
| 50 | 250 | 73.49 / 100.76 ms | 34.35 MiB | 78.30 / 103.89 ms | 33.58 MiB |

The maximum sampled aggregate Gradle JVM RSS was 1.85 GiB on JDK 17 (137 samples) and 1.42 GiB on JDK 21 (128 samples). The sampling sum can double-count shared pages and the 100ms interval can miss short peaks. p95 is the upper observation from only 5 measured invocations, so these are directional baselines, not service-level guarantees.

**M1 decision:** sampled aggregate Gradle JVM RSS is sufficient as the M1 process-memory characterization. An unsampled OS-level process-tree peak is not required to close M1-C. Retained heap, native allocation, and precise process-tree peak profiling remain outside this milestone and are required before making stronger memory-capacity claims.

Artifacts: `m1-scale-memory-jdk-17` and `m1-scale-memory-jdk-21`, alongside the existing `m1-analyzer-benchmark-jdk-17/21` reports.

## Exit-criteria gaps

| M1 exit criterion | Current evidence | Remaining work |
|---|---|---|
| Every built-in rule has an implementation-accurate contract | FF001–FF011 contract matrix and dedicated rule documentation exist. | Continue keeping contracts synchronized with implementation changes; review ambiguous semantics against Android platform behavior. |
| Every rule has positive, negative, boundary, and adversarial tests | 47 synthetic fixtures plus dedicated unit/parser tests. FF004, FF005, FF006, and FF009 received additional boundary coverage. | Complete a common acceptance matrix mapping each trigger, suppression, boundary, and adversarial input to a test; fill remaining sparse cases, especially FF008/FF010 syntax and Compose cross-file behavior. |
| Regression corpus has independently reviewed classifications | Four pinned projects, 7 XML resources, 2 Kotlin sources; negative controls and one unverified candidate. | Expand the source sample, record exact source scopes and raw findings, independently adjudicate TP/FP/FN/Unverified, and reconcile totals before any accuracy metric is published. |
| Unsupported/unresolved constructs remain visible as uncertainty | M1-D adds `ComposeParseStatus` (`FAILED`, `PARTIAL`, `NO_KNOWN_GAPS`), INPUT ERROR/WARNING behavior, direct Compose annotation-alias recognition, and a dedicated parser uncertainty contract with regression tests. | CI validation pending. Custom wrapper/meta-annotations, re-exported aliases, string-template interpolation, type resolution, and complete Kotlin grammar remain outside the lexical guarantee; absence of INPUT is not proof of safety. |
| Performance and memory baselines use repeatable project fixtures | Per-rule and full-engine p50/p95 and per-thread allocation captured on JDK 17/21. | Completed in CI run #118 on JDK 17 and JDK 21. The sampled aggregate Gradle JVM RSS is accepted for M1; unsampled peak/retained-heap profiling remains future evidence for stronger memory claims. Keep results tied to exact corpus and runner revisions. |

## Evidence-quality corrections

- The old cross-project report is v0.9.3-era evidence; its fixture/review counts do not reconcile reliably and must not be presented as current accuracy.
- The old performance audit is based on a previous implementation/environment. Its timings and heap estimate are not current baselines.
- The current run_performance_benchmark.sh reports Gradle command duration only; it must not be described as analyzer-only timing.
- The current analyzer benchmark reports invocation latency and per-thread allocation, not retained heap or peak RSS.
- The current FF rule registry contains eleven built-in rules, FF001–FF011. The INPUT diagnostic is non-FF and there is no FF012.

## Completion gate

M1 can be marked **Complete** only after:

1. A rule-by-rule contract and acceptance matrix covers every trigger, suppression, boundary, and adversarial case for FF001–FF011.
2. Remaining test gaps are closed and the full suite passes on JDK 17 and JDK 21.
3. The external corpus is expanded and independently adjudicated with reconciled TP/FP/FN/Unverified accounting.
4. The JDK 17/21 performance artifacts are retained, compared, and supplemented with a larger scale point; decide and document the peak-RSS requirement.
5. Unsupported/unresolved parser behavior is surfaced as explicit uncertainty or bounded by a precise contract that prevents “not recognized” from being interpreted as “safe.”

Until those conditions are met, M1 remains **In progress**. Do not start M2 on the assumption that M1's trust and evidence gates are complete.

## Merged M1 changes

- PR #3 — Compose lexical hardening.
- PR #4 — XML SAX parsing and source locations.
- PR #5 — Shared fail-closed manifest DOM parser.
- PR #6 — Shared DOM/SAX parser security configuration.
- PR #7 — Manifest compatibility opt-out scope correctness.
- PR #10/#11 — Fixture inventory and FF011 boundary tests.
- PR #12 — Android namespace correctness for FF006.
- PR #14/#15 — Compose grid semantics and XML rule boundary coverage.
- PR #17/#18/#19 — XML qualifier precision, Compose delegation, and orientation restrictions.
- PR #21/#22 — Rule contract matrix and Compose default-lambda parser correction.
- PR #24/#29 — Pinned four-project external regression corpus.
- PR #26/#27/#28/#30 — FF009 trigger boundaries, benchmark metadata correction, INPUT diagnostic, and analyzer throughput/allocation benchmark.
- PR #34 — Analysis-scoped parser cache, reducing repeated XML/manifest/Compose parsing within one engine analysis.
