# ViewLint Roadmap

> Product direction: Android UI compatibility analysis for XML Views and Jetpack Compose. This roadmap distinguishes merged main-branch implementation, validation acceptance, and published release capabilities.

## Product goal

Identify adaptive-UI risks in Android source, explain which environments may be affected, and progressively validate selected risks with runtime evidence. XML Views and Compose remain independent source frontends, with shared reasoning only where parity is demonstrated.

## Release boundary

The documented published plugin release is **1.1.1**. Main contains merged development beyond that artifact. Runtime, visual verification, and CI integration described below are main-branch capabilities and must not be assumed to exist in the published 1.1.1 plugin.

M5, M6, and M7 implementation changes are merged. Their remaining acceptance work is explicitly called out below. M8 screenshot-ecosystem import work was developed on PR #70, then closed without merging; it is not part of main and must not be described as supported functionality.

## Main-branch milestone status

| Milestone | Focus | Main-branch implementation | Remaining validation / status |
|---|---|---|---|
| M0 | Static foundation | Plugin, rules, reports, baselines, quality gates, custom-rule SPI | Complete for shipped static scope |
| M1 | Static analysis trust | Rule acceptance matrix, external corpus review, scale/memory evidence, parser uncertainty contract | Complete for agreed M1 scope; fixture/corpus results are not production-wide accuracy claims |
| M2 | Semantic UI model | Versioned internal IR, independent XML/Compose projections, Compose FF007 migration, parity tests | Complete for agreed M2 scope |
| M3 | Platform and variant intelligence | AGP variant tasks, merged-manifest context, variant-scoped source discovery, isolated baselines and aggregate gates | Complete for agreed M3 scope |
| M4 | Risk-driven scenario planning | Deterministic bounded selection of phone, tablet, foldable, split-screen/resizable, landscape, and font-scale scenarios | Complete for agreed M4 scope; selection is a plan, not execution evidence |
| M5 | Runtime verification | Runtime contract/module, local ADB emulator adapter, install/launch/cleanup, explicit scenario drivers, opt-in Gradle tasks and TestKit coverage | Implementation merged; developer-controlled emulator validation remains pending |
| M6 | Visual and hierarchy evidence | Per-scenario screenshots, UIAutomator hierarchy XML, deterministic pixel comparison, source/runtime correlation, Gradle reporting | Implementation merged; developer-controlled emulator capture and comparison validation remains pending |
| M7 | CI and evidence packaging | Static/emulator CI profiles, reusable runtime action, checksummed evidence packaging and consumer extension points | Implementation merged; static workflow/packaging validation is distinct from runtime-action execution on a configured self-hosted emulator runner, which remains pending |
| M8 | Screenshot ecosystem import | Paparazzi/Roborazzi manifest-driven baseline import was proposed on PR #70 | Closed without merge; not implemented on main |

Milestones are capability and evidence gates, not calendar commitments. “Implementation merged” does not mean every environment-specific acceptance test has passed.

## M1 — Static analysis trust

**Complete for the agreed scope.** M1 established a rule acceptance matrix, pinned corpus review, repeatable scale/process-memory characterization, and parser uncertainty contract. Curated fixtures and external corpus samples do not support universal production precision/recall claims. See [M1 closeout audit](docs/engineering/M1_CLOSEOUT_AUDIT.md) and [static-analysis reliability](docs/engineering/STATIC_ANALYSIS_RELIABILITY.md).

## M2 — Shared semantic UI model

**Complete for the agreed scope.** M2 introduced internal schema v1 while retaining independent XML and Compose parsers. Both frontends project source spans, provenance, axis constraints, relationships, scroll context, adaptive evidence, raw facts, and explicit uncertainty. Compose FF007 consumes semantic nodes. The migration did not replace either parser or migrate every rule. See [semantic UI model contract](docs/architecture/SEMANTIC_UI_MODEL.md).

## M3 — Platform and variant intelligence

**Complete for the agreed scope (M3-A through M3-I).** M3 introduced public AGP variant/artifact integration, per-variant merged manifests and platform context, source-manifest provenance, variant-scoped Kotlin/resource discovery, aggregate task wiring, compatibility fixtures, isolated variant baselines, and deterministic aggregate quality-gate failures. Java-only/non-Android projects retain their project-level path.

Explicitly tested Android pairs: AGP 8.7.3 + Gradle 8.9, and AGP 8.13.2 + Gradle 8.13. See [M3 variant context](docs/architecture/M3_VARIANT_CONTEXT.md) and [compatibility](docs/engineering/compatibility.md).

## M4 — Plan adaptive scenarios from risk

**Complete for the agreed M4 scope.** The planner produces a deterministic, bounded selection from a stable scenario catalog. Risk severity drives selection; tie-breaking is stable, duplicate IDs are rejected, selection reasons are retained, and unaddressed risks are reported when the budget is exhausted. See [M4 scenario planning](docs/architecture/M4_SCENARIO_PLANNING.md).

A selected scenario is a plan only: it is not evidence that it ran or passed. M4 does not imply automatic Preview discovery, screenshot-tool discovery, resource-qualifier resolution, or runtime execution.

## M5 — Opt-in runtime verification

**Implementation merged; emulator acceptance pending.** The viewlint-runtime module owns runtime contracts and adapters and depends on viewlint-core only for M4 scenario input types. The static core does not depend on the runtime module. The local ADB adapter discovers/inspects local emulators; install/launch/force-stop is explicit, with uninstall disabled unless opted in. Scenario execution consumes the selected M4 plan without invoking the planner again and loads only explicit ScenarioDriver service providers.

The opt-in viewlintRuntime, viewlintRuntime followed by the Android variant name (for example, viewlintRuntimeDebug), and viewlintVerify tasks are not wired into check or assemble. M5 is not fully accepted until a developer-controlled emulator run validates discovery, install, launch, driver execution, result reporting, and cleanup. See [M5 runtime contract](docs/architecture/M5_RUNTIME_CONTRACT.md).

## M6 — Visual and hierarchy evidence

**Implementation merged; emulator acceptance pending.** When viewlintRuntimeConfig.captureVisualEvidence is enabled, the runtime task captures a PNG screenshot and UIAutomator hierarchy XML for executed scenarios. It records screenshot digests and scenario/variant/device provenance, supports configured PNG baselines and deterministic pixel comparison, and can correlate explicit static source anchors with hierarchy nodes.

Capture is disabled by default. The comparator requires matching image dimensions and does not resize or align images. UIAutomator hierarchy is not a complete Compose semantics tree. A missing baseline is reported as missing, not as a passing comparison. M6 still requires a developer-controlled emulator run that produces and validates real evidence. See [M6 visual verification](docs/architecture/M6_VISUAL_VERIFICATION.md).

## M7 — CI, reporting, and ecosystem

**Implementation merged; runtime-action validation pending.** The workflow defines static-only, selected-emulator, and full-verification profiles. A reusable composite action validates an explicitly selected ADB target, invokes a consumer-configured Gradle runtime task, and uploads evidence. Static findings, test outputs, runtime evidence, and evidence checksums remain separate artifacts.

The runtime profile requires a configured self-hosted runner labelled android-emulator; the action does not provision system images or boot a device farm. Static CI and packaging checks do not prove that the runtime action has been exercised on a real emulator. See [M7 CI and ecosystem integration](docs/architecture/M7_CI_ECOSYSTEM_INTEGRATION.md).

## M9 — Actionable report intelligence

**Implementation merged in [PR #75](https://github.com/dev-vikas-soni/viewlint/pull/75).** The deterministic insight catalog, cross-finding root-cause groups, explicit configuration evidence states (potential/planned/selected/executed/passed/failed/skipped), optional before/after severity-weighted risk deltas, and cross-format report integration are on main. Grouping is additive and never suppresses individual findings; missing execution evidence remains potential rather than passed.

The new comparison and inference contracts are wired into HTML/JSON/SARIF report-level sections by ReportIntelligenceBuilder. Explicit scenario evidence controls configuration states; missing evidence remains POTENTIAL. Baseline risk deltas require an explicitly supplied prior finding set. Cross-format deterministic integration tests are present. Whole-output golden digests and JSON/SARIF structural compatibility checks are being added in the M9 acceptance follow-up. A source-level recommendation review is documented separately; independent human review remains a required acceptance activity and automated checks do not constitute reviewer sign-off. See [M9 actionable report intelligence](docs/roadmap/M9_ACTIONABLE_REPORT_INTELLIGENCE.md) and [M9 human review matrix](docs/engineering/M9_HUMAN_REVIEW_MATRIX.md).

## M10 — Gradle production readiness

**In progress on the M10 implementation branch.** M10 hardens task ownership and task graph behavior, Gradle reliability, AGP compatibility, FF001–FF011 rule trust, emulator-backed runtime acceptance, and release engineering. The acceptance checklist and evidence boundaries are tracked in [M10 production readiness](docs/roadmap/M10_GRADLE_PRODUCTION_READINESS.md). No publication, version change, tag, or GitHub release is part of this milestone implementation.

The initial task-architecture slice introduces a single project analysis owner, report-only lifecycle behavior, a separate gate-enforcement entry point, per-variant output ownership, narrower AGP-selected inputs, and deterministic custom-rule classloader closure. Full policy evaluation still needs to move behind the dedicated gate task; M10-A is not complete until that refactor and final task-graph tests are accepted.

## M8 — Screenshot ecosystem adapters

**Not merged.** PR #70 proposed explicit manifest-driven import of Paparazzi/Roborazzi PNG baselines. It was closed without merge after repeated CI fixture failures. No M8 adapter support is claimed on main. Revisit only after the PR's fixture and CI issues are independently resolved and a new change is proposed.

## Architecture principles

1. Static analysis remains useful without an emulator.
2. Runtime verification is opt-in and isolated from the static core.
3. Views and Compose use separate source frontends.
4. Public Gradle/AGP contracts only.
5. Evidence types remain distinct; unknown is not safe.
6. Scenario selection is risk-driven and bounded.
7. Tool, variant, environment, and artifact provenance are reproducible.
8. No unsafe automatic UI crawling.
9. Platform behavior is versioned and traceable.
10. Claims of completion follow observed test evidence, not implementation intent.

## Non-goals

- Building a hosted device farm as the core product.
- Claiming exhaustive coverage of every device/OEM skin.
- Replacing AndroidX UI tests, Espresso, Compose UI tests, Paparazzi, or Roborazzi.
- Treating screenshots alone as proof of accessibility or interaction correctness.
- Making emulator execution mandatory for every Gradle build.
- Publishing a universal adaptive-UI score without a defensible validation model.

For implementation details, see [target architecture](docs/roadmap/target-architecture.md) and the [documentation hub](docs/README.md).
