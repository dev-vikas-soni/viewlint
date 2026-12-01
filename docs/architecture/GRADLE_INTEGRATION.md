# Gradle integration

## Plugin and tasks

The plugin ID is `io.github.dev-vikas-soni.viewlint`. Applying it creates the `viewlint` extension and registers four tasks:

- `viewlint`
- `viewlintReport`
- `viewlintQualityGate`
- `viewlintBaseline`

The first three use `ViewlintTask`; the baseline task depends on `viewlint`. The plugin optionally wires the main `viewlint` task into `check`.

## Configuration and execution

Top-level extension values are ordinary mutable properties. Nested `sourceSets`, `qualityGate`, and `customRules` values use Gradle provider-backed properties. The plugin configures task inputs and outputs and marks the analysis task `@DisableCachingByDefault`.

## AGP integration

The current plugin resolves optional platform metadata through `DefaultAgpPlatformResolverAdapter` after project evaluation. The adapter is intentionally separate from analyzer rules, but it is not a public AGP variant API pipeline and does not create one task per variant. Avoid describing this release as merged-manifest or variant-artifact analysis.

## Configuration cache

The repository includes TestKit coverage for configuration-cache reuse. This is a tested behavior of the current release; changes to task inputs, project access, or plugin lifecycle wiring should retain that coverage.
