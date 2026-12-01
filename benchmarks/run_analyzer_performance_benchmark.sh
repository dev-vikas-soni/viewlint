#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(dirname "$SCRIPT_DIR")"
cd "$PROJECT_ROOT"

echo "ViewLint analyzer performance benchmark"
echo "Commit: $(git rev-parse HEAD)"
echo "Host: $(uname -a)"
echo "Java: $(java -version 2>&1 | head -n 1)"
echo "Gradle: $(./gradlew --version | grep Gradle | head -n 1)"
echo
./gradlew :viewlint-analyzer:analyzerPerformanceBenchmark --rerun-tasks --no-build-cache
