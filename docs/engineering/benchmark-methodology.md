# Analyzer benchmark methodology

ViewLint includes an executable analyzer fixture suite in `viewlint-analyzer/src/test`. The benchmark evaluates expected rule matches against synthetic Kotlin, XML, and manifest fixtures and checks properties such as rule ID, severity, confidence, evidence, and source line.

## What the benchmark tells you

It can detect regressions against the checked-in fixture corpus. It is useful for validating known positive and negative examples and preserving expected rule behavior.

## What it does not tell you

- It does not measure accuracy on a representative sample of production Android applications.
- It does not prove universal precision or recall.
- It does not validate actual device rendering or runtime behavior.
- Fixture count and metrics are meaningful only with the exact test revision and fixture definitions.

Run the suite with:

```bash
./gradlew :viewlint-analyzer:test --tests "com.viewlint.analyzer.benchmark.AccuracyBenchmarkTest"
```

When adding fixtures, record the expected result and why it is considered ground truth. Include boundary cases and ensure that the test fails when the rule emits the wrong severity, confidence, evidence, or line.
