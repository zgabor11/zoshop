#!/bin/sh
# Kiadás: ./release.sh https://a-letoltesi-hely/mappa
# A dist/ mappa két fájlját (ZoShop.apk, update.json) kell oda feltölteni.
set -e
cd "$(dirname "$0")"
base="${1%/}"
"${GRADLE:-$HOME/Android/gradle-9.9.4/bin/gradle}" -q assembleRelease "-PupdateUrl=$base/update.json"
mkdir -p dist
cp app/build/outputs/apk/release/app-release.apk dist/ZoShop.apk
code=$(sed -n 's/.*versionCode = \([0-9]*\).*/\1/p' app/build.gradle.kts)
name=$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts)
sha=$(sha256sum dist/ZoShop.apk | cut -d' ' -f1)
printf '{"versionCode":%s,"versionName":"%s","apk":"%s/ZoShop.apk","sha256":"%s"}\n' "$code" "$name" "$base" "$sha" > dist/update.json
echo "Kész: dist/ZoShop.apk és dist/update.json"
