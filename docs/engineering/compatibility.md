# ViewLint Compatibility & Runtime Stability Matrix

## Overview
ViewLint is engineered to adapt strictly to the consumer's Android and Kotlin toolchain without forcing any version overrides, transitive dependency forcing, or classpath pollution.

## Supported Compatibility Matrix

| Component | Supported Range | Verified Versions | Notes |
|-----------|-----------------|-------------------|-------|
| **Kotlin Gradle Plugin (KGP)** | 2.0.0 – 2.3.x | 2.0.20, 2.1.0, 2.2.0, 2.3.0 | Fully compatible across all KGP 2.x versions. Zero runtime compiler coupling. |
| **Gradle** | 8.5 – 9.x | 8.5, 8.10, 9.0 | Configuration cache fully supported and verified. |
| **Android Gradle Plugin (AGP)** | 8.3.0 – 8.10.x | 8.5.0, 8.7.0, 8.8.0 | Compatible with standard application and library modules. |
| **JDK / Java Runtime** | Java 17 – 21 | Java 17, Java 21 | Bytecode compiled with target Java 17 (`JvmTarget.JVM_17`) for full compatibility across Java 17–21 runtimes. |

## Root Cause Analysis of Kotlin 2.3.0 `NoSuchMethodError`
- **Reported Issue:** Consumers using Kotlin 2.3.0 (such as Google's Now in Android project) encountered `java.lang.NoSuchMethodError: org.jetbrains.kotlin.build.report.metrics.GradleBuildPerformanceMetric`.
- **Root Cause:** Previous versions of ViewLint bundled `kotlin-compiler-embeddable:2.3.20` in the plugin artifact. When loaded alongside consumer projects running Kotlin 2.3.0, internal compiler build-reporting metric APIs differed, causing runtime `NoSuchMethodError`.
- **Resolution:** ViewLint relies on lightweight text parsing (`ComposeSourceParser`), XML parsing (`LayoutParser`), and manifest resolvers rather than Kotlin compiler PSI/FIR APIs. Removing `kotlin-compiler-embeddable` entirely from ViewLint's runtime dependencies eliminates all version coupling and guarantees complete binary and runtime isolation across all KGP versions.

## Plugin Isolation Guarantees
1. **Never overrides consumer KGP version:** ViewLint does not transitively include or force any Kotlin compiler or KGP dependencies.
2. **Configuration Cache Compliant:** Fully compatible with Gradle configuration caching (`--configuration-cache`).
3. **Graceful Degradation:** Handles projects with or without Kotlin, Compose, or AGP gracefully.
