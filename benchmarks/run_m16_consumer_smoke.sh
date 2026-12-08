#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
CONSUMER_DIR="$ROOT_DIR/samples/consumer-smoke"
REPORT_DIR="$CONSUMER_DIR/build/reports/viewlint"

if [[ ! -x "$ROOT_DIR/gradlew" ]]; then
  echo "Gradle wrapper not found or not executable: $ROOT_DIR/gradlew" >&2
  exit 2
fi

TEMP_GRADLE_HOME=""
if [[ -z "${GRADLE_USER_HOME:-}" ]]; then
  TEMP_GRADLE_HOME="$(mktemp -d "${TMPDIR:-/tmp}/viewlint-m16-gradle-home.XXXXXX")"
  export GRADLE_USER_HOME="$TEMP_GRADLE_HOME"
fi

cleanup() {
  if [[ -n "$TEMP_GRADLE_HOME" && "${VIEWLINT_KEEP_GRADLE_USER_HOME:-0}" != "1" ]]; then
    rm -rf "$TEMP_GRADLE_HOME"
  elif [[ -n "$TEMP_GRADLE_HOME" ]]; then
    echo "Retained isolated Gradle user home: $TEMP_GRADLE_HOME"
  fi
}
trap cleanup EXIT

echo "Running published-plugin consumer smoke test"
echo "Consumer: $CONSUMER_DIR"
echo "Gradle user home: $GRADLE_USER_HOME"

"$ROOT_DIR/gradlew" -p "$CONSUMER_DIR" viewlintReport --no-daemon --stacktrace

for report in viewlint-report.json viewlint-report.html viewlint-report.sarif; do
  file="$REPORT_DIR/$report"
  if [[ ! -s "$file" ]]; then
    echo "Expected non-empty report was not generated: $file" >&2
    exit 1
  fi
done

python3 - "$REPORT_DIR" <<'PY'
import json
import pathlib
import sys

report_dir = pathlib.Path(sys.argv[1])
json_report = json.loads((report_dir / "viewlint-report.json").read_text())
sarif_report = json.loads((report_dir / "viewlint-report.sarif").read_text())

if not isinstance(json_report, dict):
    raise SystemExit("ViewLint JSON report must be a JSON object")
if sarif_report.get("version") != "2.1.0":
    raise SystemExit("Expected SARIF 2.1.0 output")
if not isinstance(sarif_report.get("runs"), list):
    raise SystemExit("SARIF report is missing runs[]")

print("Published consumer smoke test passed.")
print(f"JSON bytes: {(report_dir / 'viewlint-report.json').stat().st_size}")
print(f"HTML bytes: {(report_dir / 'viewlint-report.html').stat().st_size}")
print(f"SARIF bytes: {(report_dir / 'viewlint-report.sarif').stat().st_size}")
PY
