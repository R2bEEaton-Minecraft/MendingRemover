#!/usr/bin/env bash
# Copies the tested jars from run/jars (see the matrix scripts) to dist/ under their release names.
cd "$(dirname "$0")/.." || exit 1
mkdir -p dist
rm -f dist/*.jar
for pair in "forge-120:forge-mc1.20.1+1.20.4" "neoforge-21:neoforge-mc1.21-1.21.11" "fabric-21:fabric-mc1.21-1.21.11" \
            "neoforge-26:neoforge-mc26.1-26.4" "fabric-26:fabric-mc26.1-26.4"; do
  cp "run/jars/${pair%%:*}.jar" "dist/mendingremover-2.0.0-${pair##*:}.jar" || exit 1
done
(cd dist && sha256sum *.jar)
