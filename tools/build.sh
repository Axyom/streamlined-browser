#!/bin/sh
# Build the mod with Git Bash: out/streamlined-browser (folder) and out/<id>-<version>.zip (for Patchbay's Add Mod).
# Optional: PATCHBAY (install folder), JAVA_BIN (a JDK's bin folder), BITWIG_BIN.
set -e
cd "$(dirname "$0")/.."
P="${PATCHBAY:-$(cygpath -m "$LOCALAPPDATA")/PatchbayLauncher/installs/BML-0.36.0-dev.17-windows}"
J="${JAVA_BIN:-$(dirname "$(command -v javac)")}"
BW="${BITWIG_BIN:-C:/Program Files/Bitwig Studio/bin}"
FW="$P/mods/browser-framework/helper.jar"; PF="$P/mods/preferences-composition-framework/helper.jar"; R="$(pwd -W)"; O=out/streamlined-browser
rm -rf dev/classes dev/hooks.json "$O"; mkdir -p dev/classes "$O"
[ -f dev/bitwig-compile.jar ] || "$J/java" -jar "$P/modkit/bml-modkit.jar" compile-jar "$BW/bitwig.jar" dev/bitwig-compile.jar
printf -- '-cp\n"%s"\n' "$R/dev/bitwig-compile.jar;$BW/libs.jar;$P/modkit/bml-api.jar;$FW;$PF" > dev/cp.args
"$J/javac" --release 21 -proc:none -encoding UTF-8 -implicit:none @dev/cp.args -d dev/classes $(find src -name '*.java')
"$J/java" -jar "$P/modkit/bml-modkit.jar" finish dev/classes dev/hooks.json "$BW/bitwig.jar" "$BW/libs.jar" "$FW" "$PF"
"$J/jar" --create --file "$O/helper.jar" -C dev/classes .
python tools/manifest.py mod.json dev/hooks.json "$O/mod.json"
cp README.md LICENSE build.json "$O/"; cp -r package/* src "$O/"
rm -f out/*.zip
python -c "import json,shutil;m=json.load(open('mod.json',encoding='utf-8'))['mod'];shutil.make_archive('out/'+m['id']+'-'+m['version'],'zip','out','streamlined-browser')"
echo BUILD_OK
