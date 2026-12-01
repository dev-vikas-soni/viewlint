# Architecture

ViewLint 1.1.1 is a modular Kotlin/JVM Gradle plugin for static adaptive-UI analysis. It does not include a runtime device farm, emulator controller, screenshot engine, or Compose runtime instrumentation.

## Modules

| Module | Responsibility |
|---|---|
| `:viewlint-api` | Public SPI: rule/provider/context/metadata/finding contracts, severity, confidence, priority, and platform metadata types. |
| `:viewlint-core` | Analysis context and engine, custom-rule loading, baseline comparison, quality gates, scoring, module attribution, and report writers. |
| `:viewlint-analyzer` | Built-in manifest, XML layout, and Compose source analyzers; rule registry; semantic heuristics. |
| `:viewlint-gradle-plugin` | Gradle plugin and extension, task registration, source discovery, optional AGP metadata adapter, and custom-rule configuration. |

## Analysis flow

1. The Gradle task scans the target project directory for source manifests, XML files under layout resource directories, and eligible Kotlin files.
2. A source manifest is used to resolve platform metadata. An AGP adapter may provide target/compile SDK values where available.
3. Manifest, XML, and Kotlin source analyzers run through the core engine.
4. Built-in rules and enabled custom rules produce a shared finding model.
5. Findings are normalized to project-relative paths, scored, compared with an optional baseline, and attributed to modules.
6. Selected report writers emit console, JSON, HTML, and/or SARIF output. The quality gate may fail the task.

## Design boundaries

- Kotlin analysis is based on a lightweight source parser and structural heuristics, not Kotlin compiler PSI/FIR or resolved symbols.
- XML resources are parsed from source files; ViewLint does not reproduce AAPT2 or Android runtime resource resolution.
- Manifest analysis examines source manifests before AGP manifest merging.
- AGP metadata integration is an adapter, not a variant-scoped artifact pipeline.
- The analyzer is static. It cannot verify actual rendering or behavior on a device.

## Key components

See [analysis pipeline](ANALYSIS_PIPELINE.md), [Compose analysis](COMPOSE_ANALYSIS.md), [platform context](PLATFORM_CONTEXT.md), [finding model](FINDING_MODEL.md), [reporting](REPORTING.md), and [custom rules](CUSTOM_RULE_SPI.md).
