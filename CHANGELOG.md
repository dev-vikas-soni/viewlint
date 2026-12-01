# Changelog

Notable changes to ViewLint are recorded here. Plugin release versions and public SPI versions are separate version streams.

## [1.1.1] — 2026-11-30

### Runtime and dependency stability
- Removed the unnecessary `kotlin-compiler-embeddable` dependency from the plugin runtime classpath.
- Removed unnecessary coupling to Kotlin compiler implementation and internal build-reporting classes.
- Resolved the reported Kotlin 2.3.0 `NoSuchMethodError` involving `GradleBuildPerformanceMetric`.

### Verification
- Added Gradle TestKit consumer integration coverage for Android application-like projects, Android library-like projects, multi-module projects, Java-only projects, and custom ViewLint rules.
- Verified configuration-cache reuse in the integration test suite.
- Verified plugin artifact dependency metadata isolation.

### Preserved functionality
- Built-in rules FF001–FF011.
- Manifest, XML layout, and Jetpack Compose static source analysis.
- Public custom Rule SPI (API version 1.2.0).
- Baselines, quality gates, and Console, JSON, HTML, and SARIF 2.1.0 reports.

## [1.0.0] — First stable release

- Established the stable release line and public plugin coordinates.
- Included the FF001–FF010 static analysis rule set.
- Refined Compose fixed-dimension semantics and the evidence-driven analyzer fixture suite.

## [0.9.0] — Report and prioritization improvements

- Added the interactive HTML report experience and deterministic priority model.

## [0.8.0] — Analyzer improvements

- Improved Compose dimension parsing and context-aware heuristics.

## [0.7.1] — First public release

- Published the Gradle plugin under `io.github.dev-vikas-soni.viewlint`.
- Introduced ten static analysis rules across manifests, XML layouts, and Compose source.
- Added Gradle verification lifecycle integration.

For current usage and limitations, see the [documentation hub](docs/README.md).
