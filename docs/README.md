# ViewLint documentation

**Current published release: 2.0.0.** This hub documents the published plugin and clearly identifies optional workflows that require developer-controlled emulator infrastructure. See the [changelog](../CHANGELOG.md) and [product roadmap](../ROADMAP.md) for release history and future priorities.

## Start here\n- [Published consumer smoke test](../samples/consumer-smoke/README.md) — verify plugin resolution and reports from a clean Gradle consumer.
- [Complete user manual](getting-started/USER_MANUAL.md) — end-to-end guide, from installation through CI and troubleshooting.
- [Install ViewLint 2.0.0](getting-started/installation.md)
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
- [2.0.0 migration guide](release/M10_MIGRATION.md)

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
- [M11 execution foundation](engineering/M11_EXECUTION_FOUNDATION.md)
- [M12 syntax and resource analysis](engineering/M12_SYNTAX_RESOURCE_ANALYSIS.md)
- [M13 developer workflow and diagnostics](engineering/VIEWLINT_3_ENTERPRISE_ROADMAP.md#-m13--developer-workflow-and-diagnostics)
- [M14 runtime workflow and evidence diagnostics](architecture/M14_RUNTIME_WORKFLOW.md)
- [M15 distribution and release readiness](roadmap/M15_DISTRIBUTION_AND_RELEASE_READINESS.md)
- [Compatibility and verification](engineering/compatibility.md)
- [Benchmark methodology](engineering/benchmark-methodology.md)
- [Static-analysis reliability (M1)](engineering/STATIC_ANALYSIS_RELIABILITY.md)
- [Built-in rule contract matrix (FF001–FF011)](engineering/RULE_CONTRACT_MATRIX.md)

## Release engineering
- [2.0.0 release notes](release/V2.0.0_RELEASE_NOTES.md)
- [2.0.0 release verification checklist](release/V2.0.0_RELEASE_CHECKLIST.md)
- [M10 closeout acceptance contract](roadmap/M10_CLOSEOUT_ACCEPTANCE_CONTRACT.md)

## Product direction
- [Product roadmap](../ROADMAP.md) — shipped milestones, post-release priorities, validation boundaries, and longer-term direction.
- [Target architecture](roadmap/target-architecture.md)

## Contribute
- [Contributor onboarding](CONTRIBUTOR_ONBOARDING.md)
- [Development setup](contributing/development-setup.md)
- [Testing](contributing/testing.md)
- [Contribution guidelines](contributing/contribution-guidelines.md)

## Current capability boundary

Static analysis, semantic UI modeling, Android variant-aware analysis, risk-driven scenario planning, actionable report intelligence, and Gradle quality-gate isolation are part of the 2.0.0 release. M11–M14 are merged engineering milestones after 2.0.0; M15 is in progress as a consolidated distribution and release-readiness milestone and is not yet part of the published release.

Runtime execution and visual evidence are opt-in workflows. They require an explicitly selected emulator, APK, scenario plan, and registered scenario driver. CI runtime execution additionally requires a configured self-hosted runner labelled `android-emulator`. A skipped or unavailable emulator job is not a passing runtime test. Paparazzi/Roborazzi baseline import was proposed as M8 but was not merged and is not a supported capability.
