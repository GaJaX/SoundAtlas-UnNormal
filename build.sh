#!/bin/bash
set -eu
mkdir -p build/classes
aapt2 compile --dir res -o build/res.zip
aapt2 link -I "$ANDROID_JAR" --manifest AndroidManifest.xml -A assets -0 pcm -o build/base.apk build/res.zip
javac --release 8 -encoding UTF-8 -cp "$ANDROID_JAR" -d build/classes src/*.java
d8 --lib "$ANDROID_JAR" --min-api 29 --output build $(find build/classes -name '*.class')
cd build
zip -q base.apk classes.dex
zipalign -f 4 base.apk aligned.apk
apksigner sign --ks "$KEYSTORE" --ks-pass env:STOREPASS --out UnNormal.apk aligned.apk
apksigner verify --verbose UnNormal.apk
