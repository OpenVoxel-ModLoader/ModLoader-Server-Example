#!/usr/bin/env bash
# Builds HungerGames.jar into dist/.
# Needs the game jar (OPENVOXEL_GAME_JAR) and the ModLoader server jar (MODLOADER_SERVER_JAR); both are
# searched next to this repo / in the launcher folder when the variables are not set.
set -euo pipefail
cd "$(dirname "$0")"
GAME="${OPENVOXEL_GAME_JAR:-}"
for c in ../ModLoader-Server/server/openvoxel.jar ../ModLoader-Server/server/openvoxel-0.0.8-Debug.jar ../../../Game/versions/0.0.8-Debug/openvoxel-0.0.8-Debug.jar; do
  [ -z "$GAME" ] && [ -f "$c" ] && GAME="$c"
done
[ -n "$GAME" ] || { echo "Game jar not found; set OPENVOXEL_GAME_JAR (openvoxel-0.0.8-Debug.jar)." >&2; exit 1; }
ML="${MODLOADER_SERVER_JAR:-}"
if [ -z "$ML" ]; then ML="$(ls -t ../ModLoader-Server/dist/ModLoader-v*-vgame-0.0.8-Debug-server.jar 2>/dev/null | grep -v javadoc | head -n 1 || true)"; fi
[ -n "$ML" ] && [ -f "$ML" ] || { echo "ModLoader server jar not found; build ModLoader-Server or set MODLOADER_SERVER_JAR." >&2; exit 1; }
SEP=":"; case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) SEP=";";; esac   # Git Bash on Windows runs a Windows javac
rm -rf build && mkdir -p build dist
find src -name '*.java' > build/sources.txt
javac --release 11 -encoding UTF-8 -Xlint:-options -classpath "$GAME$SEP$ML" -d build @build/sources.txt
rm build/sources.txt
cp -R resources/. build/
jar --create --file dist/HungerGames.jar -C build .
[ -d ../ModLoader-Server/mods ] && cp -f dist/HungerGames.jar ../ModLoader-Server/mods/
echo "HungerGames.jar -> dist (and ../ModLoader-Server/mods if present)"
