# ViewLint documentation

This documentation tracks the repository's main-branch implementation. The latest published plugin version may lag behind merged main-branch work; consult the [changelog](../CHANGELOG.md) and [roadmap](../ROADMAP.md) for release boundaries.

## Start here
- [Install ViewLint](getting-started/installation.md)
- [Run your first analysis](getting-started/quickstart.md)
- [Configure the plugin](configuration.md)
- [Browse the built-in rules](rules/README.md)

## Use ViewLint
- [Configuration reference](configuration.md)
- [Reports](guides/reporting.md)
- [Baselines](guides/baseline.md)
- [Quality gates](guides/quality-gates.md)
- [CI integration](guides/ci-integration.md)
- [Custom rules](custom-rules.md)

## Understand ViewLint
- [Architecture overview](architecture/README.md)
- [Analysis pipeline](architecture/ANALYSIS_PIPELINE.md)
- [Semantic UI model contract (M2)](architecture/SEMANTIC_UI_MODEL.md)
- [Variant context and AGP integration (M3)](architecture/M3_VARIANT_CONTEXT.md)
- [Compatibility and verification](engineering/compatibility.md)
- [Benchmark methodology](engineering/benchmark-methodology.md)
- [Static-analysis reliability (M1)](engineering/STATIC_ANALYSIS_RELIABILITY.md)
- [M1 closeout audit](engineering/M1_CLOSEOUT_AUDIT.md)
- [Built-in rule contract matrix (FF001–FF011)](engineering/RULE_CONTRACT_MATRIX.md)

## Product direction
- [Product roadmap](../ROADMAP.md) — completed M1–M3 work, M4 scenario planning, and later runtime/visual milestones.
- [Target architecture](roadmap/target-architecture.md) — proposed separation of static analysis, scenario planning, runtime execution, and visual evidence.

## Contribute
- [Contributor onboarding](CONTRIBUTOR_ONBOARDING.md)
- [Development setup](contributing/development-setup.md)
- [Testing](contributing/testing.md)

## Current capability boundary

The main branch supports static source analysis, an internal semantic UI model, and Android variant-aware analysis using AGP public APIs. It does not launch emulators, install APKs, execute UI scenarios, inspect runtime hierarchies, capture screenshots, or compare rendered output. Preview and screenshot-tool discovery must not be represented as executed validation.
