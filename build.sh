#!/bin/bash
set -eu
rm -rf build/classes build/dex
mkdir -p build/classes build/dex
aapt2 compile --dir res -o build/res.zip
aapt2 link -I "$ANDROID_JAR" --manifest AndroidManifest.xml -A assets -0 pcm -0 ttf -o build/base.apk build/res.zip
javac --release 11 -encoding UTF-8 -cp "$ANDROID_JAR" -d build/classes $(find src kit -name '*.java')
d8 --release --lib "$ANDROID_JAR" --min-api 29 --output build/dex $(find build/classes -name '*.class')
cd build/dex
zip -q ../base.apk classes.dex
cd ..
zipalign -f 4 base.apk aligned.apk
apksigner sign --ks "$KEYSTORE" --ks-pass env:STOREPASS --out UnNormal.apk aligned.apk
apksigner verify --verbose UnNormal.apk
