# Accuracy benchmark

The authoritative benchmark is the executable test suite at `viewlint-analyzer/src/test/kotlin/com/viewlint/analyzer/benchmark/AccuracyBenchmarkTest.kt`.

Older revisions of this document contained a hand-maintained 20-fixture table and 100% precision/recall statements. Those figures should not be treated as current release-wide accuracy claims. The checked-in test corpus has evolved, and synthetic fixtures do not represent a statistically sampled set of real Android projects.

Run the current fixture suite:

```bash
./gradlew :viewlint-analyzer:test --tests "com.viewlint.analyzer.benchmark.AccuracyBenchmarkTest"
```

The suite is a regression test against known cases. It is not proof of production-wide precision, recall, or runtime adaptive UI correctness. See [benchmark methodology](benchmark-methodology.md).
