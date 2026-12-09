#!/bin/bash
# Builds the plugin against an installed JetBrains IDE and installs it for that IDE.
# Usage: ./build.sh <ide-install-dir> <ide-data-dir>
#   ./build.sh ~/.local/share/JetBrains/Toolbox/apps/rider ~/.local/share/JetBrains/Rider2026.3
set -euo pipefail
ide=${1:?IDE install dir}; data=${2:?IDE data dir (plugins dir)}
here=$(cd "$(dirname "$0")" && pwd)
out=$here/build; rm -rf "$out"; mkdir -p "$out/classes"
CP=$(printf '%s:' "$ide"/lib/*.jar)
javac --release 21 -proc:none -cp "$CP" -d "$out/classes" $(find "$here/src/main/java" -name '*.java')
cp -r "$here/src/main/resources/." "$out/classes/"
dest=$data/omarchy-jetbrains/lib
mkdir -p "$dest"
jar --create --file "$dest/omarchy-jetbrains.jar" -C "$out/classes" .
echo "installed $dest/omarchy-jetbrains.jar"
