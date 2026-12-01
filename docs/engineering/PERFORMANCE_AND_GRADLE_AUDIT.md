# Performance and Gradle Integration Audit

This document separates historical measurements from the current reproducible analyzer benchmark. Do not cite historical v0.9.3 / v1.0.0 figures as current 1.1.1 performance or memory baselines.

## Historical measurements

The old report recorded cold and warm Gradle CLI invocation timings on one Apple Silicon / macOS / JDK 21 environment. These timings included Gradle process, daemon, configuration, and test-runner overhead. They did not isolate analyzer throughput in a representative Android application.

The historical report also included a heap snapshot estimate for a synthetic fixture corpus. That figure was not produced by a controlled allocation/peak-RSS profiler and is not a current memory baseline.

## Current Gradle command timing

benchmarks/run_performance_benchmark.sh reruns the synthetic AccuracyBenchmarkTest suite and reports end-to-end Gradle command durations. It does not isolate analyzer execution or memory. It is retained as a test-command timing utility, not the analyzer benchmark.

## Current analyzer throughput and allocation benchmark

benchmarks/run_analyzer_benchmark.sh runs AnalyzerPerformanceBenchmarkTest against the checked-in pinned external corpus. The benchmark measures individual analyzers and the complete ViewlintEngine path:

- Manifest analyzers FF001, FF002, and FF011 use a generated, deterministic manifest fixture.
- XML analyzers FF003–FF006 use 7 XML resources from Google I/O Schedule, Architecture Components samples, and Sunflower.
- Compose analyzers FF007–FF010 use 2 Kotlin sources from Now in Android and Sunflower.
- The non-FF INPUT diagnostic is measured across all 7 XML and 2 Kotlin inputs.
- The ENGINE case runs the full default registry against the combined manifest, XML, and Compose context.
- Each case has 8 warmup iterations and 30 measured invocations.
- Reports per-case latency p50/p95, files-per-second at p50, and current-thread allocated bytes p50/p95 when the JDK exposes the metric.

The JSON report is written to viewlint-analyzer/build/reports/viewlint/m1-analyzer-benchmark.json. CI runs the benchmark as part of the test suite on Temurin JDK 17 and 21 and uploads a separate report artifact for each matrix job. The report records commit, Java version, OS, architecture, processor count, iteration counts, and allocation-measurement availability.

### First captured baseline

The first successful pair of reports came from CI run 46619530274 at commit c6d9efc58ecd426e0fc6bad9456e84e0f9eae745. Both runners reported Linux amd64 and 4 available processors. The artifacts are m1-analyzer-benchmark-jdk-17 and m1-analyzer-benchmark-jdk-21.

| Full engine metric | Temurin JDK 17.0.21.1 | Temurin JDK 21.0.13.1 |
|---|---:|---:|
| p50 latency | 17.72 ms | 19.37 ms |
| p95 latency | 27.35 ms | 28.96 ms |
| p50 current-thread allocation | 12.28 MB | 12.13 MB |
| p95 current-thread allocation | 12.28 MB | 12.15 MB |
| Files per second at p50 | 564.26 | 516.33 |

Per-analyzer p50 latency (milliseconds):

| Analyzer | JDK 17 | JDK 21 |
|---|---:|---:|
| FF001 | 1.40 | 1.73 |
| FF002 | 1.25 | 1.48 |
| FF003 | 2.47 | 1.95 |
| FF004 | 3.03 | 2.59 |
| FF005 | 1.54 | 1.58 |
| FF006 | 1.87 | 2.62 |
| FF007 | 5.62 | 5.56 |
| FF008 | 5.44 | 4.87 |
| FF009 | 4.28 | 4.64 |
| FF010 | 2.29 | 2.67 |
| FF011 | 1.07 | 1.08 |
| INPUT | 4.41 | 3.19 |
| ENGINE | 17.72 | 19.37 |

The full-engine case processes a combined context containing one generated manifest, 7 XML resources, and 2 Kotlin sources. The per-rule measurements and allocation values are available in the downloadable CI JSON artifacts.

### Measurement limitations

- The corpus is a curated source subset, not a full scan of the four upstream projects or a statistically representative project sample.
- Timing includes analyzer parsing and source-file I/O. It is analyzer invocation throughput, not isolated parser micro-operations.
- The manifest case is a deterministic synthetic fixture; the pinned external corpus does not currently include an adjudicated production manifest sample.
- Current-thread allocated bytes measure allocation volume, not retained heap, allocations on other threads, native allocations, or process peak RSS.
- The benchmark does not include Gradle plugin configuration/task overhead, Android compilation, emulator execution, or runtime UI measurement.
- The CI runner label is ubuntu-latest; runner image revisions can change. Results are specific to the recorded environment and commit. Compare only runs with matching environment and corpus revisions.
- The full engine allocates approximately 12 MB per analysis for this input set. This is a useful optimization signal, not evidence of a memory leak or retained-heap size.

The captured reports establish the first current analyzer invocation/allocation baseline. Peak RSS and scaling across larger whole-project fixtures remain separate evidence gaps.

## M1 evidence still required

- Add a larger pinned project/module scale point to assess scaling.
- Decide whether process-level peak RSS is required for the M1 exit gate.
- Investigate repeated parsing and input-processing allocations before attempting optimization; preserve benchmark output to compare before/after.
- Keep historical Gradle command timings separate from analyzer throughput/allocation figures.

Configuration-cache and Gradle compatibility are covered separately by the current TestKit integration suite.

See M1_CLOSEOUT_AUDIT.md.
