# ViewLint Roadmap

> **Current published release: 2.0.0 — December 2, 2026. ViewLint 3.0.0 is in release-candidate hardening.** This roadmap separates shipped capabilities, merged implementation, verified acceptance evidence, and deferred proposals.

## Product direction

ViewLint helps Android teams identify adaptive-UI risks early, understand why a source pattern may be restrictive, and progressively validate selected scenarios with runtime evidence.

The product is built around four principles:

1. Static analysis must remain useful without an emulator.
2. Runtime verification is explicit, opt-in, and evidence-producing.
3. XML Views and Jetpack Compose retain independent source frontends.
4. Findings, scenario plans, executed scenarios, and visual comparisons must never be conflated.

## Release status

| Release | Status | Summary |
|---|---|---|
| 0.7.x–1.0.0 | Published | Initial plugin, static rule set, reports, and adoption workflow |
| 1.1.1 | Published | Runtime/dependency stability and consumer integration coverage |
| **2.0.0** | **Published — Dec 2, 2026** | Gradle production readiness, isolated quality-gate evaluation, deterministic gate artifacts, report-only execution, and release validation |

**Current plugin coordinate:** `io.github.dev-vikas-soni.viewlint:2.0.0`

Install instructions and the authoritative release history are in the [README](README.md), [installation guide](docs/getting-started/installation.md), and [changelog](CHANGELOG.md).

## Milestone history

| Milestone | Focus | Status | Outcome |
|---|---|---|---|
| M0 | Static foundation | Complete | Plugin, built-in rules, reports, baselines, quality gates, custom-rule SPI |
| M1 | Static-analysis trust | Complete | Rule acceptance matrix, corpus review, scale/memory characterization, parser uncertainty contract |
| M2 | Semantic UI model | Complete | Internal semantic model with independent XML/Compose projections; Compose FF007 migration |
| M3 | Platform and variant intelligence | Complete | AGP variant tasks, merged-manifest context, variant-scoped source discovery, isolated baselines and aggregate gates |
| M4 | Risk-driven scenario planning | Complete | Deterministic bounded scenario selection; plans remain distinct from execution evidence |
| M5 | Opt-in runtime verification | Implementation merged; device acceptance environment-dependent | Local ADB adapter, explicit scenario drivers, install/launch/cleanup, opt-in Gradle tasks |
| M6 | Visual and hierarchy evidence | Implementation merged; device acceptance environment-dependent | Screenshots, UIAutomator hierarchy XML, deterministic pixel comparison, provenance and source/runtime correlation |
| M7 | CI and evidence packaging | Implementation merged; runtime runner validation environment-dependent | Static/emulator profiles, reusable runtime action, checksummed evidence packaging |
| M8 | Screenshot ecosystem import | Not merged | Paparazzi/Roborazzi import proposal was closed; no adapter support is claimed |
| M9 | Actionable report intelligence | Implemented and merged | Root-cause groups, evidence-aware configuration states, risk deltas, cross-format report integration, golden/structural validation and review record |
| **M10** | **Gradle production readiness** | **Complete; 2.0.0 published** | Task ownership and gate isolation, deterministic gate-input/result artifacts, report-only behavior, Gradle reliability, compatibility and rule-review evidence, release documentation |
| **M11** | **Gradle execution foundation** | **Merged — PR #87** | Provider-backed configuration, declared source inputs, explicit baseline ownership, deterministic gate artifacts, multi-project task execution and scale benchmark |
| **M12** | **Syntax-aware and resource-aware analysis** | **Merged — PR #88** | Compose source coordinates, XML source locations, secure dimension-resource indexing, semantic projection and adaptive API evidence |
| **M13** | **Developer workflow and diagnostics** | **Complete — PR #89 merged** | Kotlin/XML suppressions, auditable baselines, SARIF annotations, and optional Gradle Problems API integration |
| **M14** | **Runtime workflow and evidence diagnostics** | **Complete — PR #90 merged** | Kotlin scenario-driver DSL, structured checkpoints/assertions/logs, and actionable runtime evidence diagnostics |
| **M15** | **Distribution, benchmarks, and Maven Central readiness** | **Complete — PR #91 merged** | Local Maven staging, optional signing, artifact verification, and JDK 17/21 benchmark provenance; remote library publication remains separately gated |
| **M16** | **External consumer acceptance** | **Complete — PR #92 merged** | Published 2.0.0 plugin resolves from a clean Gradle user home; report-only consumer smoke and JSON/HTML/SARIF checks pass on JDK 17 and 21 |
| **M17** | **3.0 release-candidate acceptance** | **In progress — consolidated PR** | Hosted API 35 emulator acceptance, screenshot/hierarchy/source-correlation verification, release documentation and candidate gates |

Milestone completion refers to the documented scope. Environment-dependent emulator execution is not implied by merged implementation or a green static CI run.

## M14 — Runtime workflow and evidence diagnostics

**Complete — PR #90 merged.** M14 added a Kotlin scenario-driver factory and context helpers for checkpoints, assertions, and logs; machine-readable evidence diagnostics for visual captures and source/runtime correlation; and actionable per-scenario diagnostics for non-passing outcomes. The existing ScenarioDriver SPI, M4 plan ordering, runtime state semantics, and opt-in task boundary remain unchanged. Emulator-backed acceptance remains separate. See [M14 runtime workflow](docs/architecture/M14_RUNTIME_WORKFLOW.md).

## M15 — Distribution, benchmarks, and Maven Central readiness

**Complete — PR #91 merged.** M15 adds Maven publication metadata and local staging for reusable API/core/runtime/analyzer libraries, optional in-memory PGP signing, plugin validation, and reproducible analyzer/Gradle-scale benchmark evidence on JDK 17 and 21. It does not perform a remote Maven Central upload. See [M15 distribution and release readiness](docs/roadmap/M15_DISTRIBUTION_AND_RELEASE_READINESS.md).

## M16 — External consumer acceptance

**In progress — one consolidated implementation PR.** M16 adds a standalone consumer that resolves the published 2.0.0 plugin marker from the Gradle Plugin Portal using a fresh Gradle user home, runs report-only analysis, and validates JSON, HTML, and SARIF output on JDK 17 and 21. This generic consumer smoke test does not replace the AGP TestKit matrix or emulator-backed acceptance. See [M16 external consumer acceptance](docs/roadmap/M16_EXTERNAL_CONSUMER_ACCEPTANCE.md).

## M16 — External consumer acceptance

**Complete — PR #92 merged.** The published 2.0.0 plugin resolves from the Gradle Plugin Portal in a fresh Gradle user home and the standalone consumer runs report-only analysis. The JDK 17 and 21 jobs both passed and retained JSON, HTML, and SARIF report artifacts. This generic Gradle consumer does not replace Android variant or emulator acceptance.

## M17 — 3.0 release-candidate acceptance

**In progress.** M17 provisions an API 35 Google APIs emulator in hosted CI and validates the runtime smoke scenario, screenshot digest, UIAutomator hierarchy, source/runtime correlation, and cleanup evidence. It also aligns the roadmap and release documentation with the actual acceptance state. See [M17 release-candidate acceptance](docs/roadmap/M17_V3_RELEASE_CANDIDATE_ACCEPTANCE.md).

## M16 — External consumer acceptance

**Complete — PR #92 merged.** The published 2.0.0 plugin resolves from the Gradle Plugin Portal in a fresh Gradle user home and the standalone consumer runs report-only analysis. The JDK 17 and 21 jobs both passed and retained JSON, HTML, and SARIF report artifacts. This generic Gradle consumer does not replace Android variant or emulator acceptance.

## M17 — 3.0 release-candidate acceptance

**In progress.** M17 provisions an API 35 Google APIs emulator in hosted CI and validates the runtime smoke scenario, screenshot digest, UIAutomator hierarchy, source/runtime correlation, and cleanup evidence. It also aligns the roadmap and release documentation with the actual acceptance state. See [M17 release-candidate acceptance](docs/roadmap/M17_V3_RELEASE_CANDIDATE_ACCEPTANCE.md).

## What shipped in 2.0.0

### Gradle task and quality-gate architecture

- Analysis tasks own source discovery, rule execution, score calculation, baseline comparison, and report serialization.
- Analysis tasks emit deterministic, versioned quality-gate input artifacts.
- Dedicated project/variant gate tasks own policy evaluation.
- Aggregate Android gate evaluation consumes variant gate results and reports variant-qualified failures.
- `viewlintReport` generates reports without enforcing quality-gate policy.
- `viewlint` remains the convenient analysis-plus-gate lifecycle entry point.

### Production-readiness work

- Stronger task output ownership and variant isolation.
- Gradle TestKit coverage for report-only behavior, gate failures, configuration-cache reuse, multi-module execution, and UP-TO-DATE behavior.
- Android consumer compatibility checks for explicitly exercised AGP/Gradle/JDK combinations.
- FF001–FF011 acceptance fixtures and documented human rule/recommendation review.
- Deterministic JSON, HTML, and SARIF report goldens.
- Updated migration and release documentation.

See [2.0.0 release notes](docs/release/V2.0.0_RELEASE_NOTES.md), [M10 closeout contract](docs/roadmap/M10_CLOSEOUT_ACCEPTANCE_CONTRACT.md), and [migration guide](docs/release/M10_MIGRATION.md).

## Post-release priorities

The 3.0 engineering programme is now proceeding through M11–M16. M11–M15 are merged; M16 external consumer acceptance is in progress in one consolidated PR. These milestones are not part of the published 2.0.0 release until a future release is cut. The next work should improve confidence and adoption before expanding the feature surface. These are priorities, not committed release dates.

### P1 — 3.0 release-candidate acceptance

- [x] Resolve the published 2.0.0 plugin from a clean consumer on JDK 17 and 21 (M16).
- [ ] Run the API 35 hosted emulator smoke on the final M17 PR head.
- [ ] Verify install/launch, registered driver execution, result JSON, screenshot, hierarchy XML, source correlation, and cleanup evidence.
- [ ] Retain and inspect the runtime evidence artifact; skipped jobs remain skipped, never passed.
- [ ] Run the full JDK 17/21 static and AGP TestKit matrix on the exact release candidate.
- [ ] Review compatibility, migration, release notes, and changelog for 3.0.0.
- [ ] Verify a fresh external consumer against the exact 3.0.0 coordinate after publication.

Runtime verification remains optional and is not a prerequisite for ordinary static analysis.

### P2 — Developer experience and documentation

- [ ] Add a minimal end-to-end sample for Kotlin DSL and Groovy DSL.
- [ ] Improve report examples with realistic findings and clear confidence/evidence explanations.
- [ ] Add troubleshooting for common plugin-resolution, variant, baseline, and CI integration issues.
- [ ] Document custom-rule authoring and compatibility expectations with a maintained sample provider.

### P2 — Adoption and feedback

- [ ] Collect feedback from external Android teams using real application modules.
- [ ] Track reproducible false positives, false negatives, performance regressions, and compatibility issues.
- [ ] Add a lightweight issue template for rule-quality and consumer-integration reports.
- [ ] Prioritize fixes based on reproducibility and user impact, not rule-count growth.

## Deferred proposal: M8 screenshot ecosystem import

The earlier Paparazzi/Roborazzi import proposal was closed and no importer is implemented. It is deliberately not represented as complete in the 3.0 release candidate. Reopen it only with concrete consumer demand, versioned artifact fixtures for both ecosystems, provenance and baseline semantics, and a separate compatibility/maintenance plan. M6's native ADB screenshot and hierarchy evidence remains the supported visual workflow.

## Longer-term exploration

Future directions require separate design proposals and acceptance criteria; none should be represented as committed functionality until implemented and validated.

- **Ecosystem interoperability:** revisit Paparazzi/Roborazzi evidence import only after the M8 proposal is re-scoped and validated with real consumer fixtures.

## Compatibility and evidence boundaries

- Explicitly tested Android combinations are listed in [compatibility notes](docs/engineering/compatibility.md). Do not infer support for untested combinations.
- Static findings are heuristic signals, not proof of runtime defects.
- A selected scenario is a plan, not an executed test.
- Screenshot comparison is deterministic pixel comparison; it is not perceptual matching or accessibility validation.
- Runtime CI requires an explicitly configured emulator runner. A skipped emulator job is not evidence of success.
- The adaptive UI score is a prioritization aid, not a universal correctness metric.

## Contributing to the roadmap

Roadmap items are deliberately evidence-oriented. A proposal should include the user problem, scope, compatibility impact, test strategy, failure modes, and acceptance criteria. See [contributor onboarding](docs/CONTRIBUTOR_ONBOARDING.md) and [contribution guidelines](docs/contributing/contribution-guidelines.md).
