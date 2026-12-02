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
- [Screenshot ecosystem adapters (M8)](architecture/M8_SCREENSHOT_ECOSYSTEM_ADAPTERS.md)
- [Compatibility and verification](engineering/compatibility.md)
- [Benchmark methodology](engineering/benchmark-methodology.md)
- [Static-analysis reliability (M1)](engineering/STATIC_ANALYSIS_RELIABILITY.md)
- [M1 closeout audit](engineering/M1_CLOSEOUT_AUDIT.md)
- [Built-in rule contract matrix (FF001–FF011)](engineering/RULE_CONTRACT_MATRIX.md)

## Product direction
- [Product roadmap](../ROADMAP.md) — milestone status through M8, including runtime, visual, CI, and screenshot-tool integration.
- [Target architecture](roadmap/target-architecture.md) — proposed separation of static analysis, scenario planning, runtime execution, and visual evidence.

## Contribute
- [Contributor onboarding](CONTRIBUTOR_ONBOARDING.md)
- [Development setup](contributing/development-setup.md)
- [Testing](contributing/testing.md)

## Current capability boundary

The main branch supports static analysis, variant-aware analysis, opt-in runtime verification, visual evidence capture/comparison, and CI evidence packaging. Emulator-backed acceptance remains outstanding for M5/M6/M7. Screenshot-tool integration is import-only: Paparazzi and Roborazzi adapters import explicitly declared PNG artifacts, and imported baselines are not evidence that a screenshot test was executed successfully. M8 implementation and documentation are complete on PR #70; CI acceptance is still pending, so this work is not yet part of merged main.
