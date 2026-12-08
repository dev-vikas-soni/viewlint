#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(dirname "$SCRIPT_DIR")"
REPORT_DIR="$PROJECT_ROOT/build/reports/viewlint"
REPORT_FILE="$REPORT_DIR/m15-release-readiness.json"

cd "$PROJECT_ROOT"
mkdir -p "$REPORT_DIR"

export VIEWLINT_BENCHMARK_COMMIT="${GITHUB_SHA:-$(git rev-parse HEAD 2>/dev/null || echo unknown)}"

echo "== M15: distribution and publication preflight =="
./gradlew :viewlint-gradle-plugin:validatePlugins verifyMavenCentralPublication

echo "== M15: analyzer performance benchmark =="
./gradlew :viewlint-analyzer:test \
  --tests com.viewlint.analyzer.benchmark.AnalyzerPerformanceBenchmarkTest \
  --rerun-tasks

echo "== M15: Gradle task scale benchmark =="
VIEWLINT_GRADLE_SCALE_BENCHMARK=1 ./gradlew :viewlint-gradle-plugin:test \
  --tests com.viewlint.gradle.GradleTaskScaleBenchmarkTest \
  --rerun-tasks

python3 - "$PROJECT_ROOT" "$REPORT_FILE" <<'PY'
import hashlib
import json
import os
import platform
import subprocess
import sys
from datetime import datetime, timezone
from pathlib import Path

root = Path(sys.argv[1])
report_file = Path(sys.argv[2])
candidate_reports = [
    root / "viewlint-analyzer/build/reports/viewlint/m1-analyzer-benchmark.json",
    root / "viewlint-gradle-plugin/build/reports/viewlint/m11-gradle-task-scale.json",
]

def command_output(command):
    try:
        return subprocess.check_output(command, cwd=root, stderr=subprocess.STDOUT, text=True).strip()
    except Exception as error:
        return f"unavailable: {error}"

reports = []
for path in candidate_reports:
    entry = {"path": str(path.relative_to(root)), "exists": path.is_file()}
    if path.is_file():
        data = path.read_bytes()
        entry["size_bytes"] = len(data)
        entry["sha256"] = hashlib.sha256(data).hexdigest()
    reports.append(entry)

payload = {
    "schemaVersion": "1.0",
    "milestone": "M15",
    "generatedAt": datetime.now(timezone.utc).isoformat(),
    "commit": os.environ.get("VIEWLINT_BENCHMARK_COMMIT", "unknown"),
    "environment": {
        "os": platform.platform(),
        "architecture": platform.machine(),
        "java": command_output(["java", "-version"]),
        "gradle": command_output(["./gradlew", "--version"]),
    },
    "benchmarks": reports,
    "interpretation": {
        "accuracy": "Synthetic fixture correctness only; not production precision or recall.",
        "analyzerPerformance": "Use the benchmark report's own methodology and metrics.",
        "gradleScale": "Use the scale report's measured task/build data; do not infer universal throughput.",
    },
}
report_file.write_text(json.dumps(payload, indent=2) + "\n", encoding="utf-8")
print(f"M15 readiness report: {report_file}")
if not all(item["exists"] for item in reports):
    missing = [item["path"] for item in reports if not item["exists"]]
    raise SystemExit("Expected benchmark reports were not generated: " + ", ".join(missing))
PY

echo "M15 release-readiness checks completed."
