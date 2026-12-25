#!/usr/bin/env bash
# Usage: spigot-smoke.sh <spigot.jar>, after ./gradlew build
# Needs the JDK that Spigot version requires (25 for 26.4.1)
set -euo pipefail

root=$(cd "$(dirname "$0")/.." && pwd)
work=$root/build/spigot-smoke
rm -rf "$work"
mkdir -p "$work/lib"
unzip -q "$1" 'META-INF/*' -d "$work"

for artifact in \
  org/mockito/mockito-core/5.25.0/mockito-core-5.25.0.jar \
  net/bytebuddy/byte-buddy/1.18.17/byte-buddy-1.18.17.jar \
  net/bytebuddy/byte-buddy-agent/1.18.17/byte-buddy-agent-1.18.17.jar \
  org/objenesis/objenesis/3.3/objenesis-3.3.jar; do
  curl -fsSL "https://repo1.maven.org/maven2/$artifact" -o "$work/lib/${artifact##*/}"
done

cp="$work/META-INF/versions/*:$work/META-INF/libraries/*:$work/lib/*"
for module in common brigadier bukkit; do
  cp+=":$root/$module/build/classes/java/main"
done
cp+=":$root/common/build/classes/kotlin/main"

javac -parameters -proc:none -nowarn -cp "$cp" -d "$work/classes" "$root/verification/SpigotSmoke.java"
cd "$work" # the server writes its logs to the working directory
java -cp "$work/classes:$cp" revxrsal.commands.bukkit.brigadier.SpigotSmoke
