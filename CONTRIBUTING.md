# Contributing to ViewLint

Thank you for your interest in contributing to ViewLint! We welcome contributions from Android developers, Kotlin engineers, Gradle plugin authors, static analysis specialists, and technical writers.

---

## 🚀 Before Opening an Issue
Before filing a new bug report or feature request, please search existing [GitHub Issues](https://github.com/dev-vikas-soni/viewlint/issues) and discussions to see if your concern has already been addressed.

---

## 🐛 Reporting Bugs
When reporting a bug, please include:
- **ViewLint Version**: (e.g., `1.1.1`)
- **Gradle Version**: (e.g., `8.5`)
- **Android Gradle Plugin (AGP) Version**: (e.g., `8.3.0`)
- **Kotlin Version**: (e.g., `2.0.21`)
- **Project Structure**: (Multi-module vs single-module)
- **Minimal Reproduction Code**: A concise code snippet or sample fixture demonstrating the issue.
- **Expected vs. Actual Result**.

> [!IMPORTANT]
> **Never upload proprietary application source code or sensitive credentials.** Always create isolated test fixtures or minimal reproduction projects when reporting issues.

---

## 💡 Proposing New Rules
1. **Rule ID Conventions**: Built-in rules use the `FF` prefix (e.g., `FF012`). The `FF` namespace is reserved for official ViewLint rules. Third-party developers should use custom organization prefixes via the Custom Rule SPI.
2. **Metadata**: Define clear rule ID, title, description, category, default severity (`INFO`, `WARNING`, `ERROR`), and confidence (`LOW`, `MEDIUM`, `HIGH`).
3. **Test Fixtures**: Every new rule must include both positive (triggering violations) and negative (compliant) unit test fixtures.
4. **False-Positive Analysis**: Document potential false-positive scenarios and remediation guidance.
5. **Documentation**: Add a dedicated markdown file under `docs/rules/FFXXX.md` adhering to the 12-point structure.

---

## 🛠️ Local Development Setup

Prerequisites:
- **Java Development Kit**: JDK 21 or JDK 25.
- **Gradle**: Gradle 9.5.0 (via included `./gradlew wrapper`).

Clone and build the repository locally:

```bash
git clone https://github.com/dev-vikas-soni/viewlint.git
cd viewlint
./gradlew clean build
./gradlew check
./gradlew check --configuration-cache
```

---

## 🏛️ Module Ownership & Responsibilities

- **`:viewlint-api`**: Public Rule SPI (`ViewlintRule`, `ViewlintRuleProvider`, `ViewlintRuleContext`, metadata contracts, and version compatibility metadata).
- **`:viewlint-core`**: Core data models (`ViewlintFinding`, `Severity`, `Confidence`), execution engine (`ViewlintEngine`), custom rule loader (`CustomRuleLoader`), platform context (`PlatformContext`), and report writers (`JsonReportWriter`, `HtmlReportWriter`, `SarifReportWriter`, `ViewlintBaseline`).
- **`:viewlint-analyzer`**: Manifest analyzers (`ManifestPlatformResolver`, FF001, FF002, FF011), XML layout parser (`LayoutParser`) & analyzers (FF003–FF006), and Compose source parser & analyzers (FF007–FF010).
- **`:viewlint-gradle-plugin`**: Gradle extension, task implementation (`ViewlintTask`), resource discovery, platform resolution adapters, configuration cache wiring, and verification lifecycle integration.
- **`:samples:custom-rules`**: Reference implementation of custom organization rules using the ViewLint Custom Rule SPI.

---

## 🧪 Testing Requirements
- **Unit Tests**: Ensure all analyzer and engine unit tests pass.
- **Benchmark Suite**: Run accuracy benchmarks when modifying rule semantics:
  ```bash
  ./gradlew :viewlint-analyzer:test --tests com.viewlint.analyzer.benchmark.AccuracyBenchmarkTest
  ```
- **Configuration Cache**: Verify that task changes remain fully configuration-cache compatible (`./gradlew check --configuration-cache`).

---

## 📋 Pull Request Checklist
- [ ] Changes are scoped and well-described.
- [ ] Unit tests (positive and negative) included for any new rules or bug fixes.
- [ ] Architecture and rule documentation updated where applicable.
- [ ] All CI checks and Gradle verification tasks pass successfully (`./gradlew clean check`).
- [ ] No breaking public API changes without prior discussion.
- [ ] No unrelated formatting changes in untouched files.

---

## 👋 First-Time Contributors
Looking for where to start? Check out issues labeled `good-first-issue` or `help-wanted` on GitHub, or read our [Contributor Onboarding Guide](docs/CONTRIBUTOR_ONBOARDING.md).
