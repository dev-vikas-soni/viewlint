# Performance and Gradle Integration Audit

This document separates historical measurements from the current reproducible analyzer benchmark. Do not cite historical v0.9.3 / v1.0.0 figures as current 1.1.1 performance or memory baselines.

## Historical measurements

The old report recorded cold and warm Gradle CLI invocation timings on one Apple Silicon / macOS / JDK 21 environment. These timings included Gradle process, daemon, configuration, and test-runner overhead. They did not isolate analyzer throughput in a representative Android application.

The historical report also included a heap snapshot estimate for a synthetic fixture corpus. That figure was not produced by a controlled allocation/peak-RSS profiler and is not a current memory baseline.

## Current Gradle command timing

`benchmarks/run_performance_benchmark.sh` reruns the synthetic `AccuracyBenchmarkTest` suite and reports end-to-end Gradle command durations. It does not isolate analyzer execution or memory. It is retained as a test-command timing utility, not the analyzer benchmark.

## Current analyzer throughput and allocation benchmark

`benchmarks/run_analyzer_benchmark.sh` runs `AnalyzerPerformanceBenchmarkTest` against the checked-in pinned external corpus. The benchmark measures individual analyzers and the complete `ViewlintEngine` path:

- Manifest analyzers FF001, FF002, and FF011 use a generated, deterministic manifest fixture.
- XML analyzers FF003–FF006 use 7 XML resources from Google I/O Schedule, Architecture Components samples, and Sunflower.
- Compose analyzers FF007–FF010 use 2 Kotlin sources from Now in Android and Sunflower.
- The non-FF `INPUT` diagnostic is measured across all 7 XML and 2 Kotlin inputs.
- The `ENGINE` case runs the full default registry against the combined manifest, XML, and Compose context.
- Each case has 8 warmup iterations and 30 measured invocations.
- Reports per-case latency p50/p95, files-per-second at p50, and current-thread allocated bytes p50/p95 when the JDK exposes the metric.

The JSON report is written to `viewlint-analyzer/build/reports/viewlint/m1-analyzer-benchmark.json`. CI runs the benchmark as part of the test suite on Temurin JDK 17 and 21 and uploads a separate report artifact for each matrix job. The report records commit, Java version, OS, architecture, processor count, iteration counts, and allocation-measurement availability.

### Measurement limitations

- The corpus is a curated source subset, not a full scan of the four upstream projects or a statistically representative project sample.
- Timing includes analyzer parsing and source-file I/O. It is analyzer invocation throughput, not isolated parser micro-operations.
- The manifest case is a deterministic synthetic fixture; the pinned external corpus does not currently include an adjudicated production manifest sample.
- Current-thread allocated bytes measure allocation volume, not retained heap, allocations on other threads, native allocations, or process peak RSS.
- The benchmark does not include Gradle plugin configuration/task overhead, Android compilation, emulator execution, or runtime UI measurement.
- Results are specific to the recorded runner environment and commit. Compare only runs with matching environment and corpus revisions.

The first successful report artifact should be retained as the initial current baseline. Peak RSS and scaling across larger whole-project fixtures remain separate evidence gaps.

## M1 evidence still required

- Record and review the first successful JSON artifact from both JDK matrix jobs.
- Compare JDK 17 and JDK 21 results without treating small runner differences as regressions.
- Add a larger pinned project/module fixture or a second corpus size to assess scaling.
- Decide whether a separate process-level peak RSS measurement is required for the M1 exit gate.
- Keep historical Gradle command timings separate from analyzer throughput/allocation figures.

Configuration-cache and Gradle compatibility are covered separately by the current TestKit integration suite.

See [M1 closeout audit](M1_CLOSEOUT_AUDIT.md).
