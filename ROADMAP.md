# ViewLint Roadmap

> **Product direction:** Android UI Compatibility Verification for XML Views and Jetpack Compose.
>
> This roadmap describes intended product direction, not a promise that every item is scheduled or already implemented. Shipped capabilities are listed separately from prototypes and planned work.

## Product goal

Help Android teams identify adaptive-UI risks early, understand which environments may be affected, and progressively validate those risks with real rendering evidence—without turning ViewLint into a heavyweight device-farm platform.

ViewLint will grow along two complementary tracks:

1. **Static analysis:** understand source, resources, manifests, platform rules, and likely compatibility risks.
2. **Runtime verification:** execute selected app scenarios under controlled window/device environments and collect observable evidence.

XML Views and Jetpack Compose are equal first-class targets. Neither pipeline should become a second-class compatibility path.

## Current release: 1.1.1

**Shipped and documented**

- Gradle plugin for static source analysis.
- Manifest rules FF001, FF002, FF011.
- XML layout rules FF003–FF006.
- Compose source rules FF007–FF010.
- Source locations, evidence, confidence, remediation, prioritization, baselines, quality gates.
- Console, JSON, HTML, and SARIF 2.1.0 reports.
- Public custom-rule SPI.
- TestKit coverage for Android-like projects, Java-only projects, multi-module builds, custom rules, and configuration-cache reuse.

**Current boundary:** 1.1.1 does not launch emulators, install APKs, execute UI scenarios, inspect runtime hierarchies, capture screenshots, or compare rendered output. Static findings are risk signals—not runtime failures.

## Existing groundwork (not yet an end-to-end feature)

The repository contains early validation-domain types and utilities:

- Adaptive test profiles for phone, tablet, foldable, landscape, split-screen, and resizable-window scenarios.
- Validation evidence and a profile coverage aggregation model.
- Source-level Compose Preview inspection.
- Heuristic detection of Paparazzi and Roborazzi references.
- Quality-gate code that can consume a validation coverage report.

These pieces are **internal groundwork only**. They are not currently connected to the viewlint task as a complete validation workflow. A declared preview or detected screenshot dependency must never be reported as a test that actually executed or passed. The current profile coverage model also needs semantic review before it can become a user-facing coverage metric.

## Roadmap at a glance

| Milestone | Focus | Outcome | Status |
|---|---|---|---|
| M0 | 1.1.1 stable foundation | Reliable static Gradle plugin and documented boundaries | Shipped |
| M1 | Static analysis trust | Better parser correctness, false-positive controls, rule evidence, regression corpus | In progress |
| M2 | Semantic UI model | Shared normalized representation for XML and Compose | Planned |
| M3 | Platform and variant intelligence | Variant-aware manifests/resources and explicit environment conditions | Planned |
| M4 | Scenario planning | Risk-driven adaptive test matrix and preview/screenshot evidence discovery | Planned |
| M5 | Runtime verification | Opt-in emulator execution, installation, launch, scenario execution, observations | Planned |
| M6 | Visual and semantic comparison | Screenshot/layout evidence, stable diffs, issue-to-source correlation | Planned |
| M7 | CI and ecosystem integration | Scalable CI workflow, adapters, reproducible artifacts and extension points | Planned |

Milestones are capability gates, not calendar commitments. A milestone is complete only when its exit criteria and test evidence are met.

## M1 — Make static findings trustworthy

**Goal:** increase correctness before expanding the number of rules.

**Current closeout state:** In progress. See [the M1 closeout audit](docs/engineering/M1_CLOSEOUT_AUDIT.md) for merged work, evidence gaps, and the exact completion gate. Historical cross-project and performance reports are not current M1 evidence.

Work:
- Replace brittle text matching with structured parsing where it materially improves correctness.
- Improve Kotlin/Compose parsing and explicitly report unsupported syntax or unresolved constructs.
- Improve XML namespace, dimension, parent/child, resource-reference, and qualifier handling.
- Analyze manifest declarations with clearer source provenance and inheritance/override semantics.
- Add rule-level positive, negative, boundary, and adversarial fixtures.
- Build a curated cross-project corpus with pinned revisions and reviewed expected findings.
- Track false positives, false negatives, and unknowns separately; do not publish fixture-only accuracy as production accuracy.
- Make finding evidence explain the exact source condition and platform assumption.

Exit criteria:
- Every built-in rule has a documented detection contract and limitations.
- Every rule has positive, negative, and boundary tests.
- Regression tests cover known false positives and previously missed patterns.
- Unsupported or unresolved constructs are represented as uncertainty rather than silently treated as safe.
- Performance and memory baselines are measured on repeatable project fixtures.

## M2 — Normalize XML and Compose into a shared semantic model

**Goal:** let rules reason about UI structure rather than independently guessing from raw source.

Work:
- Define a stable internal UI intermediate representation (IR) for nodes, parent/child relationships, axis constraints, scroll context, component role, adaptive evidence, source spans, and confidence.
- Build separate frontends: XML parser/resource model and Kotlin/Compose parser.
- Preserve source-specific details instead of forcing both systems into a lossy common abstraction.
- Add cross-node reasoning for fixed constraints inside scrolling containers, nested layouts, reusable composables, and parent-provided adaptive state.
- Keep the IR internal until it has demonstrated stability; do not prematurely expose it as public SPI.

Exit criteria:
- XML and Compose produce comparable semantic facts for equivalent layout concepts.
- Rules consume the IR instead of duplicating parser logic.
- Source spans map findings back to exact files and lines.
- IR snapshots and fixtures make semantic regressions reviewable.

## M3 — Understand the actual Android build and platform context

**Goal:** stop treating a repository as one undifferentiated source tree when the build has variants and merged resources.

Work:
- Integrate through public AGP APIs and variant/artifact APIs where available.
- Resolve per-variant target SDK, compile SDK, manifest, and relevant resource artifacts.
- Model manifest merger results and distinguish source declarations from effective declarations.
- Add a versioned platform behavior catalog: API level, target SDK, display/window conditions, exemptions, compatibility changes, and source references.
- Represent unknown metadata explicitly; never invent a target SDK or assume every variant is identical.
- Add regression tests across supported AGP/Gradle combinations before declaring compatibility.

Exit criteria:
- Findings identify the variant and source/effective artifact they apply to.
- Platform behavior rules are data-driven, testable, and traceable to official platform documentation.
- No dependence on AGP internal classes, reflection, or guessed task names.
- Existing Java-only and non-Android Gradle plugin application remains supported where intended.

## M4 — Plan adaptive scenarios from risk

**Goal:** translate static findings into a small, explainable set of environments worth validating.

Environment dimensions:
- Available window width and height in dp—not just device model.
- Orientation and multi-window/resizable state.
- Fold posture and display features where available.
- API level and target-SDK behavior.
- Density, font scale, locale, layout direction, theme, and system UI where relevant.

Work:
- Refine the existing adaptive profile prototypes into a versioned environment model.
- Generate scenarios from rule impact and boundary conditions, not a full Cartesian product.
- Prioritize compact, medium, and expanded windows; portrait/landscape; foldable posture; split-screen; large font scale; and API-specific behavior as applicable.
- Support explicit user-defined profiles and deterministic scenario selection.
- Distinguish a profile being configured, discovered, executed, passed, failed, skipped, or unsupported.

Exit criteria:
- Every generated scenario has a reason and traceable triggering risk.
- Scenario selection is deterministic and bounded.
- Coverage denominators include only scenarios that were actually eligible and selected.
- A declared preview is not counted as executed validation.

## M5 — Add opt-in runtime verification

**Goal:** execute a consumer app on a developer-controlled Android Emulator and collect reproducible evidence.

Work:
- Add a separate runtime module/adapter so static analysis remains lightweight.
- Provide explicit Gradle tasks such as viewlintRuntime and viewlintVerify; do not silently start emulators from check or assemble.
- Discover configured SDK/emulator tooling and report actionable setup errors.
- Start/stop or attach to a selected emulator, install the selected variant APK, launch a configured app/activity, and collect logs/screenshots.
- Define a scenario contract for navigation/setup actions. Prefer user-authored test hooks or existing UI tests over unsafe automatic tapping/crawling.
- Capture crashes, launch failures, timeouts, missing activities, and incomplete runs as distinct outcomes.
- Support instrumented execution through public AndroidX test APIs as an optional adapter; keep generic emulator observation available for projects without custom instrumentation.

Exit criteria:
- Runtime tasks are opt-in and isolated from static task dependencies.
- Runs are reproducible and record emulator image, API, resolution, density, window state, app variant, and scenario configuration.
- Timeouts, cleanup, emulator contention, and partial failures are handled.
- No app data is wiped or destructive action performed without explicit configuration.
- Runtime results are never inferred from static findings.

## M6 — Visual and semantic verification

**Goal:** identify observable UI regressions and connect them to the risks found in source.

Work:
- Start with interoperability adapters for established screenshot testing tools such as Paparazzi and Roborazzi where their public APIs and output formats permit.
- Add deterministic screenshot capture and normalization for ViewLint-managed emulator runs.
- Compare stable content regions while accounting for system bars, status/navigation chrome, animations, clocks, and other dynamic regions.
- Add image alignment, changed-region extraction, thresholds, and baseline management.
- Where available, collect accessibility/UI hierarchy information to detect clipping, off-screen content, and missing semantics.
- Correlate static finding → affected environment → executed scenario → screenshot/hierarchy evidence.
- Keep raw evidence and comparison metadata available for review.

Exit criteria:
- Baselines are deterministic and environment-specific.
- Diffs distinguish app-content changes from expected device/system variation.
- Every reported visual issue includes a reproducible artifact and comparison settings.
- Static predictions and runtime-confirmed observations remain separate but cross-linked.

## M7 — CI, reporting, and ecosystem

**Goal:** make the combined workflow practical for real Android teams.

Work:
- Add a unified report schema for static findings, scenarios, runtime outcomes, and visual evidence.
- Keep SARIF focused on source-addressable static findings; attach runtime evidence through links/artifacts or a separate machine-readable report.
- Add CI modes for static-only, selected emulator scenarios, and full verification.
- Support caching of immutable analysis artifacts and careful isolation of device-dependent outputs.
- Add a plugin adapter model for emulator providers and screenshot frameworks without forcing those dependencies on all users.
- Document supported environments, limitations, cost, and reproducibility.

Exit criteria:
- Static-only CI remains fast and dependency-light.
- Runtime CI is explicitly configured and bounded.
- Reports can be compared across commits without conflating environment changes with code regressions.
- Each integration has an independently testable adapter contract.

## Architecture principles

1. **Static first, runtime opt-in.** A normal ./gradlew viewlint must not require an Android SDK or emulator.
2. **Views and Compose parity.** Shared concepts, separate source frontends, equivalent rule quality.
3. **Public Gradle/AGP contracts.** Avoid internal AGP APIs, reflection, and lifecycle hacks.
4. **Evidence before scores.** Prefer explainable findings and measured coverage over a single opaque 0–100 quality score.
5. **Unknown is not safe.** Unresolved platform/build/source information must remain visible.
6. **Risk-driven scenarios.** Avoid testing every combination of every device dimension.
7. **Reproducibility.** Record tool versions, variant, environment, scenario, and artifacts.
8. **Modular dependencies.** Emulator, screenshot, and instrumentation integrations must not inflate the static plugin runtime.
9. **No unsafe crawling.** App interaction is configured by the developer; never automatically trigger payments, deletion, or other destructive flows.
10. **Compatibility is versioned.** Platform behavior and rule semantics need tests and traceable sources.

## Non-goals

- Building a hosted device farm as the core product.
- Claiming exhaustive coverage of every Android device or OEM skin.
- Replacing AndroidX UI tests, Espresso, Compose UI tests, Paparazzi, or Roborazzi.
- Treating screenshots alone as proof of accessibility or interaction correctness.
- Making runtime emulator execution mandatory for every Gradle build.
- Publishing a universal adaptive-UI score without a defensible validation model.

## How to contribute

Choose a milestone-sized issue and include:
- User problem and affected Android environment.
- Proposed behavior and why existing Android tooling is insufficient.
- XML and Compose impact, or a clear explanation if only one applies.
- Test fixtures and expected evidence.
- Performance and Gradle compatibility implications.
- Known limitations and a measurable acceptance criterion.

For implementation details, see [the target architecture](docs/roadmap/target-architecture.md). For shipped behavior, see the [current documentation](docs/README.md).
