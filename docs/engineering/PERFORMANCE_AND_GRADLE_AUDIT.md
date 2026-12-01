# Performance and Gradle Integration Audit

This document separates historical measurements from the current reproducible analyzer benchmark. Do not cite historical v0.9.3 / v1.0.0 figures as current 1.1.1 performance or memory baselines.

## Historical measurements

The old report recorded cold and warm Gradle CLI invocation timings on one Apple Silicon / macOS / JDK 21 environment. These timings included Gradle process, daemon, configuration, and test-runner overhead. They did not isolate analyzer throughput in a representative Android application.

The historical report also included a heap snapshot estimate for a synthetic fixture corpus. That figure was not produced by a controlled allocation/peak-RSS profiler and is not a current memory baseline.

## Current Gradle command timing

`benchmarks/run_performance_benchmark.sh` reruns the synthetic `AccuracyBenchmarkTest` suite and reports end-to-end Gradle command durations. It does not isolate analyzer execution or memory. It is retained as a test-command timing utility, not the analyzer benchmark.

## Current in-process analyzer benchmark

The opt-in task `./gradlew :viewlint-analyzer:analyzerPerformanceBenchmark` measures the complete `ViewlintEngine` analysis path over the checked-in pinned external corpus:

- 7 XML resources from Google I/O Schedule, Architecture Components samples, and Sunflower.
- 2 Kotlin/Compose source files from Now in Android and Sunflower.
- All registered analyzers (FF001–FF011 plus the non-FF INPUT diagnostic); manifest inputs are not included.
- 25 warmup analyses followed by 100 measured analyses.
- Latency p50/p95 and throughput derived from p50 latency.
- JVM current-thread allocated bytes p50/mean when `com.sun.management.ThreadMXBean` allocation tracking is available.

The benchmark asserts deterministic findings across warmup and measurement iterations. It does not impose machine-dependent performance thresholds.

CI runs this benchmark on `ubuntu-24.04` with Temurin JDK 21 and uploads the console report as a 30-day artifact named `viewlint-analyzer-performance-<commit>`. The runner records the commit, Java version, OS/architecture, processor count, and max heap.

### Measurement limitations

- The corpus is a curated source subset, not a full Android application or statistically representative project sample.
- The measured path includes repeated parsing performed by the current rule implementations; it represents the current end-to-end engine path, not isolated parser microbenchmarks.
- Current-thread allocated bytes exclude native allocations, allocations on other threads, and peak resident memory (RSS).
- The benchmark does not include manifest analysis, Gradle plugin configuration/task overhead, Android compilation, emulator execution, or runtime UI measurement.
- Results are specific to the recorded runner environment and commit. Compare only runs with matching environment and corpus revisions.

A current baseline must be recorded from the CI artifact before M1 can claim measured throughput/allocation evidence. Peak RSS and scaling across larger whole-project fixtures remain separate evidence gaps.

## M1 evidence still required

- Capture and document the first successful in-process benchmark artifact and exact environment.
- Add a larger pinned project/module fixture or a second corpus size to assess scaling.
- Decide whether a separate process-level peak RSS measurement is required for the M1 exit gate.
- Keep historical Gradle command timings separate from analyzer throughput/allocation figures.

Configuration-cache and Gradle compatibility are covered separately by the current TestKit integration suite.

See [M1 closeout audit](M1_CLOSEOUT_AUDIT.md).
