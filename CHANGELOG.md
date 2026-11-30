# Changelog

All notable changes to ViewLint will be documented in this file.

## [1.1.0] — Unreleased (Upcoming Public Release)

*Note: Internal development milestones (1.2.0, 1.3.0, 1.4.0, and 1.4.1) represent internal development iterations leading up to this public release and were not published releases.*

### Added
- **FF011 Resizability Compatibility Rule**: Added new rule `FF011` (`ResizabilityCompatibilityAnalyzer`) detecting explicit non-resizable activity declarations (`android:resizeableActivity="false"`).
- **PlatformContext & Evidence-Based Metadata**: Introduced `PlatformContext` in `viewlint-core` with nullable, evidence-backed fields (`targetSdk`, `compileSdk`, `isGame`, `compatibilityOptOut`) and resolution tracking (`AGP_VARIANT`, `MANIFEST`, `UNRESOLVED`).
- **Android 16 (API 36) & Android 17 (API 37) Support**: Modeled platform behavior overrides on displays with smallest width $\ge 600\text{dp}$.
  - On API 36+, orientation, aspect ratio, and resizability restrictions are ignored by the OS on large displays ($sw \ge 600\text{dp}$) unless opted out via `PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY` or for games (`android:appCategory="game"`).
  - On API 37+, orientation, aspect ratio, and resizability restrictions are permanently ignored on large displays ($sw \ge 600\text{dp}$), and temporary opt-out capabilities are removed by the platform.
- **Gradle Source-Set Controls**: Added new DSL support (`viewlint { sourceSets { includeTests.set(true) ... } }`) to control whether test, sample, demo, and benchmark sources are included in static analysis.

### Improved
- **FF007 Arbitrary Threshold Removal & Semantic Precision**: Removed arbitrary universal 150dp threshold-based classification in favor of robust semantic evidence (component role, axis, parent constraints, scroll mitigation, and modifier chains).
- **Legitimate Component & OtpTextField Handling**: Enhanced leaf component and input surface recognition so that `OtpTextField`, character cells, and touch targets are correctly classified without false positives.
- **FF009 Duplicate Findings Elimination**: Implemented architectural deduplication in `ViewlintEngine` and analyzer layers to guarantee zero duplicate findings for shared or multi-path parsed components.
- **Cross-File Composable Relationships & State Holders**: Distinguished state-holder functions (`rememberNiaAppState`) from layout containers and recognized delegated adaptive behavior across files.
- **47-Fixture Evidence-Driven Benchmark Suite**: Expanded accuracy benchmark test suite to 47 fixtures with 100% precision and 100% recall.

### Developer Experience & Architecture
- **Public Rule SPI (`viewlint-api`)**: Maintained independent API compatibility version `1.2.0` for custom rule providers.
- **Configuration Cache Compliance**: Full support for Gradle configuration cache across all multi-module builds and tasks.

### Documentation
- **Comprehensive Documentation Audit**: Created `docs/engineering/DOCUMENTATION_AUDIT.md`, `docs/CONTRIBUTOR_ONBOARDING.md`, unified architecture documentation under `docs/architecture/README.md`, and standardized rule catalog docs (FF001–FF011).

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
