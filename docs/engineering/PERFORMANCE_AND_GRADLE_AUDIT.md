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

### First recorded baseline — 2026-12-01

**Source commit:** `f5c1ce570fe53a3a76eb09cb51024e3b99860d1f` (main).

**Runner:** GitHub-hosted Ubuntu Linux, amd64, 4 reported processors. Temurin JDK 17.0.21.1 and 21.0.13.1. Each analyzer case used 8 warmups and 30 measured invocations.

| Analyzer | Files | JDK 17 p50/p95 (ms) | JDK 17 p50 allocated (MB) | JDK 21 p50/p95 (ms) | JDK 21 p50 allocated (MB) |
|---|---:|---:|---:|---:|---:|
| FF001 | 1 | 1.44 / 1.85 | 0.465 | 1.06 / 1.56 | 0.448 |
| FF002 | 1 | 1.19 / 1.39 | 0.459 | 0.70 / 1.04 | 0.447 |
| FF011 | 1 | 1.10 / 1.32 | 0.459 | 0.60 / 1.21 | 0.447 |
| FF003 | 7 | 2.19 / 2.64 | 0.870 | 1.39 / 2.13 | 0.850 |
| FF004 | 7 | 2.81 / 4.07 | 1.224 | 1.54 / 2.20 | 1.196 |
| FF005 | 7 | 1.47 / 1.69 | 0.699 | 0.77 / 0.92 | 0.684 |
| FF006 | 7 | 1.89 / 2.29 | 1.222 | 0.85 / 1.36 | 1.196 |
| FF007 | 2 | 5.05 / 7.34 | 1.248 | 2.67 / 3.47 | 1.271 |
| FF008 | 2 | 4.14 / 4.36 | 1.248 | 2.51 / 3.42 | 1.271 |
| FF009 | 2 | 3.84 / 4.15 | 1.223 | 2.33 / 3.87 | 1.273 |
| FF010 | 2 | 2.23 / 2.36 | 1.215 | 2.11 / 2.36 | 1.271 |
| INPUT | 9 | 2.63 / 3.72 | 2.017 | 2.44 / 4.09 | 2.017 |
| ENGINE | 10 | 15.96 / 26.64 | 12.193 | 14.35 / 24.48 | 12.171 |

Allocated MB is decimal MB (bytes / 1,000,000). Latency includes analyzer parsing and file I/O. These are baseline samples, not regression thresholds or a cross-JDK speed claim.

Raw reports:
- [JDK 17 benchmark JSON artifact](https://github.com/dev-vikas-soni/viewlint/actions/runs/46619858209/artifacts/15472440884)
- [JDK 21 benchmark JSON artifact](https://github.com/dev-vikas-soni/viewlint/actions/runs/46619858209/artifacts/15471862590)

Peak RSS and scaling across larger whole-project fixtures remain separate evidence gaps.

## M1 evidence still required

- The first JDK 17 and JDK 21 JSON artifacts are recorded above; repeat runs are still needed to establish runner variance.
- Add a larger pinned project/module fixture or a second corpus size to assess scaling.
- Decide whether a separate process-level peak RSS measurement is required for the M1 exit gate.
- Keep historical Gradle command timings separate from analyzer throughput/allocation figures.

Configuration-cache and Gradle compatibility are covered separately by the current TestKit integration suite.

See [M1 closeout audit](M1_CLOSEOUT_AUDIT.md).
