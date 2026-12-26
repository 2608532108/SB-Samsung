#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
: "${BT:?Set BT to Android SDK build-tools 36 directory}"
: "${PLATFORM:?Set PLATFORM to Android SDK 36 android.jar}"
OUT=$(mktemp -d)
mkdir -p "$OUT/classes"
if [[ -n "${ECJ:-}" ]]; then
    java -jar "$ECJ" -1.8 -nowarn -proc:none -encoding UTF-8 -classpath "$PLATFORM" -d "$OUT/classes" src/app/watch/codec/*.java
else
    javac --release 17 -encoding UTF-8 -cp "$PLATFORM" -d "$OUT/classes" src/app/watch/codec/*.java
fi
"$BT/d8" --lib "$PLATFORM" --min-api 32 --output "$OUT" "$OUT"/classes/app/watch/codec/*.class
"$BT/aapt2" compile --dir res -o "$OUT/res.zip"
"$BT/aapt2" link -I "$PLATFORM" --manifest AndroidManifest.xml -o "$OUT/app.apk" "$OUT/res.zip"
(cd "$OUT" && zip -q app.apk classes.dex)
"$BT/zipalign" -f 4 "$OUT/app.apk" "$OUT/aligned.apk"
if [[ -z "${KEYSTORE:-}" ]]; then
    KEYSTORE="$OUT/test.jks"
    export STOREPASS="$(openssl rand -hex 18)"
    keytool -genkeypair -alias watchcodec -keystore "$KEYSTORE" -storepass:env STOREPASS -keyalg RSA -keysize 3072 -validity 3650 -dname "CN=WatchCodec Local Test"
fi
"$BT/apksigner" sign --v4-signing-enabled false --ks "$KEYSTORE" --ks-pass env:STOREPASS --out ../SBCHelper-1.2.0.apk "$OUT/aligned.apk"
"$BT/apksigner" verify --verbose ../SBCHelper-1.2.0.apk
echo "$OUT"
