#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
bash scripts/ensure-tools.sh build
android_jar="$PWD/.tools/android-34.jar"
kotlin_dir=$(cd "$(dirname "$(readlink -f "$(command -v kotlinc)")")/.." && pwd)
kotlin_stdlib="$kotlin_dir/lib/kotlin-stdlib.jar"
if [ ! -f "$kotlin_stdlib" ]; then
    kotlin_stdlib=/data/data/com.termux/files/usr/opt/kotlin/lib/kotlin-stdlib.jar
fi
if [ -n "${ANDROID_HOME:-}" ] && [ -d "$ANDROID_HOME/build-tools/35.0.0" ]; then
    export PATH="$ANDROID_HOME/build-tools/35.0.0:$PATH"
fi
mkdir -p build
rm -rf build/classes build/dex
mkdir -p build/classes build/dex
kotlinc core/src/main/kotlin app/src/main/kotlin -classpath "$android_jar" -jvm-target 1.8 -nowarn -d build/classes
jar --create --file build/app.jar -C build/classes .
aapt2 compile --dir app/src/main/res -o build/res.zip
aapt2 link --manifest app/src/main/AndroidManifest.xml -I "$android_jar" -o build/base.apk build/res.zip
if ! d8 --lib "$android_jar" --min-api 24 --output build/dex build/app.jar "$kotlin_stdlib" >build/d8.log 2>&1; then
    tail -60 build/d8.log >&2
    exit 1
fi
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q ../unsigned.apk classes*.dex)
if [ ! -f build/debug.keystore ]; then
    keytool -genkeypair -keystore build/debug.keystore -storepass android -keypass android -alias debug -keyalg RSA -keysize 2048 -validity 10000 -storetype PKCS12 -dname 'CN=DeX Touch' >/dev/null 2>&1
fi
apksigner sign --ks build/debug.keystore --ks-pass pass:android --key-pass pass:android --out build/dex-touch.apk build/unsigned.apk
apksigner verify build/dex-touch.apk
echo 'APK: build/dex-touch.apk'
