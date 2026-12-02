# Architecture

ViewLint is a modular Kotlin/JVM Gradle plugin for static adaptive-UI risk analysis. Main includes a versioned internal semantic UI model and Android variant-aware task integration. It does not include an emulator controller, screenshot engine, or runtime Compose instrumentation.

## Modules

| Module | Responsibility |
|---|---|
| `:viewlint-api` | Public SPI: rule/provider/context/metadata/finding contracts, severity, confidence, priority, and platform metadata types. |
| `:viewlint-core` | Analysis context and engine, custom-rule loading, baseline comparison, quality gates, scoring, module attribution, and report writers. |
| `:viewlint-analyzer` | Independent manifest, XML layout, and Compose source frontends; semantic UI model and projections; built-in rules. |
| `:viewlint-runtime` | Opt-in ADB runtime execution, per-scenario screenshot/hierarchy evidence, deterministic visual comparison, and source/runtime correlation contracts. |
| `:viewlint-gradle-plugin` | Gradle plugin and extension, project and Android variant task registration, AGP artifact/source integration, platform metadata, and custom-rule configuration. |

CI integration is provided outside the runtime module through `.github/actions/viewlint-runtime` and `.github/workflows/viewlint.yml`; consumers retain ownership of emulator provisioning and scenario-driver configuration.

## Analysis flow

### Non-Android Gradle projects
1. The project-level task discovers eligible source files under configured project roots.
2. Manifest/platform metadata is resolved where available; unresolved values remain unknown.
3. Manifest, XML, and Kotlin frontends run through the core engine.
4. Built-in and enabled custom rules produce findings.
5. Findings are normalized, scored, compared with the configured baseline, and written to reports; the configured gate is evaluated.

### Android projects
1. The plugin registers tasks for application, library, and dynamic-feature variants through public AGP variant/artifact APIs.
2. Each variant task receives its own merged-manifest artifact, platform/variant metadata, ordered source-manifest provenance, and variant-scoped Kotlin/resource source providers.
3. XML and Compose frontends project parsed facts into the internal semantic UI model. The frontends remain independent; the model is shared reasoning, not a replacement parser.
4. The engine runs configured rules and produces a variant-specific report and baseline comparison.
5. Public aggregate tasks schedule variants. Gate outcomes are collected and reported in deterministic variant-name order after per-variant reports are generated.

The Java-only/non-Android project-level path remains supported and retains direct task-level quality-gate failure behavior.

## Semantic model boundary

Schema v1 stores flat nodes with stable IDs and parent/child IDs, source kind/spans, provenance, semantic roles and confidence, axis constraints, scroll context, adaptive evidence, raw source facts, and explicit unknown states. It is internal, not the public custom-rule SPI. Compose FF007 consumes semantic nodes; not every built-in rule has migrated.

See [semantic UI model](SEMANTIC_UI_MODEL.md) and [M3 variant context](M3_VARIANT_CONTEXT.md).

## Design boundaries
- Kotlin analysis is source-based and heuristic, not compiler PSI/FIR or full resolved-symbol/data-flow analysis.
- XML parsing does not reproduce all AAPT2/runtime resource-selection behavior.
- AGP integration uses public variant and artifact APIs; tested pairs are listed in [compatibility](../engineering/compatibility.md).
- Static analysis remains independent; actual rendering and behavior require explicit opt-in runtime scenarios and captured evidence.
- Preview declarations and screenshot-framework references are not evidence that a scenario executed or passed.

See [analysis pipeline](ANALYSIS_PIPELINE.md), [Compose analysis](COMPOSE_ANALYSIS.md), [platform context](PLATFORM_CONTEXT.md), [finding model](FINDING_MODEL.md), [reporting](REPORTING.md), and [custom rules](CUSTOM_RULE_SPI.md).
