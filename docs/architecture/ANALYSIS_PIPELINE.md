# Analysis pipeline

## 1. Gradle task setup

Applying the plugin registers lifecycle entry points `viewlint`, `viewlintReport`, `viewlintQualityGate`, and `viewlintBaseline`, plus one authoritative project analysis task (`viewlintAnalyze`) for non-Android projects. The analysis task owns report outputs and writes a machine-readable gate outcome. `viewlintReport` depends only on analysis; `viewlintQualityGate` consumes the outcome and enforces policy; `viewlint` composes both. The plugin wires `viewlint` into `check` when enabled and `runOnCheck` is true.

For Android application, library, and dynamic-feature projects, AGP public variant/artifact APIs register exactly one analysis task per variant. Each variant task owns only its variant report directory and gate-result file. Project-level lifecycle tasks aggregate variant analysis and, when requested, gate evaluation. Reporting does not depend on gate evaluation, so reports remain available without turning a report-only invocation into a quality-gate failure.

## 2. Android variant context and inputs

Each Android variant task receives variant name, build type, flavor metadata, variant-local target/compile SDK values with provenance, its merged-manifest artifact, source-manifest provenance, and variant-scoped Kotlin/resource source providers.

An empty variant source provider remains empty; it does not trigger a repository-wide fallback. A missing configured merged-manifest artifact is not replaced by a source manifest or another variant's artifact.

## 3. Non-Android source discovery

The project-level path discovers eligible manifests, XML layout resources, and Kotlin source under project roots, honoring configured exclusions for tests, Android tests, benchmarks, samples, and demos.

## 4. Parsing and semantic projection

XML and Compose retain separate parsers and source-specific syntax models. Each frontend projects supported facts into the internal schema-v1 `SemanticUiModel`.

The model preserves source spans and provenance, parent/child relationships, axis constraints, scroll context, adaptive evidence, raw source facts, confidence, and explicit unknown values. It is not runtime UI state or part of the public custom-rule SPI.

Compose FF007 consumes semantic nodes. Other rules retain their existing analyzer contracts until individually migrated and parity-tested.

## 5. Rule execution and findings

The built-in registry supplies FF001–FF011. Optional custom rules are loaded from `viewlintRules` through Java `ServiceLoader`. Rules receive the source/platform context appropriate to the task path and produce findings with evidence and source locations.

## 6. Baselines and reports

Each Android variant uses a variant-specific baseline derived from the configured base path; comparisons do not share baseline state. Variant reports are written to variant-specific output locations. Non-Android projects use the configured project-level baseline and output path.

## 7. Quality-gate failure behavior

For Android aggregate execution, each variant produces its report and gate outcome before aggregate failure is evaluated. The aggregate failure lists failing variants in deterministic variant-name order. Reports remain available for diagnosis even when the aggregate build fails.

For non-Android projects, direct task-level quality-gate failure behavior is preserved. By default, `failOn = "NEVER"` and the nested quality gate is disabled.
