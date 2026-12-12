#!/bin/bash
cd "$(dirname "$0")/.." || exit 1
Snapshot=build/hotswap.sums
Hash() {
  find build/classes/kotlin/main build/classes/java/main -name "*.class" 2>/dev/null | xargs md5sum | sed "s/ \*/  /" | sort
}
if [ "$1" = "--reset" ]; then Hash > "$Snapshot"; echo "snapshot reset"; exit 0; fi
[ -f "$Snapshot" ] || Hash > "$Snapshot"
mkdir -p build/sock
Out=$(JAVA_TOOL_OPTIONS='-Djdk.net.unixdomain.tmpdir="S:/Projects/Minecraft/Plugins/Jiggle Client/build/sock"' ./gradlew classes --no-daemon --console=plain -Pkotlin.compiler.execution.strategy=in-process 2>&1)
echo "$Out" | grep -oE "BUILD [A-Z]+"
echo "$Out" | grep -E "^e:|error:" | head -20
echo "$Out" | grep -q "BUILD SUCCESSFUL" || exit 1
Hash > "$Snapshot.new"
Commands=""
Stage="$(cygpath -u "$TEMP")/jiggle-hotswap"
rm -rf "$Stage" && mkdir -p "$Stage"
Count=0
while IFS= read -r File; do
  Class=$(echo "$File" | sed -E 's#^build/classes/(kotlin|java)/main/##; s/\.class$//; s|/|.|g')
  Count=$((Count + 1))
  cp "$File" "$Stage/$Count.class"
  Commands+="redefine $Class $(cygpath -w "$Stage/$Count.class")"$'\n'
  echo "swap $Class"
done < <(comm -13 "$Snapshot" "$Snapshot.new" | awk '{print $2}')
mv "$Snapshot.new" "$Snapshot"
[ -n "$Commands" ] || { echo "nothing changed"; exit 0; }
printf '%s' "$Commands"$'exit\n' | /s/Programs/Java/JDK-25/bin/jdb -connect com.sun.jdi.SocketAttach:hostname=127.0.0.1,port=5005 2>&1 | grep -vE "^> *$|Initializing jdb|Set uncaught|Set deferred|Deferring" | head -20
echo "done"
