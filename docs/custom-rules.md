# ViewLint Custom Rule SPI & Extensibility Guide

ViewLint 1.2.0 introduces a stable, documented **Service Provider Interface (SPI)** allowing third-party Android engineering teams, design system maintainers, and library authors to write and distribute custom static analysis rules for adaptive UI risks without modifying ViewLint's internal codebase.

---

## Overview

Custom rules integrate directly into ViewLint's Gradle task execution pipeline, participating seamlessly in:
- HTML, JSON, and SARIF report generation
- Portable baseline filtering (`viewlint-baseline.xml` or custom baseline files)
- Configurable quality gates (`failOn = "WARNING"` / `"ERROR"` / `"NEW"`)
- Console output during `./gradlew check` and `./gradlew viewlint`

---

## Getting Started

### 1. Create a Custom Rules Module / Project

Create a standard Kotlin/JVM library project (e.g. `company-viewlint-rules`).

### 2. Add the `viewlint-api` Dependency

In your rule project's `build.gradle.kts`:

```kotlin
plugins {
    id("org.jetbrains.kotlin.jvm") version "2.3.20"
}

dependencies {
    compileOnly("io.github.dev-vikas-soni:viewlint-api:1.2.0")
    testImplementation("io.github.dev-vikas-soni:viewlint-api:1.2.0")
    testImplementation("junit:junit:4.13.2")
}
```

---

## Implementing a Custom Rule

Implement the `ViewlintRule` interface provided by `com.viewlint.api`.

### Complete Copy-Pasteable Example

```kotlin
package com.acme.rules

import com.viewlint.api.Confidence
import com.viewlint.api.Severity
import com.viewlint.api.ViewlintFinding
import com.viewlint.api.ViewlintRule
import com.viewlint.api.ViewlintRuleContext
import com.viewlint.api.ViewlintRuleMetadata
import java.nio.file.Files

class HardcodedContainerWidthRule : ViewlintRule {

    override val id: String = "ACME001"

    override val metadata: ViewlintRuleMetadata = ViewlintRuleMetadata(
        id = "ACME001",
        name = "No Fixed Width on Adaptive Content Containers",
        description = "Detects hardcoded width constraints on content containers which break screen adaptability.",
        category = "Design System",
        defaultSeverity = Severity.WARNING,
        documentationUrl = "https://acme.internal/design/adaptive-containers"
    )

    override fun analyze(context: ViewlintRuleContext): List<ViewlintFinding> {
        val findings = mutableListOf<ViewlintFinding>()
        val maxAllowedWidthDp = context.options["maxAllowedWidth"]?.removeSuffix("dp")?.toIntOrNull() ?: 360

        for (sourcePath in context.kotlinSources) {
            if (!Files.exists(sourcePath)) continue
            val lines = try { Files.readAllLines(sourcePath) } catch (_: Exception) { continue }

            lines.forEachIndexed { index, line ->
                if (line.contains("Modifier.width(") || line.contains("Modifier.requiredWidth(")) {
                    val match = Regex("""(width|requiredWidth)\((\d+)\.dp\)""").find(line)
                    val widthVal = match?.groupValues?.get(2)?.toIntOrNull()
                    if (widthVal != null && widthVal >= maxAllowedWidthDp) {
                        findings.add(
                            ViewlintFinding(
                                ruleId = id,
                                title = metadata.name,
                                message = "Container width of ${widthVal}dp exceeds maximum allowed adaptive container width of ${maxAllowedWidthDp}dp.",
                                severity = metadata.defaultSeverity,
                                confidence = Confidence.HIGH,
                                file = sourcePath.toString(),
                                evidence = line.trim(),
                                remediation = "Use Modifier.fillMaxWidth() or weight() instead of hardcoded container width.",
                                line = index + 1
                            )
                        )
                    }
                }
            }
        }
        return findings
    }
}
```

---

## Registering the Rule Provider

Create a class implementing `ViewlintRuleProvider`:

```kotlin
package com.acme.rules

import com.viewlint.api.ViewlintRule
import com.viewlint.api.ViewlintRuleProvider

class AcmeRuleProvider : ViewlintRuleProvider {
    override fun createRules(): List<ViewlintRule> {
        return listOf(HardcodedContainerWidthRule())
    }
}
```

Register the provider using Java's standard `ServiceLoader` manifest file:

File: `src/main/resources/META-INF/services/com.viewlint.api.ViewlintRuleProvider`

```text
com.acme.rules.AcmeRuleProvider
```

---

## Consuming Custom Rules in an Android Project

In the consumer Android app/module's `build.gradle.kts`:

```kotlin
plugins {
    id("com.android.application")
    id("io.github.dev-vikas-soni.viewlint")
}

dependencies {
    // Add custom rule JAR or project to the viewlintRules configuration
    viewlintRules("com.acme.android:company-viewlint-rules:1.0.0")
    // Or for local project dependencies:
    // viewlintRules(project(":samples:custom-rules"))
}

viewlint {
    customRules {
        enabled.set(true)

        // Disable individual built-in or custom rules
        disable("ACME002")

        // Pass typed configuration options to custom rules
        configure("ACME001") {
            option("maxAllowedWidth", "300dp")
        }
    }
}
```

---

## Rule ID & Namespace Rules

1. **Rule ID Format**: Must contain only alphanumeric characters, underscores, or hyphens (`[A-Za-z0-9_-]+`).
2. **Namespace Restrictions**: Rule IDs starting with `FF` (case-insensitive) are strictly reserved for built-in ViewLint rules (`FF001`–`FF011`).
3. **Uniqueness**: Custom rule IDs must be unique across all loaded rule JARs. Collisions are flagged as system findings.
4. **Recommended Conventions**: Use vendor or organization prefixes:
   - `ACME001`
   - `DESIGN001`
   - `ACCESSIBILITY_01`

---

## Context Availability & Limits

`ViewlintRuleContext` exposes high-level, stable representations:

| Context Field | Type | Description |
| :--- | :--- | :--- |
| `projectRoot` | `Path` | Root directory of the audited project/module. |
| `manifests` | `List<Path>` | Absolute paths to discovered `AndroidManifest.xml` files. |
| `layouts` | `List<LayoutResource>` | Discovered XML layout resources. |
| `kotlinSources` | `List<Path>` | Discovered Kotlin source code files. |
| `platformContext` | `PlatformContext` | Resolved target/compile SDK and platform resizability overrides. |
| `options` | `Map<String, String>` | Rule-specific configuration options passed via Gradle DSL. |

> [!NOTE]
> `ViewlintRuleContext` purposefully does not leak internal parser AST objects, internal analyzer registries, or mutable Gradle `Project` state to maintain stable binary compatibility across ViewLint releases.

---

## Error Isolation & Security Policy

### Error Isolation

- Exception thrown during rule initialization or `analyze()` is caught and reported as a `SYSTEM` finding (`ruleId = "SYSTEM"`).
- Failure of one rule **never** corrupts or halts execution of other rules.

### Security Warning

> [!WARNING]
> Third-party rule JARs execute JVM code within your Gradle build daemon process. ViewLint loads rules from the user-configured `viewlintRules` Gradle configuration. **Only add custom rule dependencies from trusted internal repositories or verified organizations.**

---

## Versioning & Compatibility Policy

- **ViewLint Public SPI Version**: `1.2.0` (tracked via `ViewlintApiVersion.CURRENT`).
- **Binary Compatibility**: Major SPI versions preserve binary compatibility for `ViewlintRule`, `ViewlintRuleProvider`, `ViewlintRuleContext`, and `ViewlintFinding`.
- Rules targeting older compatible minor versions will issue a warning if minor versions mismatch, but continue execution.

---

## Reference Sample Project

See the complete, working external sample project in:
[`samples/custom-rules`](file:///Users/vikassoni/Documents/fold-fail/samples/custom-rules)
