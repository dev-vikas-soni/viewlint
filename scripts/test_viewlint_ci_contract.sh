#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORKFLOW="$ROOT/.github/workflows/viewlint.yml"
ACTION="$ROOT/.github/actions/viewlint-runtime/action.yml"
PLUGIN="$ROOT/viewlint-gradle-plugin/src/main/kotlin/com/viewlint/gradle/ViewlintPlugin.kt"

for profile in static-only selected-emulator full-verification; do
  grep -q "$profile" "$WORKFLOW"
done
grep -q 'workflow_dispatch:' "$WORKFLOW"
grep -q 'android-emulator' "$WORKFLOW"
grep -q 'actions/upload-artifact@v4' "$ACTION"
grep -q 'ANDROID_SERIAL' "$PLUGIN"
grep -q 'runtime_task' "$ACTION"
echo "ViewLint CI integration contract test passed."
