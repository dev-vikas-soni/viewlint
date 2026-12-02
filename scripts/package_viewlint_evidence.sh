#!/usr/bin/env bash
set -euo pipefail

ROOT="${1:-.}"
ROOT="$(cd "$ROOT" && pwd)"
REPORT_DIR="$ROOT/build/reports/viewlint"
MANIFEST="$REPORT_DIR/evidence-manifest.sha256"
METADATA="$REPORT_DIR/evidence-metadata.txt"
mkdir -p "$REPORT_DIR"

: > "$MANIFEST"
while IFS= read -r -d '' file; do
  (cd "$ROOT" && sha256sum "${file#"$ROOT"/}") >> "$MANIFEST"
done < <(find "$ROOT" -type f -path '*/build/reports/viewlint/*' ! -name 'evidence-manifest.sha256' ! -name 'evidence-metadata.txt' -print0 | sort -z)

{
  printf 'schema_version=1\n'
  printf 'commit=%s\n' "${VIEWLINT_EVIDENCE_COMMIT:-unknown}"
  printf 'task=%s\n' "${VIEWLINT_EVIDENCE_TASK:-unspecified}"
  printf 'java_version=%s\n' "${JAVA_VERSION:-${JAVA_HOME:-unknown}}"
  printf 'gradle_version=%s\n' "${GRADLE_VERSION:-wrapper}"
} > "$METADATA"

echo "ViewLint evidence manifest: $MANIFEST"
echo "ViewLint evidence metadata: $METADATA"
