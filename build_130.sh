#!/usr/bin/env bash
# Crystal Optimizer 1.3.0 - Termux build script
# Run:  bash build_130.sh
set -e
cd "$(dirname "$0")"

if ! command -v javac >/dev/null 2>&1; then
  echo "[!] JDK 21 is required. Install it with:  pkg install openjdk-21"
  exit 1
fi
echo "[1/3] Java:"; java -version

GRADLE_VER=9.2.0
DIST="$HOME/.crystalpvp-gradle"
GH="$DIST/gradle-$GRADLE_VER"
if [ ! -x "$GH/bin/gradle" ]; then
  echo "[2/3] Downloading Gradle $GRADLE_VER ..."
  mkdir -p "$DIST"
  cd "$DIST"
  if command -v curl >/dev/null 2>&1; then
    curl -fL -o gradle.zip "https://services.gradle.org/distributions/gradle-$GRADLE_VER-bin.zip"
  else
    wget -O gradle.zip "https://services.gradle.org/distributions/gradle-$GRADLE_VER-bin.zip"
  fi
  unzip -o -q gradle.zip
  rm -f gradle.zip
  cd - >/dev/null
fi

echo "[3/3] Building (first run downloads Minecraft/Fabric, can take a few minutes) ..."
"$GH/bin/gradle" build --no-daemon

JAR=$(ls -t build/libs/crystalpvp-*.jar 2>/dev/null | grep -v sources | head -1 || true)
if [ -z "$JAR" ]; then
  echo "[X] Build finished but no jar found in build/libs"
  exit 1
fi
echo
echo "[OK] Jar: $JAR"
mkdir -p /sdcard/Download
cp -f "$JAR" /sdcard/Download/
echo "[OK] Copied to /sdcard/Download/$(basename "$JAR")"
echo "     Put it in .minecraft/mods (delete older crystalpvp jars) and restart Minecraft."
