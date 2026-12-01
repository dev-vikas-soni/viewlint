#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(dirname "$SCRIPT_DIR")"
cd "$PROJECT_ROOT"

REPORT_DIR="viewlint-analyzer/build/reports/viewlint"
LOG_FILE="$REPORT_DIR/m1-scale-benchmark.log"
MEMORY_REPORT="$REPORT_DIR/m1-scale-process-memory.json"
mkdir -p "$REPORT_DIR"
: > "$LOG_FILE"

if ! command -v ps >/dev/null 2>&1; then
  echo "ps is required to sample Gradle JVM RSS." >&2
  exit 1
fi

VIEWLINT_SCALE_BENCHMARK=1 ./gradlew --no-daemon :viewlint-analyzer:test \
  --tests com.viewlint.analyzer.benchmark.AnalyzerScaleBenchmarkTest \
  --rerun-tasks >"$LOG_FILE" 2>&1 &
GRADLE_PID=$!

PEAK_RSS_KB=0
SAMPLE_COUNT=0
while kill -0 "$GRADLE_PID" 2>/dev/null; do
  RSS_KB="$(ps -eo comm,rss,args | awk '$1 == "java" && $0 ~ /(org[.]gradle|GradleWorkerMain)/ { total += $2 } END { print total + 0 }')"
  if (( RSS_KB > PEAK_RSS_KB )); then
    PEAK_RSS_KB="$RSS_KB"
  fi
  SAMPLE_COUNT=$((SAMPLE_COUNT + 1))
  sleep 0.1
done

set +e
wait "$GRADLE_PID"
GRADLE_EXIT=$?
set -e

cat "$LOG_FILE"
if (( GRADLE_EXIT != 0 )); then
  echo "Scale benchmark Gradle task failed with exit code $GRADLE_EXIT." >&2
  exit "$GRADLE_EXIT"
fi

SCALE_REPORT="$REPORT_DIR/m1-scale-benchmark.json"
if [[ ! -f "$SCALE_REPORT" ]]; then
  echo "Scale benchmark report was not generated: $SCALE_REPORT" >&2
  exit 1
fi

if (( PEAK_RSS_KB <= 0 || SAMPLE_COUNT <= 0 )); then
  echo "No Gradle JVM RSS samples were captured; refusing to publish an empty memory measurement." >&2
  exit 1
fi

cat > "$MEMORY_REPORT" <<EOF
{
  "schemaVersion": 1,
  "benchmark": "multi-module-process-memory",
  "commit": "${VIEWLINT_BENCHMARK_COMMIT:-${GITHUB_SHA:-local}}",
  "samplingIntervalMs": 100,
  "sampleCount": $SAMPLE_COUNT,
  "peakAggregateGradleJvmRssKiB": $PEAK_RSS_KB,
  "measurementMethod": "Sampled sum of RSS for Gradle launcher/daemon and Gradle test-worker Java processes.",
  "memoryNote": "This is sampled aggregate Gradle JVM RSS; shared pages may be counted in multiple processes. It is not an unsampled OS process-tree peak, retained heap, or native-allocation breakdown."
}
EOF

echo "M1_SCALE_PROCESS_MEMORY_REPORT=$MEMORY_REPORT"
cat "$MEMORY_REPORT"
