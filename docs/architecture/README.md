# Architecture

ViewLint is a modular Kotlin/JVM Gradle plugin for adaptive Android UI risk analysis. The static path analyzes source and Android variant inputs. The main branch also contains a separate, opt-in runtime module for local emulator execution and visual evidence; runtime dependencies are not pulled into the static core.

## Modules

| Module | Responsibility |
|---|---|
| :viewlint-api | Public SPI: rule/provider/context/metadata/finding contracts, severity, confidence, priority, and platform metadata types. |
| :viewlint-core | Analysis context and engine, custom-rule loading, baseline comparison, quality gates, scoring, module attribution, and report writers. |
| :viewlint-runtime | Runtime contracts, local ADB emulator adapter, APK install/launch/cleanup, scenario execution, screenshot and hierarchy evidence, deterministic pixel comparison, and source/runtime correlation. |
| :viewlint-analyzer | Independent manifest, XML layout, and Compose source frontends; semantic UI model and projections; built-in rules. |
| :viewlint-gradle-plugin | Gradle plugin and extensions, project and Android variant static tasks, runtime tasks, AGP artifact/source integration, platform metadata, and custom-rule configuration. |
| :samples:custom-rules | Example custom rule provider and implementation. |

CI integration is provided outside the runtime module through .github/actions/viewlint-runtime and .github/workflows/viewlint.yml. Consumers retain ownership of emulator provisioning, app artifacts, scenario plans, and scenario-driver implementations.

## Analysis flow

### Non-Android Gradle projects
1. The project-level task discovers eligible source files under configured project roots.
2. Manifest/platform metadata is resolved where available; unresolved values remain unknown.
3. Manifest, XML, and Kotlin frontends run through the core engine.
4. Built-in and enabled custom rules produce findings.
5. Findings are normalized, scored, compared with the configured baseline, and written to reports; the configured gate is evaluated.

### Android projects
1. The plugin registers tasks for Android variants through public AGP variant/artifact APIs.
2. Each variant task receives its merged-manifest artifact, variant platform metadata, source-manifest provenance, and variant-scoped Kotlin/resource source providers.
3. XML and Compose frontends project parsed facts into the internal semantic UI model. The frontends remain independent; the model is shared reasoning, not a replacement parser.
4. The engine runs configured rules and produces a variant-specific report and baseline comparison.
5. Public aggregate tasks schedule variants. Gate outcomes are collected and reported in deterministic variant-name order after per-variant reports are generated.

The Java-only/non-Android project-level path remains supported and retains direct task-level quality-gate failure behavior.

### Optional runtime path on main
1. The consumer provides a selected M4 scenario plan, APK, application ID, and explicit emulator serial.
2. The runtime adapter validates and inspects the selected local emulator.
3. The app session installs and launches the APK, then executes only explicitly registered ScenarioDriver providers.
4. The engine records per-scenario outcomes and performs bounded cleanup.
5. If visual evidence capture is enabled, the task records PNG and UIAutomator hierarchy artifacts, optional baseline comparison, and optional source-anchor correlation.

Runtime execution is opt-in. It is not attached implicitly to check or assemble; viewlintVerify is the explicit combined task.

## Semantic model boundary

Schema v1 stores flat nodes with stable IDs and parent/child IDs, source kind/spans, provenance, semantic roles and confidence, axis constraints, scroll context, adaptive evidence, raw source facts, and explicit unknown states. It is internal, not the public custom-rule SPI. Compose FF007 consumes semantic nodes; not every built-in rule has migrated.

See [semantic UI model](SEMANTIC_UI_MODEL.md) and [M3 variant context](M3_VARIANT_CONTEXT.md).

## Design boundaries
- Kotlin analysis is source-based and heuristic, not compiler PSI/FIR or full resolved-symbol/data-flow analysis.
- XML parsing does not reproduce all AAPT2/runtime resource-selection behavior.
- AGP integration uses public variant and artifact APIs; tested pairs are listed in [compatibility](../engineering/compatibility.md).
- Runtime execution requires explicit scenario drivers; no automatic UI crawling or inferred navigation is performed.
- Preview declarations and screenshot-framework references are not evidence that a scenario executed or passed.
- Screenshot comparison is pixel-based and does not normalize or align image dimensions. UIAutomator hierarchy is not a complete Compose semantics tree.
- Emulator acceptance is a separate validation gate from merged implementation.

See [analysis pipeline](ANALYSIS_PIPELINE.md), [Compose analysis](COMPOSE_ANALYSIS.md), [platform context](PLATFORM_CONTEXT.md), [finding model](FINDING_MODEL.md), [reporting](REPORTING.md), and [custom rules](CUSTOM_RULE_SPI.md).


## Runtime workflow

- [M14 runtime workflow and evidence diagnostics](M14_RUNTIME_WORKFLOW.md)
