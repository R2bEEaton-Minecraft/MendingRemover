#!/usr/bin/env bash
# Self test on every 26.x version. Usage: matrix-26.sh <fabric|neoforge> [port]
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
LOADER="$1"; PORT="${2:-25601}"
M="$ROOT/$LOADER-26/build/libs/mendingremover-$LOADER-2.0.0.jar"
S="$ROOT/$LOADER-26/build/selftest/mendingremover-$LOADER-selftest-2.0.0.jar"
if [ "$LOADER" = fabric ]; then
  set -- 26.1 0.145.1+26.1 26.1.1 0.145.4+26.1.1 26.1.2 0.155.3+26.1.2 26.2 0.161.0+26.2 26.3 0.162.0+26.3 26.4 0.169.4+26.4
else
  set -- 26.1 26.1.0.19-beta 26.1.1 26.1.1.15-beta 26.1.2 26.1.2.116 26.2 26.2.0.90 26.3 26.3.0.76 26.4 26.4.0.34-beta
fi
while [ $# -gt 1 ]; do
  bash "$ROOT/scripts/run-selftest.sh" "$LOADER" "$1" "$2" "$M" "$S" "$PORT" | grep -E "RESULT|FAIL|NO RESULT"
  shift 2
done
