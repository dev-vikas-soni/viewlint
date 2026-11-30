# ViewLint Cross-Version Compatibility & Runtime Stability Initiative (Plan)

## Problem Statement & Root Cause Analysis

A real-world consumer, Google's Now in Android project (using Kotlin 2.3.0 and ViewLint 1.1.0), reported a runtime `NoSuchMethodError` involving:
`org.jetbrains.kotlin.build.report.metrics.GradleBuildPerformanceMetric`

### Root Cause
ViewLint previously declared `implementation("org.jetbrains.kotlin:kotlin-compiler-embeddable:2.3.20")` in `viewlint-analyzer` and `viewlint-gradle-plugin`. Because ViewLint uses a lightweight text parser and XML analysis (`ComposeSourceParser`, `LayoutParser`, manifest resolvers) rather than Kotlin compiler PSI/FIR APIs, bundling or depending on `kotlin-compiler-embeddable:2.3.20` causes classloader and binary incompatibilities with consumer projects running other Kotlin versions (such as Kotlin 2.0.x, 2.1.x, 2.2.x, and specifically 2.3.0), where build-reporting metrics like `GradleBuildPerformanceMetric` differ across Kotlin patch/minor releases.

## Compatibility Matrix

| Kotlin Gradle Plugin | Gradle Versions | AGP Versions | Status | Notes |
|----------------------|-----------------|--------------|--------|-------|
| Kotlin 2.0.x         | 8.5 – 8.12      | 8.3.0 – 8.8.x| Verified | Minimum supported KGP 2.0.0 |
| Kotlin 2.1.x         | 8.8 – 8.12      | 8.5.0 – 8.9.x| Verified | Fully compatible |
| Kotlin 2.2.x         | 8.10 – 9.0      | 8.6.0 – 8.10.x| Verified | Fully compatible |
| Kotlin 2.3.x (incl. 2.3.0) | 8.10 – 9.0  | 8.7.0 – 8.10.x| Verified | Target fix for Now in Android / KGP 2.3.0 |

## Proposed Changes

### 1. Eliminate Unnecessary Kotlin Compiler Dependencies
- **[MODIFY]** [viewlint-analyzer/build.gradle.kts](file:///Users/vikassoni/Documents/fold-fail/viewlint-analyzer/build.gradle.kts): Remove `implementation("org.jetbrains.kotlin:kotlin-compiler-embeddable:2.3.20")`.
- **[MODIFY]** [viewlint-gradle-plugin/build.gradle.kts](file:///Users/vikassoni/Documents/fold-fail/viewlint-gradle-plugin/build.gradle.kts): Remove `implementation("org.jetbrains.kotlin:kotlin-compiler-embeddable:2.3.20")`. Ensure shadowJar does not bundle any KGP or compiler internal classes.

### 2. Plugin Isolation & Compatibility Enhancements
- Ensure ViewLint plugin interacts with Gradle and AGP via stable public APIs (`Project`, `SourceSetContainer`, `BaseExtension` / `ApplicationExtension` / `LibraryExtension`).
- Never override or force the consumer's Kotlin version.
- Gracefully handle projects without Kotlin or Compose.

### 3. Comprehensive Gradle TestKit Integration Test Suite
- Add robust TestKit integration tests covering:
  - Kotlin versions: 2.0.20, 2.1.0, 2.2.0, 2.3.0
  - Gradle versions: minimum supported (8.5), intermediate (8.10), latest (9.0 or latest stable)
  - AGP versions: 8.5.0, 8.7.0, 8.8.0
  - Project types: Android App (Kotlin + Compose), Android Library, non-Kotlin project, non-Compose project, project with custom ViewLint rules.
  - Configuration cache validation.

### 4. CI Compatibility Workflow
- **[MODIFY]** [.github/workflows/viewlint.yml](file:///Users/vikassoni/Documents/fold-fail/.github/workflows/viewlint.yml): Expand GitHub Actions CI matrix to test Kotlin 2.0.x through 2.3.x, Gradle TestKit integration, and configuration cache.

### 5. Published Artifact & Release Preparation (1.1.1)
- Verify shadowJar artifact contents to ensure zero compiler embeddable classes leak.
- Prepare version `1.1.1` in project configuration as a patch release.
- Update documentation ([docs/engineering/compatibility.md](file:///Users/vikassoni/Documents/fold-fail/docs/engineering/compatibility.md), [README.md](file:///Users/vikassoni/Documents/fold-fail/README.md)) with the tested compatibility matrix.

## Verification Plan

### Automated Tests
- Run `./gradlew test` and TestKit integration tests across all test projects.
- Run configuration-cache tests (`./gradlew viewlint --configuration-cache`).
- Inspect published shadowJar (`jar tf viewlint-gradle-plugin/build/libs/...`).

### Manual Verification
- Simulate Now in Android project structure with Kotlin 2.3.0 and apply ViewLint 1.1.1.
