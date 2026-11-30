# ViewLint Architecture Documentation Hub

Welcome to the ViewLint Architecture documentation. This hub provides a deep dive into the static analysis engine, module structure, parsing pipelines, platform intelligence, and Gradle integration.

---

## 🏛️ Subsystem Navigation

| Document | Focus Area | Description |
| :--- | :--- | :--- |
| **[Overview](OVERVIEW.md)** | System Design | High-level overview of ViewLint's static analysis architecture and design principles. |
| **[Modules](MODULES.md)** | Multi-Project Layout | Responsibilities and dependencies of `viewlint-api`, `viewlint-core`, `viewlint-analyzer`, and `viewlint-gradle-plugin`. |
| **[Analysis Pipeline](ANALYSIS_PIPELINE.md)** | Execution Flow | How source discovery, parsing, rule execution, and finding aggregation work. |
| **[Compose Analysis](COMPOSE_ANALYSIS.md)** | Kotlin / Compose | Parsing `@Composable` functions, modifier chains, dimension extraction, and semantic heuristics. |
| **[Platform Context](PLATFORM_CONTEXT.md)** | Android Platform | Android 16 (API 36) and Android 17 (API 37) large-screen behavior overrides and evidence resolution. |
| **[Finding Model](FINDING_MODEL.md)** | Data Records | Structure of `ViewlintFinding`, Severity, Confidence, Priority computation, and deduplication. |
| **[Rule Registry](RULE_REGISTRY.md)** | Built-in Rules | Registry and execution model for official rules FF001–FF011. |
| **[Custom Rule SPI](CUSTOM_RULE_SPI.md)** | Extensibility | Using `viewlint-api`, `ViewlintRuleProvider`, and Java `ServiceLoader` for custom organization rules. |
| **[Reporting & Baselines](REPORTING.md)** | Outputs & Debt | Console, JSON, HTML, SARIF report writers, and baseline suppression. |
| **[Gradle Integration](GRADLE_INTEGRATION.md)** | Build Lifecycle | AGP platform metadata resolution, task wiring, and configuration cache compliance. |

---

## Architecture Principles

1. **Evidence-Driven Diagnostics**: Every finding points to an exact file, line number, and code snippet.
2. **Zero False Positives on Inputs & Small Elements**: Semantic heuristics exempt small elements, touch targets, and input surfaces (OTP fields).
3. **Deterministic Execution**: Findings are sorted deterministically by rule ID, file path, and line number.
4. **Configuration Cache Compatibility**: Gradle tasks utilize lazy properties to ensure zero configuration cache violations.
