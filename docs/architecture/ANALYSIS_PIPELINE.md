# Analysis pipeline

## 1. Gradle task setup

Applying the plugin registers `viewlint`, `viewlintReport`, `viewlintQualityGate`, and `viewlintBaseline`. The first three use the same task implementation and configured analysis pipeline. The plugin wires `viewlint` into `check` when enabled and `runOnCheck` is true.

## 2. Source discovery

The task walks the target project directory and excludes build, Gradle, Git, and IDE metadata directories.

- Manifests: `AndroidManifest.xml` files under a `src` directory.
- Layouts: XML files in directories whose names start with `layout`.
- Kotlin: `.kt` files in source-like paths, with configurable exclusions for tests, Android tests, benchmarks, samples, and demos.

This is source-tree discovery, not AGP merged-manifest or per-variant artifact analysis.

## 3. Platform metadata

ViewLint parses platform-related values from a source manifest and may resolve target SDK and compile SDK metadata through its AGP adapter. Resolved values are tagged with their source. Missing or ambiguous metadata should be treated as unknown rather than as a complete representation of every variant.

## 4. Rule execution

The built-in registry supplies FF001–FF011. Optional custom rules are loaded from the resolved `viewlintRules` classpath through Java `ServiceLoader`. A rule receives a `ViewlintRuleContext` containing project root, discovered manifests, layouts, Kotlin source paths, platform context, and rule options.

## 5. Finding processing

The engine aggregates rule results and system findings. The Gradle task normalizes paths, computes the adaptive UI score, compares an optional baseline, attributes findings to modules, evaluates quality gates, and writes the selected report formats.

## 6. Failure behavior

A configured quality gate failure raises a Gradle exception after report generation. With the default `failOn = "NEVER"` and nested quality gate disabled, findings are informational and do not fail the build.
