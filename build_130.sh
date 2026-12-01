#!/usr/bin/env bash
# Crystal Optimizer 1.3.0 - Termux build script
# Run:  bash build_130.sh   (build inside Termux home, not on /sdcard)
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

# Use a Gradle that is already installed (old build, wrapper cache, pkg) instead of downloading 130 MB again.
find_gradle() {
  if command -v gradle >/dev/null 2>&1; then command -v gradle; return 0; fi
  for g in "$HOME"/gradle-*/bin/gradle "$GH/bin/gradle" \
           "$HOME"/.crystalpvp-gradle/gradle-*/bin/gradle \
           "$HOME"/.gradle/wrapper/dists/*/*/gradle-*/bin/gradle \
           "$PREFIX"/opt/gradle*/bin/gradle; do
    if [ -x "$g" ]; then echo "$g"; return 0; fi
  done
  return 1
}

GRADLE=""
if GRADLE=$(find_gradle); then
  echo "[2/3] Using existing Gradle: $GRADLE"
else
  # Termux ships Gradle in its own repo: far smaller and faster than the 129 MB zip
  if command -v pkg >/dev/null 2>&1; then
    echo "[2/3] No Gradle found - trying the Termux package (small, fast) ..."
    pkg install -y gradle >/dev/null 2>&1 || true
    GRADLE=$(find_gradle) || GRADLE=""
    [ -n "$GRADLE" ] && echo "     got $GRADLE"
  fi
fi

if [ -z "$GRADLE" ]; then
  GRADLE="$GH/bin/gradle"
  echo "[2/3] Downloading Gradle $GRADLE_VER (129 MB, needs a good connection) ..."
  mkdir -p "$DIST"
  cd "$DIST"
  GZ="gradle-$GRADLE_VER-bin.zip"
  OK=0
  for BASE in "https://services.gradle.org/distributions" \
              "https://downloads.gradle.org/distributions" \
              "https://mirrors.cloud.tencent.com/gradle"; do
    echo "     from $BASE"
    if command -v curl >/dev/null 2>&1; then
      curl -fL --connect-timeout 15 -C - -o "$GZ" "$BASE/$GZ" && OK=1
    else
      wget -c --timeout=15 -O "$GZ" "$BASE/$GZ" && OK=1
    fi
    [ "$OK" = "1" ] && break
    echo "     mirror failed, trying the next one"
  done
  if [ "$OK" != "1" ]; then
    echo "[X] Could not download Gradle. Install it with:  pkg install gradle"
    exit 1
  fi
  unzip -o -q "$GZ"
  rm -f "$GZ"
  cd - >/dev/null
fi

echo "[3/3] Building (first run downloads Minecraft/Fabric, can take a few minutes) ..."
if ! "$GRADLE" build --offline --no-daemon; then
  echo "     Offline build failed (cache incomplete?) - retrying with network ..."
  "$GRADLE" build --no-daemon
fi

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
