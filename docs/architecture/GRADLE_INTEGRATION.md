# Gradle integration

## Plugin and static tasks

The plugin ID is io.github.dev-vikas-soni.viewlint. Applying it creates the viewlint extension and registers lifecycle entry points:

- `viewlint`: authoritative analysis followed by quality-gate enforcement.
- `viewlintReport`: analysis and report generation only; it does not enforce the gate.
- `viewlintQualityGate`: consumes the analysis gate-result artifact and enforces configured policy.
- `viewlintBaseline`: depends on authoritative analysis and produces/updates baseline data.
- `viewlintAnalyze`: internal project-level analysis task for non-Android projects; it is the sole owner of project report outputs.

Android projects register one `viewlint<Variant>` analysis task per variant. Each variant task owns its report directory and gate-result artifact. Project-level tasks are lifecycle aggregators and do not claim overlapping report outputs. The report lifecycle depends on variant analysis only; gate evaluation is a separate dependency. When enabled and `runOnCheck` is true, `viewlint` is wired into `check`.

## Android variant integration

For Android application, library, and dynamic-feature variants, the plugin uses public AGP variant/artifact APIs to register variant-aware analysis. Variant tasks receive the merged manifest artifact, variant platform metadata, source-manifest provenance, and variant-scoped Kotlin/resource source providers. Public aggregate tasks schedule variant work and collect gate outcomes in deterministic variant order.

This is distinct from the non-Android/project-level path, which discovers source files under configured project roots. Do not describe Android analysis as a single post-evaluation project scan, and do not describe the project-level fallback as merged-manifest analysis.

## Optional runtime tasks on main

The main branch registers opt-in runtime tasks:

- viewlintRuntime: aggregate runtime entry point.
- viewlintRuntime followed by the Android variant name (for example, viewlintRuntimeDebug): Android application variant runtime task.
- viewlintVerify: explicit combined static and runtime verification entry point.

Runtime configuration is provided by viewlintRuntimeConfig; scenario-driver dependencies are supplied through viewlintRuntimeDrivers. A runtime task requires a selected M4 scenario plan, a resolvable APK, application ID, and explicit ready local emulator serial. Runtime tasks are not wired to check or assemble.

The runtime task installs and launches the app, loads developer-authored ScenarioDriver service providers, records outcomes, and attempts cleanup. Uninstall is disabled by default. Screenshot and hierarchy capture is disabled unless captureVisualEvidence is enabled.

## Configuration and execution

Top-level static extension values are mutable properties. Nested sourceSets, qualityGate, and customRules values use Gradle provider-backed properties. Runtime configuration uses provider-backed properties.

The static analysis task is marked DisableCachingByDefault because it audits project source files and manifests. Runtime tasks are also not cacheable because they execute against an external mutable emulator and collect environment-specific evidence.

## Configuration cache and compatibility

The repository includes TestKit coverage for configuration-cache behavior and explicit AGP/Gradle compatibility points. See [compatibility and verification](../engineering/compatibility.md) for the exact pairs exercised. Do not infer support for every version between those points or for future major versions.
