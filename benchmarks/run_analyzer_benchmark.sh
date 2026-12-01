#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(dirname "$SCRIPT_DIR")"
cd "${PROJECT_ROOT}"

./gradlew :viewlint-analyzer:test \
  --tests com.viewlint.analyzer.benchmark.AnalyzerPerformanceBenchmarkTest \
  --rerun-tasks

REPORT="viewlint-analyzer/build/reports/viewlint/m1-analyzer-benchmark.json"
if [[ -f "$REPORT" ]]; then
  echo ""
  echo "Analyzer benchmark report:"
  cat "$REPORT"
else
  echo "Expected benchmark report was not generated: $REPORT" >&2
  exit 1
fi
