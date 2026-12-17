#!/usr/bin/env bash
set -euo pipefail

BASE_DIR="$(cd "$(dirname "$0")/../.." && pwd)"
CP="$BASE_DIR/target/classes:$BASE_DIR/target/fs/WEB-INF/lib/*"
MODE="${1:-DELTA}"

java -cp "$CP" com.practice.fs.fsb6.PaymentReconcileBatch "$MODE"
EXIT_CODE=$?
echo "[run_payment_reconcile.sh] Mode=$MODE ExitCode=$EXIT_CODE"
exit $EXIT_CODE
