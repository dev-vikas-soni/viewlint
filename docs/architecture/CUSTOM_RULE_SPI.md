# Custom Rule SPI

The public SPI lives in `:viewlint-api`. It consists of:

- `ViewlintRule`: stable rule identifier, metadata, and `analyze(context)`.
- `ViewlintRuleProvider`: factory that returns rules.
- `ViewlintRuleContext`: project root, manifest paths, layout resources, Kotlin source paths, platform context, and string options.
- `ViewlintRuleMetadata`: ID, name, description, category, default severity, documentation URL, and API version.
- `ViewlintFinding`: normalized finding fields used by reports and quality gates. SPI 1.3 adds optional source-coordinate metadata through `withSourceLocation`; the original constructor remains binary-compatible.

Providers are discovered with Java `ServiceLoader` from the `viewlintRules` Gradle configuration. Rule exceptions and provider loading errors are isolated into system findings by the custom-rule loader.

Custom rules execute inside the Gradle process. Consumers should only resolve trusted rule artifacts. See the [custom rule guide](../custom-rules.md) and in-repository [sample](../../samples/custom-rules).
