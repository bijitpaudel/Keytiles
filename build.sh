#!/bin/bash
set -e

J="${ANDROID_JAR:?ANDROID_JAR is missing}"

: "${KEYSTORE_PASSWORD:?Missing KEYSTORE_PASSWORD}"
: "${KEY_PASSWORD:?Missing KEY_PASSWORD}"
: "${KEY_ALIAS:?Missing KEY_ALIAS}"

[ -f "$J" ] || { echo "android.jar not found"; exit 1; }
[ -f keytiles.jks ] || { echo "Keystore not found"; exit 1; }

python3 gen.py

mkdir -p cls

javac -nowarn -encoding utf-8 -source 8 -target 8 \
  -bootclasspath "$J" -d cls src/*.java

dalvik-exchange --dex --output=classes.dex cls

aapt package -f -M AndroidManifest.xml -S res \
  -I "$J" -0 arsc -F u.apk

aapt add u.apk classes.dex >/dev/null

zipalign -f 4 u.apk a.apk

apksigner sign \
  --ks keytiles.jks \
  --ks-key-alias "$KEY_ALIAS" \
  --ks-pass env:KEYSTORE_PASSWORD \
  --key-pass env:KEY_PASSWORD \
  --out KeyTiles.apk a.apk

apksigner verify KeyTiles.apk

echo "APK successfully built and signed!"

aapt dump badging KeyTiles.apk | grep -E "^package|targetSdk"

echo "Permissions:"
aapt dump permissions KeyTiles.apk
