# M11 Closeout — Gradle Execution Foundation

This document records the M11 completion work layered on the initial implementation in PR #86.

## Validation added

### Real AGP integration

The existing TestKit suite already exercises real AGP plugins rather than only adapter doubles:

- AGP 8.7.3 with Gradle 8.9 (Android application variants).
- AGP 8.13.2 with Gradle 8.13 (Android application variants).
- AGP 8.13.2 with Gradle 8.13 (Android library product flavors and build types).
- Variant-isolated manifests, resources, Kotlin sources, reports, and quality-gate tasks.

The closeout suite adds a configuration-cache reuse test for a real AGP 8.13.2 Android library with four variants. It verifies that the second invocation reuses the cache and that each variant report is produced.

### Configuration cache and DSL compatibility

The closeout suite verifies configuration-cache reuse for:

- Kotlin DSL non-Android consumers (existing test, strengthened by the new checks).
- Groovy DSL consumers.
- Real Android library variant registration and task execution.

A successful first invocation is not considered sufficient: the second invocation must report the exact Gradle reuse message, "Reusing configuration cache".

### Deterministic semantic artifact

The quality-gate input is the semantic hand-off between analysis and quality-gate evaluation. The closeout suite forces two independent analysis executions and compares the serialized quality-gate input byte-for-byte. The existing relocation test compares the same artifact across two checkout roots.

This is deliberately distinct from presentation reports, which include a generation timestamp.

## Cacheability decision

ViewlintTask remains explicitly @DisableCachingByDefault.

The JSON/HTML/SARIF presentation reports currently include generatedAt, populated from the wall clock. Making the combined analysis/report task cacheable would either restore a stale timestamp or require an unstable timestamp input that defeats cache reuse. The semantic quality-gate artifact is deterministic, but that alone does not make every output of the analysis task deterministic. The separate quality-gate evaluation task consumes only this versioned artifact and writes a deterministic result file; it is marked @CacheableTask and is tested for a FROM-CACHE hit when restoring from checkout A into checkout B using a shared local build cache.

Do not remove the timestamp or silently change its meaning to claim cacheability. A future split should make deterministic semantic analysis outputs and time-stamped presentation outputs separate task ownership boundaries. Only then should the semantic task be considered for @CacheableTask.

## Parallelism / Worker API decision

The closeout adds an opt-in 100-module TestKit benchmark. It measures the existing Gradle task-level parallelism with --parallel disabled and enabled, records wall time and executed task counts, and uploads the JSON result from CI.

The benchmark does not claim to measure Worker API performance. No Worker API implementation is enabled by default: independent module and variant tasks are already schedulable by Gradle, and introducing intra-task workers without evidence of a single-task bottleneck would add classloader, custom-rule discovery, memory, and concurrency complexity without a demonstrated win.

Use the benchmark results as the decision input. If a single large module remains the bottleneck after task-level parallelism, create a separately measured Worker API prototype with bounded concurrency and custom-rule SPI tests before adoption.

## Explicit limitations

- Build-cache restoration is enabled and relocation-tested for the deterministic quality-gate evaluation task. It is not enabled for the combined analysis/report task because all outputs are not yet deterministic.
- The 100-module benchmark measures task-level wall time and task count; it is not a full CPU/heap profiler or a Worker API comparison.
- The complete Gradle / AGP / Kotlin Gradle Plugin / JDK matrix remains a separately maintained compatibility contract; current real AGP coverage is the specific matrix listed above.

These limitations are intentional correctness decisions, not claims of cache or parallelism support that have not been demonstrated.
