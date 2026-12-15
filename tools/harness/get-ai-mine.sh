#!/bin/sh
# usage: [AI_MINE=../ai-mine] get-ai-mine.sh <fabric|neoforge|forge> <mc-version> <seed>
# Copies the ai-mine bridge jar (https://github.com/GustaTheCreator/ai-mine) from a local checkout into s/<seed>/mods/,
# building that version first if its jar is missing. ai-mine has no releases yet.
# Covers Fabric and NeoForge for each folder in ai-mine/versions/, and Forge 1.21.1.
set -e
H=$(cd "$(dirname "$0")" && pwd)
A=${AI_MINE-$H/../ai-mine}
case "$1" in
  fabric)   N=$2;          L=versions/$N/build/libs; BUILD="./gradlew :$N:build" ;;
  neoforge) N=$2-neoforge; L=versions/$N/build/libs; BUILD="./gradlew :$N:build" ;;
  forge)    N=$2;          L=forge/build/libs;       BUILD="./build-forge.sh"
            [ "$2" = 1.21.1 ] || { echo "ai-mine builds Forge for 1.21.1 only" >&2; exit 1; } ;;
  *) echo "no ai-mine build for loader '$1' (only fabric, neoforge, forge)" >&2; exit 1 ;;
esac
[ "$1" = forge ] || [ -d "$A/versions/$N" ] || { echo "ai-mine has no node versions/$N" >&2; exit 1; }
jar() { ls "$A/$L"/*+"$2".jar 2>/dev/null | grep -v -- -sources.jar | head -1; }
J=$(jar "$@")
[ -n "$J" ] || { (cd "$A" && $BUILD); J=$(jar "$@"); }   # needs JDK 21 (26.x: JDK 25)
[ -n "$J" ] || { echo "no jar in $A/$L after build" >&2; exit 1; }
D=$H/s/$3/mods
mkdir -p "$D"
cp "$J" "$D/"
echo "$D/$(basename "$J")"
if [ "$1" = fabric ]; then   # the bridge depends on Fabric API
  U=$(curl -sSf "https://api.modrinth.com/v2/project/fabric-api/version?game_versions=%5B%22$2%22%5D&loaders=%5B%22fabric%22%5D" \
      | python3 -c 'import json,sys; print(json.load(sys.stdin)[0]["files"][0]["url"])')
  curl -sSfL -o "$D/$(basename "$U")" "$U"
  echo "$D/$(basename "$U")"
fi
