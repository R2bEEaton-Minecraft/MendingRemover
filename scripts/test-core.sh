#!/usr/bin/env bash
# Compiles core/ (no Minecraft) and runs the rule and config tests.
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$ROOT/core/build"
rm -rf "$OUT"; mkdir -p "$OUT"
JDK="C:/Program Files/Eclipse Adoptium/jdk-17.0.16.8-hotspot/bin"
"$JDK/javac" -d "$OUT" "$ROOT"/core/src/main/java/com/samxel/mendingremover/*.java "$ROOT"/core/src/test/java/*.java || exit 1
"$JDK/java" -cp "$OUT" MendingRulesTest
