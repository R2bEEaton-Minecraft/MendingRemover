#!/usr/bin/env bash
# Self test of the 1.21 jar on every 1.21.x release (run build-21.sh first). Usage: matrix-21.sh <fabric|neoforge> [port]
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
LOADER="$1"; PORT="${2:-25651}"
source "$ROOT/scripts/versions-21.sh"
for row in "${VERSIONS_21[@]}"; do
  read -r mc fabric neo compat <<< "$row"
  if [ "$LOADER" = fabric ]; then ver="$fabric"; else ver="$neo"; fi
  bash "$ROOT/scripts/run-selftest.sh" "$LOADER" "$mc" "$ver" "$ROOT/run/jars/$LOADER-21.jar" "$ROOT/run/jars/$LOADER-selftest-$mc.jar" "$PORT" | grep -E "RESULT|FAIL|NO RESULT"
done
