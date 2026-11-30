# Changelog

All notable changes to ViewLint will be documented in this file.

## [1.1.1] — 2026-11-30

### Runtime stability
- Removed unnecessary `kotlin-compiler-embeddable` dependencies from the runtime classpath.
- Eliminated unnecessary coupling to Kotlin compiler implementation and internal build-reporting classes.
- Addressed and resolved the reported Kotlin 2.3.0 `NoSuchMethodError` (`GradleBuildPerformanceMetric`).

### Compatibility
- Added robust Gradle TestKit consumer integration coverage.
- Tested across Android applications, Android libraries, multi-module projects, Java-only projects, and custom ViewLint rules.
- Verified configuration-cache reuse and plugin artifact dependency metadata isolation.
- Refer to [compatibility.md](docs/engineering/compatibility.md) for exact verified combinations.

### Regression protection
- Preserved rules FF001–FF011.
- Preserved manifest, XML layout, and Jetpack Compose static analysis pipelines.
- Preserved custom Rule SPI (`viewlint-api`) binary compatibility (`1.2.0`).
- Preserved baselines, quality gates, and multi-format report generation (Console, JSON, HTML, SARIF 2.1.0).

---

## [1.0.0] — Previously Published Release

### Highlights
- **First Stable Production Launch**: ViewLint 1.0.0 certified for production deployment across Android Gradle builds, CI/CD pipelines, and multi-module repositories.
- **Stable Public API Freeze**: Guaranteed API stability for Gradle plugin extensions, tasks, and report formats (Console, JSON, HTML, SARIF 2.1.0).
- **FF007 Semantic Soundness Unification**: Refined scrollable ancestors and internal scroll mitigation handling for fixed-height child cards.
- **45-Fixture Evidence-Driven Benchmark Suite**: Reconciled all 45 test fixtures in `AccuracyBenchmarkTest.kt` asserting exact Rule ID, Severity, Confidence, Evidence substring, and Line number.

---

## [0.9.0] — Modern Light Theme Report & Priority Engine Upgrade

### Highlights
- **Modern Light Theme HTML Report**: Complete light theme redesign with crisp Slate typography (`#0F172A`), soft off-white canvas (`#F8FAFC`), white card surfaces, soft pastel badges, sticky interactive filter/search controls bar, and Top Adaptive Risks dashboard.
- **Deterministic Priority Model**: Added `Priority` (`CRITICAL`, `HIGH`, `MEDIUM`, `LOW`) computed deterministically from `Severity` and `Confidence`.

---

## [0.8.0] — Analyzer Precision & Report Intelligence Upgrade

### Highlights
- **Context-Aware Compose Dimension Analysis (FF007)**: Added numeric `dp` value parsing, component-role awareness, range modifier handling (`widthIn`/`heightIn` min bounds).
- **Top Adaptive Risks Dashboard**: Redesigned HTML report header featuring a prioritized Top Adaptive Risks dashboard.

---

## [0.7.1] — Official First Public Release

### Highlights
- **First Public Viewlint Release**: Official public launch of Viewlint (`io.github.dev-vikas-soni.viewlint` Gradle plugin ID, `com.viewlint` package namespace).
- **Ten Adaptive UI Static-Analysis Rules**: Full support for rules FF001–FF010 auditing Android Manifests, XML Layout resources, and Jetpack Compose `@Composable` functions.
- **Gradle Lifecycle Integration**: Automatic wiring into `./gradlew check` standard verification lifecycle.
