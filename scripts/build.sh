#!/usr/bin/env bash
# Compile against the Android SDK directly. Pinned Shizuku libraries; no Gradle required.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK path}"
: "${JAVA_HOME:?Set JAVA_HOME to a JDK 17+ installation}"
BT="$ANDROID_HOME/build-tools/36.0.0"
ANDROID="$ANDROID_HOME/platforms/android-36/android.jar"
OUT=build/native
rm -rf "$OUT"
mkdir -p "$OUT"/{classes,gen,dex,res}
DEPS="${SHIZUKU_DEPS_DIR:-build/shizuku}"
bash scripts/shizuku-deps.sh "$DEPS"
export PATH="$JAVA_HOME/bin:$PATH"
"$BT/aapt2" compile --dir app/src/main/res -o "$OUT/res.zip"
sed 's/<manifest xmlns:android="http:\/\/schemas.android.com\/apk\/res\/android">/<manifest xmlns:android="http:\/\/schemas.android.com\/apk\/res\/android" package="io.github.bockets.rotationpilot">/' app/src/main/AndroidManifest.xml > "$OUT/AndroidManifest.xml"
"$BT/aapt2" link -I "$ANDROID" --manifest "$OUT/AndroidManifest.xml" --min-sdk-version 26 --target-sdk-version 36 --version-code 3 --version-name 0.2.0 -A app/src/main/assets --java "$OUT/gen" -o "$OUT/resources.apk" "$OUT/res.zip"
find app/src/main/java "$OUT/gen" -name '*.java' | sort > "$OUT/sources.txt"
"$JAVA_HOME/bin/javac" --release 17 -classpath "$ANDROID:$DEPS/*" -d "$OUT/classes" @"$OUT/sources.txt"
find "$OUT/classes" -name '*.class' | sort > "$OUT/classes.txt"
"$BT/d8" --min-api 26 --lib "$ANDROID" --output "$OUT/dex" @"$OUT/classes.txt" "$DEPS/aidl.jar" "$DEPS/api.jar" "$DEPS/provider.jar" "$DEPS/shared.jar"
cp "$OUT/resources.apk" "$OUT/unaligned.apk"
(cd "$OUT/dex" && zip -q ../unaligned.apk classes.dex)
"$BT/zipalign" -f -p 4 "$OUT/unaligned.apk" "$OUT/RotationPilot-unsigned.apk"
echo "Unsigned APK: $OUT/RotationPilot-unsigned.apk"
