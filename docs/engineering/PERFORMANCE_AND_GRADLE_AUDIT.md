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

The first successful pair of reports came from CI run 46619530274 at commit c6d9efc58ecd426e0fc6bad9456e84e0f9eae745. After PR #34 introduced analysis-scoped parser caching, a second pair came from CI run 46621327928 at PR head 76380b81a772c9bcbaa5944701471d82c8eba097. Both runs used Linux amd64 runners with 4 available processors. The artifacts are m1-analyzer-benchmark-jdk-17 and m1-analyzer-benchmark-jdk-21.

| Full engine metric | JDK 17 before cache | JDK 17 after cache | JDK 21 before cache | JDK 21 after cache |
|---|---:|---:|---:|---:|
| p50 latency | 17.72 ms | 6.52 ms | 19.37 ms | 5.28 ms |
| p95 latency | 27.35 ms | 7.08 ms | 28.96 ms | 5.66 ms |
| p50 current-thread allocation | 12.28 MB | 2.66 MB | 12.13 MB | 2.62 MB |
| p95 current-thread allocation | 12.28 MB | 2.66 MB | 12.15 MB | 2.62 MB |
| Files per second at p50 | 564.26 | 1,533.22 | 516.33 | 1,894.56 |

PR #34 introduced an analysis-scoped cache for XML layout trees, manifest DOM documents, Compose source files, and resolved multi-file Compose source sets. It is cleared after each ViewlintEngine.analyze call. On this curated input set, full-engine p50 latency improved by approximately 63% on JDK 17 and 73% on JDK 21; current-thread allocated bytes fell by approximately 78% on both.

Per-analyzer p50 latency before the cache (milliseconds):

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

The full-engine case processes a combined context containing one generated manifest, 7 XML resources, and 2 Kotlin sources. The per-rule measurements and allocation values before and after caching are available in the downloadable CI JSON artifacts. The per-rule cases call analyzers directly; the ENGINE case measures the analysis-scoped cache path.

### Measurement limitations

- The corpus is a curated source subset, not a full scan of the four upstream projects or a statistically representative project sample.
- Timing includes analyzer parsing and source-file I/O. It is analyzer invocation throughput, not isolated parser micro-operations.
- The manifest case is a deterministic synthetic fixture; the pinned external corpus does not currently include an adjudicated production manifest sample.
- Current-thread allocated bytes measure allocation volume, not retained heap, allocations on other threads, native allocations, or process peak RSS.
- The benchmark does not include Gradle plugin configuration/task overhead, Android compilation, emulator execution, or runtime UI measurement.
- The CI runner label is ubuntu-latest; runner image revisions can change. Results are specific to the recorded environment and commit. Compare only runs with matching environment and corpus revisions.
- The full engine allocates approximately 12 MB per analysis for this input set. This is a useful optimization signal, not evidence of a memory leak or retained-heap size.

The captured before/after reports establish a current analyzer invocation/allocation baseline and quantify the benefit of avoiding repeated parse work. Peak RSS and scaling across larger whole-project fixtures remain separate evidence gaps.

## M1-C multi-module scale and process-memory benchmark

`viewlint-analyzer/src/test/kotlin/com/viewlint/analyzer/benchmark/AnalyzerScaleBenchmarkTest.kt` measures the full default engine against deterministic generated project fixtures:

| Modules | Manifests | XML layouts | Kotlin/Compose sources | Total input files |
|---:|---:|---:|---:|---:|
| 1 | 1 | 3 | 1 | 5 |
| 10 | 10 | 30 | 10 | 50 |
| 50 | 50 | 150 | 50 | 250 |

Each point uses 2 warmups and 5 measured full-engine invocations. The JSON report includes p50/p95 latency, p50/p95 current-thread allocation when available, and finding-count stability. These are synthetic scale fixtures; they do not represent a complete external Android application or production accuracy sample.

Run the paired latency/allocation and process-memory measurement with:

```bash
bash benchmarks/run_scale_memory_benchmark.sh
```

The script invokes the test in a fresh `--no-daemon` Gradle process and samples the sum of RSS for Gradle launcher/daemon/test-worker JVMs every 100ms. It writes `m1-scale-process-memory.json` with the maximum sampled aggregate RSS and sample count. This metric is intentionally named *sampled aggregate Gradle JVM RSS*: summing process RSS can double-count shared pages, and the 100ms sampling interval can miss short peaks. It is not an unsampled OS-level process-tree peak, retained heap, or native-allocation breakdown. The Kotlin scale report is written to `m1-scale-benchmark.json`.

CI runs the benchmark separately on Temurin JDK 17 and 21 and uploads both JSON reports per matrix job. Results must be compared only with matching commit, JDK, runner, and benchmark dimensions. The larger point is a deterministic stress/scale characterization, not a production capacity guarantee.

### Captured M1-C baseline

CI run #118 (`46631041487`, commit `8aea988ccba8bbbe49d677cfb8a9a60eed613044`) ran on Ubuntu 26.04 with 4 available processors.

| Modules | Input files | JDK 17 p50 / p95 | JDK 17 p50 allocation | JDK 21 p50 / p95 | JDK 21 p50 allocation |
|---:|---:|---:|---:|---:|---:|
| 1 | 5 | 9.29 / 12.96 ms | 0.74 MiB | 7.25 / 8.93 ms | 0.73 MiB |
| 10 | 50 | 39.45 / 40.82 ms | 7.07 MiB | 30.85 / 35.71 ms | 6.90 MiB |
| 50 | 250 | 73.49 / 100.76 ms | 34.35 MiB | 78.30 / 103.89 ms | 33.58 MiB |

Temurin versions were 17.0.21.1 and 21.0.13.1. The maximum sampled aggregate Gradle JVM RSS was 1.85 GiB on JDK 17 (137 samples) and 1.42 GiB on JDK 21 (128 samples). The 100ms sample interval can miss short peaks and summing process RSS can double-count shared pages. p95 is based on only five measured invocations per scale point.

**M1 memory decision:** sampled aggregate Gradle JVM RSS is accepted as the M1 process-memory characterization; an unsampled OS-level process-tree peak is not a M1 exit requirement. Retained heap, native allocation, and precise process-tree peak profiling remain future work before stronger memory-capacity claims.

Artifacts from run #118: `m1-scale-memory-jdk-17`, `m1-scale-memory-jdk-21`, `m1-analyzer-benchmark-jdk-17`, and `m1-analyzer-benchmark-jdk-21`.

## M1 evidence still required

- M1-C scale points and sampled aggregate Gradle JVM RSS were captured on JDK 17 and 21 in CI run #118. The sampled metric is accepted for M1; retained-heap/native-allocation profiling remains future work.
- Continue investigating remaining input-processing allocations; preserve benchmark output to compare before/after optimizations.
- Keep historical Gradle command timings separate from analyzer throughput/allocation figures.

Configuration-cache and Gradle compatibility are covered separately by the current TestKit integration suite.

See M1_CLOSEOUT_AUDIT.md.
