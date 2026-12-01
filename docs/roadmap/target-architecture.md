# Target architecture: from static analysis to runtime verification

This document describes a proposed architecture for future ViewLint milestones. It is not a description of the 1.1.1 implementation.

## Design constraint

The existing product is a lightweight Kotlin/JVM Gradle plugin. The architecture must preserve a useful static-only path with no emulator requirement and no runtime dependency on Android SDK tooling. Runtime capabilities should be separate, opt-in modules and tasks.

## Proposed pipeline

    Gradle plugin
        |
    Build and variant context
        |
    Source discovery and artifact inputs
        |
        +--> Manifest frontend --------+
        +--> XML resource frontend ----+--> Normalized semantic model
        +--> Kotlin/Compose frontend -+          |
                                                 v
                                          Static rule engine
                                                 |
                                          Static findings
                                                 |
                                          Risk and scenario planner
                                                 |
                                          Selected environment profiles
                                                 |
                                          Optional runtime adapter
                                                 |
                                          Execution evidence
                                                 |
                                  Optional visual/hierarchy analysis
                                                 |
                                          Unified report model

The first implementation milestone should not attempt to build all boxes. It should stabilize the source model and static evidence contract before introducing execution.

## Proposed modules and boundaries

| Component | Responsibility | Dependency policy |
|---|---|---|
| Gradle plugin | Extension, task registration, variant wiring, task graph | Gradle APIs only at boundary |
| API | Public custom-rule contracts and stable report contracts | Minimal JVM surface |
| Core | Rule orchestration, semantic model, risk model, evidence model | No AGP or Android SDK runtime dependency |
| XML frontend | XML parsing, resource graph, qualifier metadata | XML/JVM libraries only |
| Kotlin frontend | Kotlin/Compose source parsing and source mapping | Avoid compiler implementation leakage |
| Platform catalog | Versioned Android behavior conditions and references | Data-driven, independently tested |
| Runtime core | Scenario execution contracts, result model, timeouts | No emulator implementation assumptions |
| Emulator adapter | ADB/emulator lifecycle, install, launch, capture | Runtime-only optional dependency |
| Screenshot adapters | Paparazzi/Roborazzi and other supported integrations | Separate optional adapters |
| Visual engine | Image normalization, alignment, region diffs | Runtime/report path only |
| Report | Static findings plus separate runtime evidence and artifact links | Static report remains usable alone |

These are logical boundaries. They do not all need to become Gradle subprojects immediately. Split modules when dependency isolation or independent testing justifies the cost.

## Normalized semantic UI model

Use an internal IR to share reasoning across XML and Compose without pretending their source semantics are identical.

A node should carry:
- Stable internal node key and source span.
- Source kind (XML, Kotlin/Compose, merged resource, runtime observation).
- Parent/child relationships where known.
- Width and height constraint facts (fixed, required, bounded, fill, wrap, weighted, unknown).
- Scroll/viewport context.
- Component role with confidence and evidence.
- Adaptive evidence and its provenance.
- Variant/resource qualifier provenance.

Do not store only inferred labels. Preserve raw facts and inference provenance so rules can explain why they matched. Unknown or unresolved values must remain explicit.

### XML frontend

- Use namespace-aware XML parsing.
- Preserve resource directory and qualifier information.
- Build a resource graph for layout references and includes.
- In later variant-aware work, consume AGP artifact outputs rather than reimplementing manifest merging or AAPT2 resolution.
- Test qualifier and resource selection assumptions against Android tooling.

### Kotlin/Compose frontend

- Begin with a well-tested structured source parser and source spans.
- Add symbol-aware analysis only where the accuracy gain justifies compiler/Analysis API compatibility costs.
- Model modifier order and nested scopes; do not reduce a modifier chain to an unordered set.
- Recognize parent-provided adaptive state and reusable layout APIs.
- Treat previews as declared design-time configurations, not proof of executed UI behavior.
- Avoid private Compose runtime internals.

## Finding and evidence model

Keep static and runtime evidence distinct.

A static finding should identify:
- Rule ID and rule version.
- Source file/span and variant (when known).
- Matched facts and platform assumptions.
- Severity, confidence, and remediation.
- Affected environment conditions or scenario candidates.

A runtime observation should identify:
- Scenario ID and execution status.
- App artifact/variant and package/activity.
- Emulator/device image, API, resolution, density, and window configuration.
- Start/end time, exit status, logs, and artifact references.
- Screenshot or hierarchy evidence and comparison settings where applicable.

Do not treat DECLARED, DISCOVERED, EXECUTED, PASSED, and FAILED as interchangeable. In particular, finding a preview annotation or a screenshot-test dependency is not execution evidence.

## Environment and scenario model

Represent an environment as independent dimensions rather than a device marketing name:
- API level and target SDK behavior.
- Window width/height in dp and orientation.
- Display features/posture when available.
- Density, font scale, locale, layout direction, theme.
- Multi-window/resizable state and relevant system UI conditions.

Generate a bounded set of scenarios using rule-triggered risk and boundary values. A scenario must carry the reason it was selected. Avoid a full Cartesian product.

## Runtime execution contract

The runtime engine should depend on interfaces for:
- Device/emulator discovery and selection.
- App artifact resolution.
- Install/uninstall/clear-data policy.
- Launch and scenario driver.
- Screenshot, logcat, and UI hierarchy capture.
- Timeout, cancellation, cleanup, and result persistence.

The first adapter should support a developer-controlled local Android Emulator via documented command-line/ADB interfaces. Managed devices or hosted providers can be considered later. Never make a hosted device service a prerequisite for local analysis.

Generic observation can capture screenshots and public accessibility hierarchy. Deeper interaction should use developer-authored scenario drivers or public AndroidX testing APIs. Do not infer arbitrary safe navigation from the UI tree.

## Visual comparison contract

Visual comparison must be reproducible and environment-specific:
- Normalize image dimensions and scale.
- Mask or model volatile system chrome and dynamic regions.
- Align images before comparing.
- Store threshold, masks, baseline key, and tool version.
- Report changed regions and artifact links.
- Distinguish rendering differences from accessibility/semantic failures.

A screenshot diff alone cannot establish semantic correctness, accessibility, or interaction behavior.

## Gradle task experience

Keep current static tasks stable. Add separate explicit tasks only when the runtime implementation exists, for example:

- viewlint: static analysis only.
- viewlintRuntime: execute configured runtime scenarios.
- viewlintVerify: aggregate static analysis and selected runtime verification.

Runtime execution must never be wired implicitly into assemble. If later wired into check, it must require explicit opt-in and clear configuration. Keep task inputs/outputs, configuration cache, cancellation, and build-cache behavior under TestKit coverage.

## Architecture acceptance tests

Before a capability is called production-ready, require:
- Unit tests for model and rule semantics.
- Fixture tests for positive, negative, and boundary cases.
- TestKit consumer tests for plugin DSL and task behavior.
- Configuration-cache tests.
- Cross-version Gradle/AGP tests for supported combinations.
- Runtime integration tests on pinned emulator images.
- Reproducibility tests for screenshots and reports.
- Failure-path tests for missing SDK, missing emulator, install/launch failure, timeout, and cleanup.

See the [product roadmap](../../ROADMAP.md) for milestone ordering and exit criteria.
