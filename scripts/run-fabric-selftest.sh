#!/usr/bin/env bash
# Runs the in-server self test on Fabric for every supported Minecraft version and these scenarios:
#   hard      foundInChests=false
#   chests    foundInChests=true
#   rebalance foundInChests=false + the experimental trade_rebalance data pack (Mending named directly in a trade)
# Usage: run-fabric-selftest.sh [mc fapi]...   (default: 26.1.2 / 26.2 / 26.3)
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SELFTEST_JAR="$(ls "$ROOT"/fabric/build/selftest/mendingremover-fabric-selftest-*.jar | head -1)"
if [ $# -eq 0 ]; then set -- 26.1.2 0.155.3+26.1.2 26.2 0.161.0+26.2 26.3 0.162.0+26.3; fi
while [ $# -gt 1 ]; do
  MC="$1"; FAPI="$2"; shift 2
  for scenario in hard chests rebalance; do
    case $scenario in hard) mode=false; props="";; chests) mode=true; props="";; rebalance) mode=false; props="initial-enabled-packs=vanilla,trade_rebalance";; esac
    mkdir -p "$ROOT/run/fabric-$MC/config"
    echo "{\"foundInChests\": $mode}" > "$ROOT/run/fabric-$MC/config/mendingremover.json"
    echo "######## Fabric $MC scenario=$scenario"
    EXTRA_PROPS="$props" FRESH=1 WAIT_FOR='SELFTEST DONE|Failed to start' bash "$ROOT/scripts/boot-fabric-server.sh" "$MC" "$FAPI" "$SELFTEST_JAR" > "$ROOT/run/selftest-fabric-$MC-$scenario.txt" 2>&1
    grep -E "SELFTEST (FAIL|DONE)|Failed to start|mixin.*(fail|error)" "$ROOT/run/fabric-$MC/logs/latest.log" | sort -u
    grep -E "/(WARN|ERROR)\]" "$ROOT/run/fabric-$MC/logs/latest.log" | grep -v "SELFTEST\|OFFLINE\|authenticate\|online-mode\|opens up the ability\|Can't keep up" | head -5
  done
done
