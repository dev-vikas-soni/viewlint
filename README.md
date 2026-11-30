# ViewLint — Evidence-Backed Adaptive UI Auditor for Android

[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/io.github.dev-vikas-soni.viewlint)](https://plugins.gradle.org/plugin/io.github.dev-vikas-soni.viewlint)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)
[![Build Status](https://img.shields.io/badge/build-passing-brightgreen.svg)]()

> **Evidence-backed adaptive UI diagnostics for Android XML and Jetpack Compose.**

ViewLint is a static analysis tool for Android adaptive UI. It helps teams identify layout and platform compatibility risks across phones, tablets, foldables, and resizable windows before they become production problems.

---

## 📱 Visual Introduction & Execution Example

> [!NOTE]
> ViewLint generates machine-readable JSON, OASIS SARIF 2.1.0 for GitHub Code Scanning, and interactive light/dark HTML diagnostic reports in `build/reports/viewlint/`. Below is a representative terminal execution and visual report summary.

```
Viewlint — Android Adaptive Quality Auditor
============================================

[WARNING] FF007: Composable uses hardcoded dimensions
File: app/src/main/java/com/example/HomeScreen.kt
Evidence: width(340.dp)
Message: Composable 'MainCard' uses a fixed 340dp width ('width(340.dp)') on a layout region without detectable adaptive handling.
Confidence: HIGH
Remediation: Review whether 'MainCard' needs to expand across foldables, tablets, or split-screen windows. Consider using flexible modifiers (fillMaxWidth, weight) or adapting to WindowSizeClass.

--------------------------------------------
Analysis complete. Findings: 1
--------------------------------------------
```

---

## 🎯 Why ViewLint Exists

Modern Android applications run across a vast continuum of form factors — from compact foldable outer screens ($300\text{dp}$) to expanded inner displays ($600-840\text{dp}$), tablets, Chromebooks, and freeform multi-window environments.

Traditional layout code often contains subtle rigid assumptions:
- **Hardcoded Dimensions**: Rigid dp widths or heights locking component boundaries on wide displays.
- **Orientation Restrictions**: Fixed screen orientation locks causing unnecessary letterboxing on foldables.
- **Aspect Ratio Bounds**: Pillarboxing triggered by rigid aspect ratio constraints.
- **Non-Resizable Activities**: Activities explicitly disabling window resizability (`resizeableActivity="false"`).
- **Modifier Chains**: Compose modifier combinations locking both width and height simultaneously.
- **Missing Adaptive Layouts**: Complex screens lacking `WindowSizeClass` or `BoxWithConstraints` handling.
- **CI Visibility**: Lack of automated regression detection for adaptive UI risks during builds.

---

## ⚡ Feature Overview

- **Platform Compatibility Analysis**: Intelligent evaluation of Android 16 (API 36) and Android 17 (API 37) large-screen behavior rules ($sw \ge 600\text{dp}$).
- **XML & Compose Static Analysis**: Audits legacy XML layouts (`res/layout*`), manifest configurations (`AndroidManifest.xml`), and modern Jetpack Compose code (`.kt`).
- **Semantic Heuristic Engine**: Differentiates content containers, input surfaces (OTP cells/fields), and leaf graphic elements to eliminate false positives.
- **Custom Rule SPI**: Extensible architecture allowing teams to write custom organization rules using the public `viewlint-api` library and Java `ServiceLoader`.
- **Quality Gates & Baselines**: Enforce build failure thresholds (`NEVER`, `ERROR`, `WARNING`, `NEW`) and suppress legacy technical debt using baseline files.
- **Multi-Format Reporting**: Export reports in Console, JSON (`viewlint-report.json`), HTML (`viewlint-report.html`), and OASIS SARIF 2.1.0 (`viewlint-report.sarif`).
- **Source-Set Flexibility**: Configurable control over production vs. test, sample, and benchmark source inclusion.
- **Configuration Cache Compliant**: Fully compatible with Gradle configuration cache and multi-module builds.

---

## 📋 Supported Rules (FF001 – FF011)

| Rule ID | Name | Category | Default Severity | Confidence | Target Constructs |
| :--- | :--- | :--- | :--- | :--- | :--- |
| [**FF001**](docs/rules/FF001.md) | Activity orientation is restricted | Manifest | `WARNING` / `INFO` | `MEDIUM` / `HIGH` | `<activity android:screenOrientation>` |
| [**FF002**](docs/rules/FF002.md) | Activity aspect ratio is restricted | Manifest | `WARNING` / `INFO` | `MEDIUM` / `HIGH` | `<activity android:maxAspectRatio / minAspectRatio>` |
| [**FF003**](docs/rules/FF003.md) | Root layout has fixed width | XML Layout | `WARNING` | `MEDIUM` | Root `<View android:layout_width="...dp">` |
| [**FF004**](docs/rules/FF004.md) | Fixed large inner dimensions | XML Layout | `INFO` | `LOW` | Inner `<View android:layout_width/height=">=300dp">` |
| [**FF005**](docs/rules/FF005.md) | Complex layout lacks adaptive variants | XML Layout | `INFO` | `LOW` | Complex XML layout (>15 nodes) without `-w600dp` / `-sw600dp` |
| [**FF006**](docs/rules/FF006.md) | AbsoluteLayout or absolute coordinates | XML Layout | `WARNING` | `HIGH` / `MEDIUM` | `<AbsoluteLayout>` or `layout_x`/`layout_y` |
| [**FF007**](docs/rules/FF007.md) | Composable uses hardcoded dimensions | Compose | `WARNING` | `HIGH` / `MEDIUM` | `Modifier.width(...)`, `.height(...)`, `.size(...)` |
| [**FF008**](docs/rules/FF008.md) | Composable uses restrictive required size | Compose | `WARNING` / `INFO` | `HIGH` / `LOW` | `Modifier.requiredWidth(...)`, `.requiredHeight(...)` |
| [**FF009**](docs/rules/FF009.md) | Missing adaptive layout handling | Compose | `INFO` | `LOW` | Screen composable without `WindowSizeClass` or `BoxWithConstraints` |
| [**FF010**](docs/rules/FF010.md) | Restrictive modifier chain combination | Compose | `WARNING` | `HIGH` / `MEDIUM` | Modifier chain combining fixed width & height |
| [**FF011**](docs/rules/FF011.md) | Activity window resizability is disabled | Manifest | `WARNING` / `INFO` | `HIGH` | `<activity android:resizeableActivity="false">` |

---

## 📦 Installation & Setup

Apply the plugin in your root or module `build.gradle.kts`:

### Kotlin DSL
```kotlin
plugins {
    id("io.github.dev-vikas-soni.viewlint") version "1.1.1"
}
```

### Groovy DSL
```groovy
plugins {
    id 'io.github.dev-vikas-soni.viewlint' version '1.1.1'
}
```

---

## ⚙️ Basic Configuration

Add the extension block to configure thresholds, report formats, baselines, and source sets:

```kotlin
viewlint {
    // Enable or disable plugin execution
    enabled.set(true)

    // Automatically wire into ./gradlew check verification lifecycle
    runOnCheck.set(true)

    // Build failure threshold (Options: NEVER, ERROR, WARNING, NEW)
    failOn.set("WARNING")

    // Output report formats (Options: console, json, html, sarif)
    reportFormats.set(listOf("console", "json", "html", "sarif"))

    // Optional baseline file for suppressing existing findings
    baselineFile.set(file("config/viewlint-baseline.txt"))

    // Source set controls
    sourceSets {
        includeTests.set(false)
    }
}
```

Run the audit task directly:
```bash
./gradlew viewlint
```

---

## 📊 Reports & Baseline Management

### Generated Reports
ViewLint outputs reports to `build/reports/viewlint/`:
- **HTML Report (`viewlint-report.html`)**: Interactive visual dashboard featuring search, filtering, severity/confidence badges, and Top Adaptive Risks ranking.
- **JSON Report (`viewlint-report.json`)**: Structured machine-readable schema for custom CI tooling.
- **SARIF Report (`viewlint-report.sarif`)**: OASIS SARIF 2.1.0 format natively accepted by GitHub Code Scanning.

### Baseline Adoption
To adopt ViewLint on an existing codebase without immediate build failures:
```kotlin
viewlint {
    failOn.set("NEW")
    baselineFile.set(file("viewlint-baseline.txt"))
}
```
Run `./gradlew viewlint` to generate the initial baseline recording existing debt. Subsequent builds only fail when **new** adaptive risks are introduced.

---

## 🏛️ Architecture Overview

ViewLint is structured as a modular multi-project Gradle build:
- [`viewlint-api`](docs/architecture/README.md#public-rule-api-viewlint-api): Public SPI contract (`ViewlintRule`, `ViewlintRuleProvider`, `ViewlintRuleContext`).
- [`viewlint-core`](docs/architecture/README.md#core-architecture-viewlint-core): Core data models, execution engine, custom rule loader, and reporting writers.
- [`viewlint-analyzer`](docs/architecture/README.md#analyzer-architecture-viewlint-analyzer): Manifest resolvers, XML layout parser, and Jetpack Compose analyzers.
- [`viewlint-gradle-plugin`](docs/architecture/README.md#gradle-plugin-task-execution-viewlint-gradle-plugin): Gradle extension, task implementation, discovery, and configuration cache compliance.

For detailed subsystem documentation, see [Architecture Documentation Hub](docs/architecture/README.md).

---

## 🤝 Contribution & Community

We welcome contributions from Android developers, Kotlin engineers, Gradle plugin authors, and technical writers!

- **Contributing Guide**: Read [CONTRIBUTING.md](CONTRIBUTING.md) and [Contributor Onboarding](docs/CONTRIBUTOR_ONBOARDING.md).
- **Development Setup**: Follow instructions in [Development Setup](docs/contributing/development-setup.md).
- **Code of Conduct**: Please review [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).
- **Security Policy**: Report vulnerabilities privately as outlined in [SECURITY.md](SECURITY.md).
- **Issue Tracker**: Open bug reports or feature requests via [GitHub Issues](https://github.com/dev-vikas-soni/viewlint/issues).

---

## 🗺️ Roadmap

- **Implemented (v1.1.1)**:
  - FF001–FF011 rule coverage.
  - Android 16 & 17 platform intelligence (`PlatformContext`).
  - Custom Rule SPI & service loader.
  - HTML, JSON, SARIF reports & baselines.
- **In Progress / Planned**:
  - Additional Compose modifier combination heuristics.
  - Advanced multi-module aggregation reports.
  - Enhanced IDE lint inspection integration.

---

## 📄 License

ViewLint is released under the [Apache License 2.0](LICENSE).
