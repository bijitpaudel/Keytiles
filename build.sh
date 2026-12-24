set -e
J=/usr/lib/android-sdk/platforms/android-23/android.jar
python3 gen.py
javac -nowarn -encoding utf-8 -source 8 -target 8 -bootclasspath $J -d cls src/*.java
dalvik-exchange --dex --output=classes.dex cls
aapt package -f -M AndroidManifest.xml -S res -I $J -0 arsc -F u.apk
aapt add u.apk classes.dex >/dev/null
zipalign -f 4 u.apk a.apk
[ -f keytiles.jks ] || keytool -genkeypair -keystore keytiles.jks -storepass keytiles -keypass keytiles -alias k -keyalg RSA -validity 10000 -dname CN=KeyTiles
apksigner sign --ks keytiles.jks --ks-pass pass:keytiles --out KeyTiles.apk a.apk
apksigner verify KeyTiles.apk && echo SIGNED
aapt dump badging KeyTiles.apk | grep -E "^package|targetSdk"
echo "permissions:"; aapt dump permissions KeyTiles.apk
