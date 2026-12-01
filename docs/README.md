# ViewLint documentation

This documentation describes the behavior shipped in ViewLint 1.1.1. Source code and automated tests are the authority when implementation details differ from older notes.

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
- [Compatibility and verification](engineering/compatibility.md)
- [Benchmark methodology](engineering/benchmark-methodology.md)
- [Static-analysis reliability (M1)](engineering/STATIC_ANALYSIS_RELIABILITY.md)
- [M1 closeout audit and remaining evidence gaps](engineering/M1_CLOSEOUT_AUDIT.md)
- [Built-in rule contract matrix (FF001–FF011)](engineering/RULE_CONTRACT_MATRIX.md)

## Product direction

- [Product roadmap](../ROADMAP.md) — shipped capabilities, planned milestones, and completion criteria.
- [Target architecture](roadmap/target-architecture.md) — proposed separation of static analysis, scenario planning, runtime execution, and visual evidence.

## Contribute

- [Contributor onboarding](CONTRIBUTOR_ONBOARDING.md)
- [Development setup](contributing/development-setup.md)
- [Testing](contributing/testing.md)

## Scope

ViewLint 1.1.1 is a static analyzer. Emulator execution, screenshot comparison, runtime hierarchy inspection, and automated UI interaction are not part of this release. Early validation-domain classes exist in the codebase, but they do not yet form an end-to-end runtime verification workflow. Do not represent planned roadmap capabilities as shipped functionality.
