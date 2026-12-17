#!/usr/bin/env bash
set -euo pipefail

BASE_DIR="$(cd "$(dirname "$0")/../.." && pwd)"
CP="$BASE_DIR/target/classes:$BASE_DIR/target/fs/WEB-INF/lib/*"

java -cp "$CP" com.practice.fs.fsb6.HoldReleaseBatch "$@"
EXIT_CODE=$?
echo "[run_hold_release.sh] ExitCode=$EXIT_CODE"
exit $EXIT_CODE
