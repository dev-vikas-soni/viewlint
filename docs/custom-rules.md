# Custom rules

ViewLint supports third-party static analysis rules through the public `:viewlint-api` module and Java `ServiceLoader`.

## 1. Depend on the API

Use the published API artifact matching the ViewLint release version. The M13 development line reports custom-rule SPI version 1.3.0; the SPI version is independent from the Maven artifact version. The 1.3 additions are backward-compatible source-coordinate metadata; existing finding constructors remain unchanged.

```kotlin
dependencies {
    compileOnly("io.github.dev-vikas-soni:viewlint-api:2.0.0")
    testImplementation("io.github.dev-vikas-soni:viewlint-api:2.0.0")
}
```

For development inside this repository, see `:samples:custom-rules`.

## 2. Implement a rule

```kotlin
class AcmeRule : ViewlintRule {
    override val id = "ACME001"

    override val metadata = ViewlintRuleMetadata(
        id = id,
        name = "No fixed content width",
        description = "Flags a fixed width on a content container.",
        category = "Design System",
        defaultSeverity = Severity.WARNING
    )

    override fun analyze(context: ViewlintRuleContext): List<ViewlintFinding> {
        // Inspect context.manifests, context.layouts, and context.kotlinSources.
        // Return findings with stable IDs, evidence, source path, and line.
        return emptyList()
    }
}
```

A rule receives `projectRoot`, discovered source manifests, layout resources, Kotlin source paths, `platformContext`, and its configured string options. It does not receive Gradle's mutable `Project` object or analyzer AST internals.

## 3. Register a provider

```kotlin
class AcmeRuleProvider : ViewlintRuleProvider {
    override fun createRules(): List<ViewlintRule> = listOf(AcmeRule())
}
```

Create the service registration file:

`src/main/resources/META-INF/services/com.viewlint.api.ViewlintRuleProvider`

Its contents should be the fully qualified provider class name:

```text
com.acme.rules.AcmeRuleProvider
```

## 4. Add the rules dependency to a consumer

```kotlin
dependencies {
    viewlintRules("com.acme:acme-viewlint-rules:1.0.0")
    // Or use a project dependency in a composite/multi-project build:
    // viewlintRules(project(":acme-viewlint-rules"))
}
```

The plugin creates a resolvable `viewlintRules` configuration for custom rule artifacts.

## 5. Configure custom rules

```kotlin
viewlint {
    customRules {
        enabled.set(true)
        disable("ACME002")
        configure("ACME001") {
            option("maxAllowedWidth", "360dp")
        }
    }
}
```

Custom rule options are delivered as strings through `ViewlintRuleContext.options`. Parse and validate them inside the rule and provide safe defaults.

## Rule ID conventions

- Built-in `FF` IDs are reserved.
- Use an organization prefix such as `ACME001` or `DESIGN001`.
- IDs must be unique across all loaded providers.


## Source coordinates (SPI 1.3)

When a rule can identify a precise source range, attach it without changing the public `ViewlintFinding` constructor:

```kotlin
return listOf(
    ViewlintFinding(
        ruleId = id,
        title = "Fixed content width",
        message = "This width may not adapt to the available window.",
        severity = Severity.WARNING,
        confidence = Confidence.HIGH,
        file = sourceFile,
        evidence = "width = 360.dp",
        remediation = "Use an adaptive width."
    ).withSourceLocation(
        column = startColumn,
        endLine = endLine,
        endColumn = endColumn
    )
)
```

Columns and end coordinates improve SARIF and Gradle Problems API locations. If a rule only knows the line, keep using the original constructor and omit the optional source metadata.


### Verified SARIF fixes

A custom rule may attach a verified single-file text edit. Coordinates are 1-based and the end position is exclusive:

```kotlin
finding.withFix(
    ViewlintFix(
        description = "Remove the fixed orientation declaration.",
        file = "src/main/AndroidManifest.xml",
        startLine = 18,
        startColumn = 9,
        endLine = 18,
        endColumn = 43,
        replacement = ""
    )
)
```

ViewLint serializes this as a SARIF 2.1.0 `fixes` entry. Only emit a fix when the exact replacement is safe and complete; do not infer edits from a diagnostic message.

## Security

Custom rules are executable JVM code loaded into the Gradle build process. Only depend on trusted artifacts and repositories. Review third-party rule code as you would any other build plugin.

## Example

The repository's [custom-rules sample](../samples/custom-rules) contains a provider and a sample rule. Treat source code in that module as the executable reference if prose and implementation ever diverge.
