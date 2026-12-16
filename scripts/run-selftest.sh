#!/usr/bin/env bash
# Boots real dedicated servers with a released jar plus the self test mod, one Minecraft version per call.
#
#   run-selftest.sh <fabric|neoforge|forge> <mc> <loader/fabric-api version> <mod jar> <selftest jar> [port]
#
# For fabric the version argument is the Fabric API version (only the self test mod needs it); for neoforge and forge
# it is the loader version. Three boots, each on a fresh flat world:
#   all        default config file, then every option combination swapped in at runtime
#   configfile a non-default config file, checked to be read
#   rebalance  default config plus the experimental trade_rebalance data pack
# Set SCENARIOS to run a subset. Results: run/results/<loader>-<mc>.txt. Needs network for the first run per version.
set -u
LOADER="$1"; MC="$2"; VER="$3"; MODJAR="$(realpath "$4")"; STJAR="$(realpath "$5")"; PORT="${6:-25601}"
ROOT="$(cd "$(dirname "$0")/.." && pwd -W 2>/dev/null || pwd)"
RCON_PORT=$((PORT + 100)); RCON_PW=mrtest
ADOPT="C:/Program Files/Eclipse Adoptium"
case "$MC" in
  1.20*) JAVA="$ADOPT/jdk-17.0.16.8-hotspot/bin/java" ;;
  1.21*) JAVA="$ADOPT/jdk-21.0.8.9-hotspot/bin/java" ;;
  *)     JAVA="$ADOPT/jdk-25.0.0.36-hotspot/bin/java" ;;
esac
RUN="$ROOT/run/$LOADER-$MC"; DL="$ROOT/run/_dl"; OUT="$ROOT/run/results/$LOADER-$MC.txt"
mkdir -p "$RUN/mods" "$RUN/config" "$DL" "$ROOT/run/results"
: > "$OUT"
say() { echo "$*" | tee -a "$OUT"; }
fetch() { [ -s "$2" ] || curl -sfL -o "$2" "$1" || { rm -f "$2"; say "DOWNLOAD FAILED $1"; exit 1; }; }

rm -f "$RUN"/mods/*.jar
cp "$MODJAR" "$STJAR" "$RUN/mods/"
case "$LOADER" in
  fabric)
    case "$MC" in 26.4*) FL=0.20.1 ;; *) FL=0.19.5 ;; esac   # Fabric API for 26.4 needs loader 0.20
    fetch "https://meta.fabricmc.net/v2/versions/loader/$MC/$FL/1.1.1/server/jar" "$DL/fabric-launcher-$MC-$FL.jar"
    fetch "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/$VER/fabric-api-$VER.jar" "$DL/fabric-api-$VER.jar"
    cp "$DL/fabric-api-$VER.jar" "$RUN/mods/"
    LAUNCH=(-jar "$DL/fabric-launcher-$MC-$FL.jar") ;;
  neoforge)
    fetch "https://maven.neoforged.net/releases/net/neoforged/neoforge/$VER/neoforge-$VER-installer.jar" "$DL/neoforge-$VER-installer.jar"
    ARGS="libraries/net/neoforged/neoforge/$VER/win_args.txt"
    [ -f "$RUN/$ARGS" ] || (cd "$RUN" && "$JAVA" -jar "$DL/neoforge-$VER-installer.jar" --install-server . > install.log 2>&1) || { say "INSTALL FAILED, see $RUN/install.log"; exit 1; }
    LAUNCH=(@"$ARGS") ;;
  forge)
    FV="$MC-$VER"
    fetch "https://maven.minecraftforge.net/net/minecraftforge/forge/$FV/forge-$FV-installer.jar" "$DL/forge-$FV-installer.jar"
    ARGS="libraries/net/minecraftforge/forge/$FV/win_args.txt"
    [ -f "$RUN/$ARGS" ] || (cd "$RUN" && "$JAVA" -jar "$DL/forge-$FV-installer.jar" --installServer . > install.log 2>&1) || { say "INSTALL FAILED, see $RUN/install.log"; exit 1; }
    LAUNCH=(@"$ARGS") ;;
esac

if [ "$LOADER" = fabric ]; then CFG="$RUN/config/mendingremover.properties"; else CFG="$RUN/config/mendingremover-common.toml"; fi
KEYS="foundInChests villagerTrades anvil keepExistingMending slowMending slowMendingPercent allowedItems"
write_custom_config() {
  if [ "$LOADER" = fabric ]; then
    printf '%s\n' foundInChests=false villagerTrades=true anvil=off keepExistingMending=true slowMending=true slowMendingPercent=30 'allowedItems=elytra, minecraft:bow' > "$CFG"
  else
    printf '%s\n' '[general]' 'foundInChests = false' 'villagerTrades = true' 'anvil = "off"' 'keepExistingMending = true' 'slowMending = true' 'slowMendingPercent = 30' 'allowedItems = "elytra, minecraft:bow"' > "$CFG"
  fi
}

TOTAL_FAIL=0
for scenario in ${SCENARIOS:-all configfile rebalance}; do
  rm -rf "$RUN/world" "$RUN/logs/latest.log"
  rm -f "$CFG"
  packs=""
  [ "$scenario" = configfile ] && write_custom_config
  [ "$scenario" = rebalance ] && packs="initial-enabled-packs=vanilla,trade_rebalance"
  cat > "$RUN/server.properties" <<EOP
server-port=$PORT
online-mode=false
level-name=world
level-type=minecraft\:flat
generate-structures=false
spawn-protection=0
max-tick-time=-1
pause-when-empty-seconds=-1
enable-rcon=true
rcon.port=$RCON_PORT
rcon.password=$RCON_PW
$packs
EOP
  echo "eula=true" > "$RUN/eula.txt"
  (cd "$RUN" && exec "$JAVA" -Xmx2G -Dmr.scenario="$scenario" "${LAUNCH[@]}" nogui < /dev/null > console.log 2>&1) &
  JPID=$!
  for i in $(seq 1 240); do
    sleep 2
    grep -qE "SELFTEST DONE|Failed to start|Crash report saved|This crash report|Incompatible mods|Mod loading has failed" "$RUN/logs/latest.log" 2>/dev/null && break
    kill -0 $JPID 2>/dev/null || break
  done
  "$ADOPT/jdk-21.0.8.9-hotspot/bin/java" "$ROOT/scripts/Rcon.java" $RCON_PORT $RCON_PW stop >/dev/null 2>&1
  for i in $(seq 1 30); do kill -0 $JPID 2>/dev/null || break; sleep 2; done
  kill -0 $JPID 2>/dev/null && { say "  server did not stop, killing"; kill $JPID; }
  LOG="$RUN/logs/latest.log"
  cp "$LOG" "$ROOT/run/results/$LOADER-$MC-$scenario.log" 2>/dev/null
  done_line="$(grep -o 'SELFTEST DONE.*' "$LOG" 2>/dev/null | tail -1)"
  say "## $LOADER $MC ($VER) $scenario: ${done_line:-NO RESULT (see run/results/$LOADER-$MC-$scenario.log)}"
  grep -o 'SELFTEST FAIL.*' "$LOG" 2>/dev/null | head -40 | tee -a "$OUT"
  grep -E "mixin.*(fail|error|not found)|Mixin apply.*failed|InvalidInjection|Failed to start|NoSuch(Method|Field)Error|NoClassDefFoundError|AbstractMethodError|IllegalAccessError" "$LOG" 2>/dev/null | grep -v "SELFTEST PASS" | head -8 | tee -a "$OUT"
  if [ "$scenario" = all ]; then
    missing=""; for k in $KEYS; do grep -q "$k" "$CFG" 2>/dev/null || missing="$missing $k"; done
    say "## default config file generated, missing keys:${missing:- none}"
    [ -n "$missing" ] && TOTAL_FAIL=1
  fi
  echo "$done_line" | grep -q ' fail=0$' || TOTAL_FAIL=1
done
say "## RESULT $LOADER $MC: $([ $TOTAL_FAIL = 0 ] && echo PASS || echo FAIL)"
exit $TOTAL_FAIL
