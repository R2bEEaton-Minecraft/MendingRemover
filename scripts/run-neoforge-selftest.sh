#!/usr/bin/env bash
# Runs the in-server self test on NeoForge for every supported Minecraft version and the scenarios hard / chests / rebalance.
# Usage: run-neoforge-selftest.sh [mc neoforge]...   (default: 26.1.2 / 26.2 / 26.3)
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SELFTEST_JAR="$(ls "$ROOT"/neoforge/build/selftest/mendingremover-neoforge-selftest-*.jar | head -1)"
if [ $# -eq 0 ]; then set -- 26.1.2 26.1.2.116 26.2 26.2.0.90 26.3 26.3.0.76; fi
while [ $# -gt 1 ]; do
  MC="$1"; NEO="$2"; shift 2
  for scenario in hard chests rebalance; do
    case $scenario in hard) mode=false; props="";; chests) mode=true; props="";; rebalance) mode=false; props="initial-enabled-packs=vanilla,trade_rebalance";; esac
    mkdir -p "$ROOT/run/neoforge-$MC/config"
    printf '[general]\n\tfoundInChests = %s\n' "$mode" > "$ROOT/run/neoforge-$MC/config/mendingremover-startup.toml"
    echo "######## NeoForge $MC ($NEO) scenario=$scenario"
    EXTRA_PROPS="$props" FRESH=1 WAIT_FOR='SELFTEST DONE|Failed to start|Crash' bash "$ROOT/scripts/boot-neoforge-server.sh" "$MC" "$NEO" "$SELFTEST_JAR" > "$ROOT/run/selftest-neoforge-$MC-$scenario.txt" 2>&1
    grep -E "SELFTEST (FAIL|DONE)|Failed to start|mixin.*(fail|error)" "$ROOT/run/neoforge-$MC/logs/latest.log" | sort -u
    grep -E "/(WARN|ERROR)\]" "$ROOT/run/neoforge-$MC/logs/latest.log" | grep -v "SELFTEST\|OFFLINE\|authenticate\|online-mode\|opens up the ability\|Can't keep up" | head -5
  done
done
