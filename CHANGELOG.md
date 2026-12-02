# Changelog

Notable changes to ViewLint are recorded here. Plugin release versions and public SPI versions are separate version streams.

## [2.0.0] — 2026-12-02

### Gradle task architecture and quality-gate isolation
- Separated analysis/report generation from quality-gate policy evaluation.
- Added deterministic, versioned quality-gate input artifacts produced by analysis tasks.
- Dedicated project and Android variant gate tasks now own policy evaluation and gate-result artifacts.
- Aggregate Android quality-gate evaluation consumes variant results and reports variant-qualified failures.
- `viewlintReport` generates reports without evaluating or enforcing quality-gate policy.
- `viewlint` remains the lifecycle entry point for analysis followed by quality-gate enforcement.

### Production readiness
- Hardened task output ownership and Android variant isolation.
- Expanded Gradle TestKit coverage for report-only behavior, gate enforcement, configuration-cache reuse, parallel multi-module execution, and UP-TO-DATE behavior.
- Validated selected Android consumer combinations across application/library variants and supported test JDKs; see the compatibility matrix for exact tested points.
- Re-executed FF001–FF011 acceptance fixtures and documented human review of rule recommendations and limitations.
- Added deterministic JSON, HTML, and SARIF report golden fixtures.
- Updated release, migration, and contributor documentation.

### Runtime and evidence boundary
- Runtime, visual verification, and reusable CI runtime capabilities remain explicitly opt-in and require configured emulator infrastructure.
- Emulator-backed execution is environment-dependent; static CI success does not imply runtime acceptance.
- No claim of universal adaptive-UI correctness or production-wide rule precision/recall is made.

### Publication
- Published plugin ID `io.github.dev-vikas-soni.viewlint` at version `2.0.0` to the Gradle Plugin Portal.
- Created and pushed annotated Git tag `v2.0.0`.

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
