# Target architecture: static analysis, scenario planning, and runtime verification

This document describes the current main-branch architecture and the remaining acceptance work. M2 semantic modeling, M3 variant-aware analysis, M4 risk-driven scenario planning, and the M5–M7 runtime/visual/CI implementation are merged. M5/M6 emulator acceptance and M7 runtime-action validation remain outstanding. M8 screenshot-ecosystem import was not merged.

## Design constraints

Preserve a useful static-only path with no emulator requirement. Keep runtime capabilities in a separate opt-in module. Static tasks must remain usable without an APK, emulator, or scenario driver. Runtime tasks must never be attached implicitly to assemble or check.

## Current implementation boundary

Main includes:
- Independent XML and Compose parsers projecting into semantic UI model schema v1; Compose FF007 consumes semantic nodes.
- Public AGP variant/artifact integration, per-variant merged-manifest and source-manifest provenance, variant-scoped source discovery, isolated baselines, and deterministic aggregate quality-gate reporting.
- M4 deterministic, bounded risk-driven scenario planning with selection reasons.
- A separate viewlint-runtime module with runtime-neutral contracts, local ADB emulator inspection, APK install/launch/cleanup, explicit scenario-driver execution, screenshot and UIAutomator hierarchy capture, pixel comparison, and optional source/runtime correlation.
- Opt-in Gradle runtime tasks and M7 CI profiles/evidence packaging.

The published 1.1.1 plugin artifact does not automatically include capabilities merged to main after that release.

## Implemented pipeline

    Gradle plugin
        |
    Build and variant context                 [implemented]
        |
    Source discovery and artifact inputs      [implemented for AGP variants]
        |
        +--> Manifest frontend --------+
        +--> XML frontend --------------+--> Semantic UI model [implemented]
        +--> Kotlin/Compose frontend --+          |
                                                 v
                                          Static rule engine
                                                 |
                                          Static findings
                                                 |
                                          Risk and scenario planner [M4]
                                                 |
                                          Selected environment profiles
                                                 |
                                          Optional runtime adapter [M5]
                                                 |
                                          Execution evidence
                                                 |
                                  Optional visual/hierarchy analysis [M6]
                                                 |
                                          CI evidence packaging [M7]

## Module boundaries

| Component | Responsibility | Dependency policy |
|---|---|---|
| Gradle plugin | Extension, task registration, variant wiring, task graph | Gradle APIs at boundary |
| API | Public custom-rule contracts and stable finding/report contracts | Minimal JVM surface |
| Core | Static rule orchestration, semantic model, risk model, scenario plan types | No AGP or Android SDK runtime dependency |
| Analyzer | Manifest, XML, Kotlin/Compose source parsing and rule evaluation | Source-analysis dependencies only |
| Runtime core/adapters | Execution contract, ADB emulator lifecycle, scenario drivers, evidence collection | Isolated in viewlint-runtime; core does not depend on runtime |
| Report/CI | Static reports, runtime results, artifact links, checksums | Static and runtime evidence remain distinct |

These responsibilities are represented by the current Gradle modules; they are not a claim that every conceptual frontend has its own subproject.

## Environment and scenario model

Represent an environment as independent dimensions rather than a device marketing name: API/target SDK, window width/height in dp, orientation, display features/posture, density, font scale, locale, layout direction, theme, and multi-window/resizable state.

M4 produces a bounded scenario set using rule-triggered risks and boundary values. Each selected scenario carries its reason. The planner avoids a full Cartesian product and preserves unknown values rather than silently substituting defaults. Selection is not execution evidence.

## Evidence semantics

Keep static and runtime evidence distinct. A static finding can nominate a scenario; it cannot claim that scenario executed. A selected scenario is not a pass. Runtime outcomes distinguish passed, failed, skipped, timed out, cancelled, and unsupported states. A screenshot is an artifact, not proof of semantic correctness, accessibility, or interaction behavior.

## Runtime execution contract

The runtime engine uses interfaces for target discovery/inspection, app artifact resolution, install/data policy, launch, scenario drivers, timeout, cancellation, cleanup, and result persistence. The local adapter uses documented ADB commands. Deeper interaction is developer-authored through explicit ScenarioDriver providers; the product does not infer arbitrary safe navigation from a UI tree.

## Visual comparison contract

The current comparator is deterministic pixel comparison. It requires matching image dimensions, uses an explicit per-channel threshold and allowed changed-pixel ratio, and does not resize or align images. Hierarchy parsing disables DTD/external entity processing and records available UIAutomator attributes. Missing hierarchy attributes remain unknown. Source/runtime correlation requires explicit source anchors and reports confidence; it does not infer causal ownership.

## Gradle task experience

Static tasks remain stable and emulator-free. Runtime tasks are explicit: viewlintRuntime, viewlintRuntime followed by the Android variant name (for example, viewlintRuntimeDebug), and viewlintVerify. Runtime execution is not wired implicitly into check or assemble. The consumer configures a selected M4 plan, APK/application ID, emulator serial, and scenario-driver provider. Visual capture is disabled by default.

## Acceptance status

- M5 implementation is merged. A developer-controlled emulator run is still required to validate discovery, install, launch, driver execution, result reporting, and cleanup.
- M6 implementation is merged. A developer-controlled emulator run is still required to validate real screenshot/hierarchy capture and baseline comparison.
- M7 implementation is merged. Static workflow and packaging validation do not prove the runtime action has been exercised on a configured self-hosted emulator runner.
- M8 Paparazzi/Roborazzi import was proposed on a closed, unmerged PR and is not current functionality.

See the [product roadmap](../../ROADMAP.md) for milestone status and the detailed [M5](../architecture/M5_RUNTIME_CONTRACT.md), [M6](../architecture/M6_VISUAL_VERIFICATION.md), and [M7](../architecture/M7_CI_ECOSYSTEM_INTEGRATION.md) contracts.
