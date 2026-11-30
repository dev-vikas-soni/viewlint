# ViewLint Contributor Onboarding Guide

Welcome to ViewLint! This guide walks you through setting up your local environment, understanding the codebase, running tests, modifying a rule, and submitting your first pull request.

---

## Step 1: Local Environment Setup

1. **Clone the repository**:
   ```bash
   git clone https://github.com/dev-vikas-soni/viewlint.git
   cd viewlint
   ```
2. **Verify Java and Gradle**:
   - Ensure JDK 21 or JDK 25 is installed and active (`java -version`).
   - Use the included Gradle wrapper (`./gradlew`).

3. **Build the project**:
   ```bash
   ./gradlew clean build
   ```

---

## Step 2: Understanding the Architecture

ViewLint is organized into four core Gradle subprojects:
- `:viewlint-api`: Public SPI contract (`ViewlintRule`, `ViewlintRuleProvider`, `ViewlintRuleContext`).
- `:viewlint-core`: Core data models, execution engine, custom rule loader, and report writers.
- `:viewlint-analyzer`: Manifest analyzers, XML layout parser, and Compose analyzers.
- `:viewlint-gradle-plugin`: Gradle extension, task implementation, discovery, and lifecycle integration.

---

## Step 3: Running Tests and Benchmarks

- **Run all unit and functional tests**:
  ```bash
  ./gradlew test
  ```
- **Run the accuracy benchmark suite**:
  ```bash
  ./gradlew :viewlint-analyzer:test --tests com.viewlint.analyzer.benchmark.AccuracyBenchmarkTest
  ```
- **Verify configuration cache compatibility**:
  ```bash
  ./gradlew check --configuration-cache
  ```

---

## Step 4: Practical Walkthrough — Adding a Regression Test

Suppose you are investigating a rule behavior or adding a regression test for FF007.

1. **Locate the Rule Analyzer**:
   Open `viewlint-analyzer/src/main/kotlin/com/viewlint/analyzer/FixedDimensionAnalyzer.kt` (or respective analyzer).
2. **Locate Benchmark / Unit Tests**:
   Open `viewlint-analyzer/src/test/kotlin/com/viewlint/analyzer/benchmark/AccuracyBenchmarkTest.kt` or unit test files under `viewlint-analyzer/src/test/`.
3. **Add Test Fixture**:
   Add positive and negative test cases asserting the exact expected finding (`RuleId`, `Severity`, `Confidence`, and evidence snippet).
4. **Run Tests**:
   ```bash
   ./gradlew test
   ```

---

## Step 5: Opening a Pull Request

1. Create a descriptive feature branch (`git checkout -b feature/my-improvement`).
2. Commit your changes with clear messages following conventional commit guidelines.
3. Verify all tests pass (`./gradlew clean check`).
4. Open a pull request against `main` following the [Pull Request Template](.github/PULL_REQUEST_TEMPLATE.md).
