# ViewLint Module Architecture

ViewLint is organized into four core Gradle subprojects and a sample module:
- `:viewlint-api`: Public SPI contract (`ViewlintRule`, `ViewlintRuleProvider`, `ViewlintRuleContext`, metadata contracts, and API version compatibility).
- `:viewlint-core`: Core data models (`ViewlintFinding`, `Severity`, `Confidence`), execution engine (`ViewlintEngine`), custom rule loader (`CustomRuleLoader`), platform context (`PlatformContext`), and report writers.
- `:viewlint-analyzer`: Manifest analyzers (`ManifestPlatformResolver`, FF001, FF002, FF011), XML layout parser (`LayoutParser`) & analyzers (FF003–FF006), and Compose source parser & analyzers (FF007–FF010).
- `:viewlint-gradle-plugin`: Gradle plugin extension, task implementation (`ViewlintTask`), resource discovery, platform resolution adapters, configuration cache wiring, and verification lifecycle integration.
- `:samples:custom-rules`: Reference implementation of organization-specific custom rules.
