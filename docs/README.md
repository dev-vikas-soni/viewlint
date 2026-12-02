# ViewLint documentation

This documentation describes the repository's main-branch implementation. The published plugin version may lag behind merged main-branch work; consult the [changelog](../CHANGELOG.md) and [roadmap](../ROADMAP.md) for release boundaries and outstanding acceptance gates.

## Start here
- [Complete user manual](getting-started/USER_MANUAL.md) — beginner-friendly end-to-end guide, from installation through CI and troubleshooting.
- [Install ViewLint](getting-started/installation.md)
- [Run your first static analysis](getting-started/quickstart.md)
- [Configure static and runtime tasks](configuration.md)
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
- [Module map](architecture/MODULES.md)
- [Gradle and AGP integration](architecture/GRADLE_INTEGRATION.md)
- [Analysis pipeline](architecture/ANALYSIS_PIPELINE.md)
- [Semantic UI model contract (M2)](architecture/SEMANTIC_UI_MODEL.md)
- [Variant context and AGP integration (M3)](architecture/M3_VARIANT_CONTEXT.md)
- [Runtime execution contract (M5)](architecture/M5_RUNTIME_CONTRACT.md)
- [Visual and hierarchy evidence (M6)](architecture/M6_VISUAL_VERIFICATION.md)
- [CI and evidence packaging (M7)](architecture/M7_CI_ECOSYSTEM_INTEGRATION.md)
- [Compatibility and verification](engineering/compatibility.md)
- [Benchmark methodology](engineering/benchmark-methodology.md)
- [Static-analysis reliability (M1)](engineering/STATIC_ANALYSIS_RELIABILITY.md)
- [M1 closeout audit](engineering/M1_CLOSEOUT_AUDIT.md)
- [Built-in rule contract matrix (FF001–FF011)](engineering/RULE_CONTRACT_MATRIX.md)

## Product direction
- [Product roadmap](../ROADMAP.md) — merged milestones, outstanding validation, published release boundary, and unmerged M8 proposal.
- [Target architecture](roadmap/target-architecture.md) — current architecture, implemented pipeline, and remaining validation work.

## Contribute
- [Contributor onboarding](CONTRIBUTOR_ONBOARDING.md)
- [Development setup](contributing/development-setup.md)
- [Testing](contributing/testing.md)
- [Contribution guidelines](contributing/contribution-guidelines.md)

## Current capability boundary

Main supports static source analysis, an internal semantic UI model, Android variant-aware analysis, deterministic risk-driven scenario planning, and opt-in local-emulator runtime execution with screenshot and UIAutomator hierarchy evidence. Runtime tasks require an explicitly selected emulator, APK, M4 scenario plan, and registered scenario driver; they are not wired into check or assemble.

M5/M6 emulator acceptance and M7 runtime-action validation remain distinct from the fact that their implementation is merged. M8 Paparazzi/Roborazzi baseline import was proposed but not merged. The published 1.1.1 plugin should not be assumed to include main-branch runtime capabilities.
