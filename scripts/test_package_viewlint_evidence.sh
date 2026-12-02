#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

mkdir -p "$TMP/build/reports/viewlint" "$TMP/app/build/reports/viewlint/runtime/debug/visual"
printf '{"findings":[]}' > "$TMP/build/reports/viewlint/viewlint-report.json"
printf '<hierarchy />' > "$TMP/app/build/reports/viewlint/runtime/debug/visual/scenario.xml"

VIEWLINT_EVIDENCE_COMMIT=fixture-commit \
VIEWLINT_EVIDENCE_TASK=viewlintRuntime \
  bash "$REPO_ROOT/scripts/package_viewlint_evidence.sh" "$TMP"

MANIFEST="$TMP/build/reports/viewlint/evidence-manifest.sha256"
METADATA="$TMP/build/reports/viewlint/evidence-metadata.txt"
test -s "$MANIFEST"
grep -q 'schema_version=1' "$METADATA"
grep -q 'commit=fixture-commit' "$METADATA"
grep -q 'task=viewlintRuntime' "$METADATA"
grep -q 'viewlint-report.json' "$MANIFEST"
grep -q 'scenario.xml' "$MANIFEST"
(cd "$TMP" && sha256sum --check build/reports/viewlint/evidence-manifest.sha256)
echo "ViewLint evidence packaging test passed."
