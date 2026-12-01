#!/usr/bin/env bash
set -euo pipefail

# Measures end-to-end Gradle test-command duration for the synthetic accuracy suite.
# This script does NOT isolate analyzer throughput, allocation rate, or peak memory.

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(dirname "$SCRIPT_DIR")"

get_time_ms() {
    python3 -c "import time; print(int(time.time() * 1000))"
}

cd "${PROJECT_ROOT}"

echo "========================================================================="
echo "ViewLint 1.1.1 — Gradle Test Command Timing"
echo "========================================================================="
echo "Commit: $(git rev-parse HEAD)"
echo "Hardware: $(uname -m) / $(uname -s)"
echo "Java: $(java -version 2>&1 | head -n 1)"
echo "Gradle: $(./gradlew --version | grep Gradle | head -n 1)"
FIXTURE_COUNT=$(grep -c '^        BenchmarkFixture(' viewlint-analyzer/src/test/kotlin/com/viewlint/analyzer/benchmark/AccuracyBenchmarkTest.kt)
echo "Synthetic fixtures: ${FIXTURE_COUNT} (see AccuracyBenchmarkTest.kt)"
echo "-------------------------------------------------------------------------"
echo "Metric: wall-clock duration of the Gradle command, including Gradle startup,"
echo "configuration, task execution, and JUnit lifecycle. Not analyzer-only time."
echo ""

echo "[1/2] Cold test run (stop daemon first)..."
./gradlew --stop >/dev/null 2>&1 || true
COLD_START=$(get_time_ms)
./gradlew :viewlint-analyzer:test --tests com.viewlint.analyzer.benchmark.AccuracyBenchmarkTest --rerun-tasks --quiet
COLD_END=$(get_time_ms)
COLD_DURATION=$((COLD_END - COLD_START))
echo "Cold Gradle command duration: ${COLD_DURATION} ms"

echo ""
echo "[2/2] Warm test runs (10 measured executions)..."
WARM_TIMINGS=()
for i in {1..10}; do
    START=$(get_time_ms)
    ./gradlew :viewlint-analyzer:test --tests com.viewlint.analyzer.benchmark.AccuracyBenchmarkTest --rerun-tasks --quiet
    END=$(get_time_ms)
    DUR=$((END - START))
    WARM_TIMINGS+=("$DUR")
    echo "  - Warm run #${i}: ${DUR} ms"
done

SORTED=($(printf '%s\n' "${WARM_TIMINGS[@]}" | sort -n))
P50="${SORTED[4]}"
P95="${SORTED[9]}"

echo ""
echo "========================================================================="
echo "GRADLE COMMAND TIMING SUMMARY"
echo "-------------------------------------------------------------------------"
echo "Cold: ${COLD_DURATION} ms"
echo "Warm p50: ${P50} ms"
echo "Warm p95: ${P95} ms (10 samples; nearest-rank p95 is the maximum sample)"
echo ""
echo "This report does not measure analyzer-only throughput, allocation rate, or"
echo "peak RSS. Use a dedicated profiler/benchmark harness for those metrics."
echo "========================================================================="
