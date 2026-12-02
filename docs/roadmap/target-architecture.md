# Target architecture: from static analysis to runtime verification

This document describes the target architecture beyond the current main-branch implementation. M2's semantic model and M3's Android variant-aware Gradle integration are implemented; M4 risk-driven scenario planning is implemented; M5 runtime execution is the next capability gate. Runtime execution and visual comparison remain future work.

## Design constraint

Preserve a useful static-only path with no emulator requirement and no runtime dependency on Android SDK tooling. Runtime capabilities should be separate, opt-in modules and tasks.

## Current implementation boundary

Main includes separate XML/Compose parsers projecting into semantic UI model schema v1; Compose FF007 consuming semantic nodes; public AGP variant/artifact integration; per-variant merged-manifest and source-manifest provenance; variant-scoped source discovery; isolated baselines; and deterministic aggregate quality-gate reporting.

Main includes opt-in scenario execution, local ADB emulator control, screenshot and hierarchy capture, deterministic pixel comparison, and CI evidence packaging. M5/M6 still require emulator-backed acceptance; M7's runtime action requires a configured runner.

## Proposed pipeline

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
                                          Unified report model [M7]

## Proposed module boundaries

| Component | Responsibility | Dependency policy |
|---|---|---|
| Gradle plugin | Extension, task registration, variant wiring, task graph | Gradle APIs at boundary |
| API | Public custom-rule contracts and stable report contracts | Minimal JVM surface |
| Core | Rule orchestration, semantic model, risk model, evidence model | No AGP or Android SDK runtime dependency |
| XML frontend | XML parsing, resource graph, qualifier metadata | XML/JVM libraries only |
| Kotlin frontend | Kotlin/Compose source parsing and source mapping | Avoid compiler implementation leakage |
| Platform catalog | Versioned Android behavior conditions and references | Data-driven, independently tested |
| Scenario planner | Risk-to-environment mapping and bounded selection | Deterministic and explainable |
| Runtime core | Scenario execution contracts, result model, timeouts | No emulator implementation assumptions |
| Emulator adapter | ADB/emulator lifecycle, install, launch, capture | Runtime-only optional dependency |
| Screenshot adapters | Paparazzi/Roborazzi and other supported integrations | Separate optional adapters; M8 imports declared artifacts without depending on tool internals |
| Visual engine | Image normalization, alignment, region diffs | Runtime/report path only |
| Report | Static findings plus separate runtime evidence and artifact links | Static report remains usable alone |

These are logical boundaries; they do not all need to become Gradle subprojects immediately.

## Environment and scenario model

Represent an environment as independent dimensions rather than a device marketing name: API/target SDK, window width/height in dp, orientation, display features/posture, density, font scale, locale, layout direction, theme, and multi-window/resizable state.

Generate a bounded scenario set using rule-triggered risks and boundary values. Each scenario must carry the reason it was selected. Avoid a full Cartesian product. Preserve unknown values rather than silently substituting defaults.

## Evidence semantics

Keep static and runtime evidence distinct. A static finding can nominate a scenario; it cannot claim that scenario executed. A declared preview or detected screenshot-test dependency is discovery evidence, not execution evidence. Distinguish DECLARED, DISCOVERED, SELECTED, EXECUTED, PASSED, FAILED, SKIPPED, and UNSUPPORTED.

## Runtime execution contract

The runtime engine should depend on interfaces for device/emulator discovery, app artifact resolution, install/data policy, launch/scenario driver, screenshot/log/hierarchy capture, timeout, cancellation, cleanup, and result persistence.

The first adapter should support a developer-controlled local Android Emulator through documented command-line/ADB interfaces. Deeper interaction should use developer-authored scenario drivers or public AndroidX testing APIs. Do not infer arbitrary safe navigation from the UI tree.

## Visual comparison contract

Visual comparison must be reproducible and environment-specific: normalize image dimensions/scale, model volatile system chrome and dynamic regions, align images, store thresholds/masks/baseline keys/tool versions, and report changed regions with artifact links. A screenshot diff alone cannot establish semantic correctness, accessibility, or interaction behavior.

## Gradle task experience

Keep static tasks stable. Add explicit tasks only when runtime implementation exists, for example `viewlintRuntime` and `viewlintVerify`. Runtime execution must never be wired implicitly into assemble. If later wired into check, it must require explicit opt-in and clear configuration.

## Architecture acceptance tests

Require model/rule unit tests, positive/negative/boundary fixtures, TestKit consumer tests, configuration-cache tests, cross-version Gradle/AGP tests, pinned-emulator integration tests, screenshot reproducibility tests, and failure-path tests for missing SDK/emulator, install/launch failure, timeout, and cleanup.

See [the product roadmap](../../ROADMAP.md) for milestone ordering and exit criteria.
