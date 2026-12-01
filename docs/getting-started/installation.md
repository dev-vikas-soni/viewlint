# Installation

## Plugin coordinates

- Plugin ID: `io.github.dev-vikas-soni.viewlint`
- Current release documented here: `1.1.1`
- Plugin Portal: https://plugins.gradle.org/plugin/io.github.dev-vikas-soni.viewlint

## Kotlin DSL

```kotlin
plugins {
    id("io.github.dev-vikas-soni.viewlint") version "1.1.1"
}
```

## Groovy DSL

```groovy
plugins {
    id 'io.github.dev-vikas-soni.viewlint' version '1.1.1'
}
```

Apply ViewLint to the project/module whose source tree should be analyzed. The task scans that project's directory; applying it to multiple modules creates separate module-scoped audits.

## Runtime and toolchain notes

The plugin artifact is a Gradle plugin. The repository compiles Kotlin sources to Java 17 bytecode. The project does not bundle Kotlin compiler APIs as a runtime requirement for consumer source parsing.

Compatibility is combination-dependent. Consult [the compatibility matrix](../engineering/compatibility.md) for the repository's actual test evidence. Do not infer that every version inside a major-version range has been tested.
