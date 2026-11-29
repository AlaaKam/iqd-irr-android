#!/usr/bin/env bash
# Builds IQD-IRR-Rates.apk without Gradle: aapt2 -> javac -> dx -> zipalign -> apksigner.
set -euo pipefail
cd "$(dirname "$0")"
SDK=/usr/lib/android-sdk
JAR=$SDK/platforms/android-23/android.jar
OUT=build
rm -rf $OUT && mkdir -p $OUT/res $OUT/gen $OUT/classes

aapt2 compile --dir res -o $OUT/res/compiled.zip
aapt2 link -o $OUT/unsigned.apk -I $JAR --manifest AndroidManifest.xml \
  --min-sdk-version 21 --target-sdk-version 34 \
  -A assets --java $OUT/gen $OUT/res/compiled.zip

javac -encoding UTF-8 -source 8 -target 8 -bootclasspath $JAR -nowarn -Xlint:-options \
  -d $OUT/classes $(find src $OUT/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=21 --output=$OUT/classes.dex $OUT/classes

(cd $OUT && zip -q unsigned.apk classes.dex)
zipalign -f -p 4 $OUT/unsigned.apk $OUT/aligned.apk

# Signing: keep release.keystore private (never commit it). Its password comes from KS_PASS.
# A new key is created only if none exists; an app signed with a different key can't install as an update.
: "${KS_PASS:?Set KS_PASS to the keystore password, e.g. KS_PASS=... ./build.sh}"
if [ ! -f release.keystore ]; then
  echo "No release.keystore found: creating a NEW signing key." >&2
  keytool -genkeypair -keystore release.keystore -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -alias app -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=IQD IRR" >/dev/null 2>&1
fi
apksigner sign --ks release.keystore --ks-pass env:KS_PASS --key-pass env:KS_PASS \
  --ks-key-alias app --min-sdk-version 21 --out IQD-IRR-Rates.apk $OUT/aligned.apk
apksigner verify --verbose IQD-IRR-Rates.apk | head -4
ls -la IQD-IRR-Rates.apk
