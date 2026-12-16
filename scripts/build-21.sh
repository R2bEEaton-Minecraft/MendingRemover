#!/usr/bin/env bash
# Builds the 1.21 release jar for one loader, plus a self test jar for every 1.21.x release, into run/jars.
# Usage: build-21.sh <fabric|neoforge>
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
LOADER="$1"
export JAVA_HOME="${JAVA_HOME:-C:/Program Files/Eclipse Adoptium/jdk-25.0.0.36-hotspot}"
source "$ROOT/scripts/versions-21.sh"
cd "$ROOT/$LOADER-21" || exit 1
mkdir -p "$ROOT/run/jars"
./gradlew clean build -q || exit 1
cp "build/libs/mendingremover-$LOADER-2.0.0.jar" "$ROOT/run/jars/$LOADER-21.jar"
for row in "${VERSIONS_21[@]}"; do
  read -r mc fabric neo compat <<< "$row"
  if [ "$LOADER" = fabric ]; then prop="-Pfabric_version=$fabric"; else prop="-Pneo_version=$neo"; fi
  echo "== $LOADER self test for $mc ($compat)"
  rm -rf build/selftest
  ./gradlew selftestJar -q "-Pminecraft_version=$mc" "$prop" "-Pcompat=$compat" || { echo "BUILD FAILED $LOADER $mc"; continue; }
  cp build/selftest/*selftest*.jar "$ROOT/run/jars/$LOADER-selftest-$mc.jar" 2>/dev/null \
    || cp "build/libs/mendingremover-$LOADER-selftest-2.0.0.jar" "$ROOT/run/jars/$LOADER-selftest-$mc.jar"
done
