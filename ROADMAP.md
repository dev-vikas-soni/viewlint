# ViewLint Roadmap

> Product direction: Android UI Compatibility Verification for XML Views and Jetpack Compose. This roadmap distinguishes completed main-branch work from published release capabilities.

## Product goal

Identify adaptive-UI risks in Android source, explain which environments may be affected, and progressively validate those risks with runtime evidence. XML Views and Compose remain equal targets with independent frontends and shared reasoning where parity is demonstrated.

## Release boundary

The documented published release remains **1.1.1** until a newer version is tagged and published. Main has advanced through M1–M8 after that release. This roadmap describes main; do not assume every merged capability is present in plugin 1.1.1.

ViewLint main includes opt-in local runtime execution, visual evidence capture, CI profiles, and checksummed evidence packaging. These capabilities are not part of the published 1.1.1 release; emulator-backed validation remains a separate acceptance gate.

## Main-branch milestone status

| Milestone | Focus | Outcome | Status |
|---|---|---|---|
| M0 | Stable static foundation | Plugin, rules, reports, baselines, gates, custom-rule SPI | Complete |
| M1 | Static analysis trust | Rule acceptance matrix, external corpus review, scale/memory evidence, parser uncertainty contract | Complete |
| M2 | Semantic UI model | Versioned internal IR, independent XML/Compose projections, Compose FF007 migration, parity tests | Complete |
| M3 | Platform and variant intelligence | AGP variant tasks, merged-manifest context, variant-scoped source discovery, isolated baselines and aggregate gates | Complete |
| M4 | Scenario planning | Deterministic, risk-driven selection of bounded phone, tablet, foldable, split-screen/resizable, landscape, and font-scale scenarios | Complete |
| M5 | Runtime verification | Runtime contract, isolated runtime module, local emulator discovery, safe install/launch/cleanup, explicit scenario drivers, opt-in Gradle tasks and TestKit coverage | Implementation merged; emulator-backed acceptance pending |
| M6 | Visual and semantic comparison | Per-scenario screenshots, secure hierarchy evidence, deterministic pixel diffs, source/runtime correlation and Gradle reporting | Implementation merged; emulator-backed acceptance pending |
| M7 | CI and ecosystem integration | Explicit static/emulator CI profiles, reusable runtime action, checksummed evidence bundles and consumer extension points | Static CI and packaging checks passed; configured-emulator action acceptance pending |

Milestones are capability gates, not calendar commitments. Completion requires exit criteria and test evidence.

## M1 — Static analysis trust

**Complete for the documented scope.** M1 closed the rule acceptance matrix, pinned external corpus review, repeatable scale/process-memory characterization, and parser uncertainty contract. The curated corpus does not support production-wide precision/recall claims. See [M1 closeout audit](docs/engineering/M1_CLOSEOUT_AUDIT.md).

## M2 — Shared semantic UI model

**Complete.** M2 introduced internal schema v1 while retaining independent XML and Compose parsers. Both frontends project source spans, provenance, axis constraints, relationships, scroll context, adaptive evidence, raw facts, and explicit uncertainty. Compose FF007 consumes semantic nodes. Parity tests cover equivalent content-container roles and exact dimensions, unknown-dimension preservation, independent provenance, and source locations. The migration did not replace either parser or migrate every rule. See [semantic UI model contract](docs/architecture/SEMANTIC_UI_MODEL.md).

## M3 — Platform and variant intelligence

**Complete (M3-A through M3-I).** M3 introduced public AGP variant/artifact integration, per-variant merged manifests and platform context, source-manifest provenance, variant-scoped Kotlin/resource discovery, aggregate task wiring, compatibility fixtures, isolated variant baselines, and deterministic aggregate quality-gate failures. Java-only/non-Android projects retain their project-level path.

Explicitly tested Android pairs: AGP 8.7.3 + Gradle 8.9, and AGP 8.13.2 + Gradle 8.13. See [M3 variant context](docs/architecture/M3_VARIANT_CONTEXT.md) and [compatibility](docs/engineering/compatibility.md).

## M4 — Plan adaptive scenarios from risk

**Complete for the agreed M4 scope.** Main now provides a deterministic, bounded planner with explicit risk areas and a stable catalog of phone, tablet, foldable posture, split-screen/resizable-window, landscape, and font-scale scenarios. Risk severity drives greedy selection; tie-breaking is stable, duplicate IDs are rejected, selection reasons are retained, and unaddressed risks are reported when the budget is exhausted. See [M4 scenario planning](docs/architecture/M4_SCENARIO_PLANNING.md).

M4 deliberately did not redesign adaptive-profile or coverage semantics, Compose Preview discovery, screenshot-tool discovery, resource-qualifier resolution, or runtime execution. Those are separate capabilities and must not be inferred from scenario selection. A selected scenario is a plan, not evidence that it ran or passed.

## M5 — Opt-in runtime verification

**Implementation merged.** The runtime-neutral contract and tests live in `viewlint-runtime`, which depends on `viewlint-core` for M4 scenario input types. The static core does not depend on the runtime module. The local ADB adapter discovers ready local emulators and probes observed capabilities; install/launch/force-stop is explicit, with uninstall disabled unless opted in. Scenario execution consumes the selected M4 plan without invoking the planner again and loads only explicit `ScenarioDriver` service providers. The opt-in `viewlintRuntime` and `viewlintVerify` tasks are not wired into `check` or `assemble`. See [M5 runtime contract](docs/architecture/M5_RUNTIME_CONTRACT.md).

M5 remains incomplete until the full CI matrix passes and emulator-backed validation evidence is recorded (or the lack of emulator infrastructure is explicitly documented).

## M6 — Visual and semantic verification

**Implementation merged.** The runtime module defines evidence metadata, captures PNG screenshots and UIAutomator hierarchy XML after each executed scenario, compares PNGs with explicit per-channel and changed-pixel thresholds, securely parses hierarchy nodes, and exposes confidence-labelled source-anchor correlation. The opt-in runtime task writes per-scenario evidence under `build/reports/viewlint/runtime/<variant>/visual`; baseline PNGs are named `<scenarioId>.png` and configured through `viewlintRuntimeConfig.visualBaselineDirectory`. Capture is disabled by default. Set `captureVisualEvidence = true`, optionally configure `visualDiffAllowedChangedPixelRatio` (default 0.0), and provide a source-anchor JSON file through `sourceAnchorsFile`. See [M6 visual verification](docs/architecture/M6_VISUAL_VERIFICATION.md).

The comparator is pixel-based, not layout normalization: dimensions must match and no automatic resizing/alignment is performed. UIAutomator hierarchy is not a complete Compose semantics tree; missing attributes remain unknown. Source/runtime correlation requires explicit source anchors and reports confidence; it does not infer causal ownership. M6 remains incomplete until CI and developer-emulator validation pass.

## M7 — CI, reporting, and ecosystem

**Implementation merged.** The CI workflow defines static-only, selected-emulator, and full-verification profiles. A reusable composite action validates a selected adb target, invokes a consumer-configured Gradle runtime task, and uploads evidence. CI packages report checksums and metadata separately from static SARIF findings. Runtime execution remains opt-in and requires a configured self-hosted runner labelled `android-emulator`; see [M7 CI and ecosystem integration](docs/architecture/M7_CI_ECOSYSTEM_INTEGRATION.md). Hosted CI does not claim emulator validation. M7's static matrix and packaging/contract checks have passed. M7 remains incomplete until the reusable runtime action is exercised on a configured emulator runner.

| M8 | Screenshot ecosystem adapters | Explicit Paparazzi and Roborazzi evidence import, canonical baseline normalization, provenance and safe Gradle integration | Implementation and documentation complete; latest CI validation running |

Milestones are capability gates, not calendar commitments. Completion requires exit criteria and test evidence.

## M8 — Screenshot ecosystem adapters

**Implementation complete; CI acceptance pending.** M8 connects ViewLint's existing visual-comparison pipeline to screenshots produced by Paparazzi and Roborazzi without bundling or invoking those tools. The implementation includes a versioned manifest, explicit scenario-to-PNG mappings, producer adapters, canonical baseline normalization, provenance metadata, checksum and PNG validation, traversal/symlink protections, duplicate rejection, overwrite protection, and the opt-in `viewlintImportVisualBaselines` Gradle task. TestKit verifies explicit task invocation and non-wiring into normal build tasks. The implementation and documentation are on PR #70; the latest JDK 17/21 CI run is still validating the change. Do not treat M8 as fully accepted or merged until that run passes. See [M8 screenshot ecosystem adapters](docs/architecture/M8_SCREENSHOT_ECOSYSTEM_ADAPTERS.md).

## Architecture principles

1. Static first, runtime opt-in.
2. Views and Compose parity with separate source frontends.
3. Public Gradle/AGP contracts only.
4. Evidence before scores.
5. Unknown is not safe.
6. Risk-driven, bounded scenarios.
7. Reproducibility of tool, variant, environment, and artifacts.
8. Runtime dependencies remain modular.
9. No unsafe automatic UI crawling.
10. Platform behavior is versioned and traceable.

## Non-goals

- Building a hosted device farm as the core product.
- Claiming exhaustive coverage of every device/OEM skin.
- Replacing AndroidX UI tests, Espresso, Compose UI tests, Paparazzi, or Roborazzi.
- Treating screenshots alone as proof of accessibility or interaction correctness.
- Making emulator execution mandatory for every Gradle build.
- Publishing a universal adaptive-UI score without a defensible validation model.

For implementation details, see [target architecture](docs/roadmap/target-architecture.md) and the [documentation hub](docs/README.md).
