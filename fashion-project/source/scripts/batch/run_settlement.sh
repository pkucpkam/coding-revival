#!/usr/bin/env bash
set -euo pipefail

BASE_DIR="$(cd "$(dirname "$0")/../.." && pwd)"
CP="$BASE_DIR/target/classes:$BASE_DIR/target/fs/WEB-INF/lib/*"
WORK_YM="${1:-202611}"

java -cp "$CP" com.practice.fs.fsb6.FSB6_B100 "$WORK_YM"
EXIT_CODE=$?
echo "[run_settlement.sh] WorkYM=$WORK_YM ExitCode=$EXIT_CODE"
exit $EXIT_CODE
