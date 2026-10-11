#!/usr/bin/env bash
# Boots a dedicated NeoForge server with the built mod jar (+ optional extra mods) and checks the log.
# Usage: boot-neoforge-server.sh <mc_version> <neoforge_version> [extra mod jar ...]
# Env:   WAIT_FOR, EXTRA_CMDS, EXTRA_PROPS, FRESH (see boot-fabric-server.sh)
set -u
MC="$1"; NEO="$2"; shift 2
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
. "$ROOT/scripts/lib-server.sh"
RUN="$ROOT/run/neoforge-$MC"
mkdir -p "$RUN/mods" "$ROOT/run/_dl"
INSTALLER="$ROOT/run/_dl/neoforge-$NEO-installer.jar"
[ -f "$INSTALLER" ] || curl -sf -o "$INSTALLER" "https://maven.neoforged.net/releases/net/neoforged/neoforge/$NEO/neoforge-$NEO-installer.jar"
if [ ! -d "$RUN/libraries/net/neoforged/neoforge/$NEO" ]; then
  (cd "$RUN" && "$JAVA25" -jar "$INSTALLER" --install-server "$RUN" > "$RUN/install.log" 2>&1) || { echo "install failed, see $RUN/install.log"; tail -5 "$RUN/install.log"; exit 1; }
fi
rm -f "$RUN"/mods/*.jar
cp "$ROOT"/neoforge/build/libs/mendingremover-neoforge-*[0-9].jar "$RUN/mods/"
for extra in "$@"; do cp "$extra" "$RUN/mods/"; done
[ -n "${FRESH:-}" ] && rm -rf "$RUN/world"
write_server_props "$RUN"
rm -f "$RUN/logs/latest.log"
cd "$RUN"
ARGS="$RUN/libraries/net/neoforged/neoforge/$NEO/win_args.txt"
"$JAVA25" ${JAVA_OPTS:-} @"$ARGS" nogui < /dev/null > "$RUN/console.log" 2>&1 &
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
