# Configuration

The canonical configuration reference is [docs/configuration.md](../configuration.md). It documents top-level extension properties, source-set inclusion, custom rules, nested quality gates, tasks, defaults, and current limitations.

A minimal setup:

```kotlin
viewlint {
    enabled = true
    runOnCheck = true
    failOn = "NEVER"
}
```
