#!/usr/bin/env bash
# Boots a dedicated Fabric server with the built mod jar (+ optional extra mods) and checks the log.
# Usage: boot-fabric-server.sh <mc_version> <fabric_api_version> [extra mod jar ...]
# Env:   WAIT_FOR  regex to wait for in latest.log before stopping (default: 'Done \(')
#        EXTRA_CMDS  newline separated RCON commands to run after the server is up
# Needs: JDK 25 at the path in lib-server.sh, network for the first run (launcher/server/libs download).
set -u
MC="$1"; FAPI="$2"; shift 2
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
. "$ROOT/scripts/lib-server.sh"
RUN="$ROOT/run/fabric-$MC"
mkdir -p "$RUN/mods" "$ROOT/run/_dl"
LAUNCHER="$ROOT/run/_dl/fabric-launcher-$MC.jar"
[ -f "$LAUNCHER" ] || curl -sf -o "$LAUNCHER" "https://meta.fabricmc.net/v2/versions/loader/$MC/0.19.5/1.1.1/server/jar"
APIJAR="$ROOT/run/_dl/fabric-api-$FAPI.jar"
[ -f "$APIJAR" ] || curl -sf -o "$APIJAR" "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/$FAPI/fabric-api-$FAPI.jar"
rm -f "$RUN"/mods/*.jar
cp "$APIJAR" "$RUN/mods/"
cp "$ROOT"/fabric/build/libs/mendingremover-fabric-*[0-9].jar "$RUN/mods/"
for extra in "$@"; do cp "$extra" "$RUN/mods/"; done
[ -n "${FRESH:-}" ] && rm -rf "$RUN/world"
write_server_props "$RUN"
rm -f "$RUN/logs/latest.log"
cd "$RUN"
"$JAVA25" ${JAVA_OPTS:-} -jar "$LAUNCHER" nogui < /dev/null > "$RUN/console.log" 2>&1 &
JPID=$!
if [ -n "${WAIT_FOR:-}" ]; then
  for i in $(seq 1 180); do sleep 2; kill -0 $JPID 2>/dev/null || break; grep -qE "$WAIT_FOR" logs/latest.log 2>/dev/null && break; done
else
  wait_done logs/latest.log $JPID
fi
sleep 2
if [ -n "${EXTRA_CMDS:-}" ]; then
  while IFS= read -r c; do [ -n "$c" ] && { echo ">> $c"; rcon "$c"; }; done <<< "$EXTRA_CMDS"
fi
if [ -n "${KEEP:-}" ]; then wait $JPID; else stop_server $JPID; fi
echo "== finished"
grep -E "Done \(|mendingremover|MendingRemover|SELFTEST" logs/latest.log | head -120
echo "== WARN/ERROR lines (excluding offline-mode notices):"
grep -E "/(WARN|ERROR)\]|Exception|mixin.*(fail|error)" logs/latest.log | grep -viE "OFFLINE/INSECURE|make no attempt to authenticate|opens up the ability|online-mode" | head -30
