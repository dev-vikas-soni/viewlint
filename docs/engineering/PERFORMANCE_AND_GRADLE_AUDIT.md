# Historical Performance and Gradle Integration Audit

This document preserves measurements and observations from an earlier ViewLint v0.9.3 / v1.0.0 development environment. They are **not current 1.1.1 performance or memory baselines** and must not be cited as such.

## Historical measurements

The old report recorded cold and warm Gradle CLI invocation timings on one Apple Silicon / macOS / JDK 21 environment. These timings included Gradle process, daemon, configuration, and test-runner overhead. They did not isolate analyzer throughput in a representative Android application.

The historical report also included a heap snapshot estimate for a synthetic fixture corpus. That figure was not produced by a controlled allocation/peak-RSS profiler and is not a current memory baseline.

## Current benchmark script limitation

The benchmarks/run_performance_benchmark.sh script reruns the synthetic AccuracyBenchmarkTest suite and reports end-to-end Gradle command durations. It does not currently:

- measure per-file or per-module analyzer throughput,
- separate configuration and task execution time,
- profile peak RSS or allocation rate,
- benchmark a pinned, representative external Android project,
- report scaling against source-file/layout counts.

Therefore its output is useful as a repeatable test-command timing, not a complete analyzer performance benchmark.

## M1 evidence still required

A current baseline should pin the machine, OS, JDK, Gradle, plugin commit, and corpus revisions; include cold and warm runs; isolate analyzer execution where possible; report p50/p95; and measure memory with a documented profiler or process metric. The corpus should include both XML and Compose and more than one project size.

Configuration-cache and Gradle compatibility are covered separately by the current TestKit integration suite. Historical timing values should not be treated as current release claims.

See [M1 closeout audit](M1_CLOSEOUT_AUDIT.md).