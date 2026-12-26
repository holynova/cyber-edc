#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
tools="${ANDROID_HOME:?Set ANDROID_HOME}/build-tools/${BUILD_TOOLS_VERSION:-35.0.0}"
keydir="${EDC_SIGNING_DIR:-$HOME/.android/cyber-edc}"
key="$keydir/release.p12"
pass="$keydir/password"
if [[ ! -s "$key" || ! -s "$pass" ]]; then
  echo "Provide release.p12 (alias cyber-edc) and password in EDC_SIGNING_DIR." >&2
  exit 1
fi
./gradlew --offline testDebugUnitTest lintRelease assembleRelease
infile=app/build/outputs/apk/release/app-release-unsigned.apk
version=$("$tools/aapt" dump badging "$infile" | sed -n "s/^package: .*versionName='\([^']*\)'.*/\1/p")
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]
mkdir -p dist/public
apk="dist/public/CyberEDC-$version.apk"
"$tools/apksigner" sign --ks "$key" --ks-key-alias cyber-edc --ks-pass "file:$pass" --out "$apk" "$infile"
"$tools/apksigner" verify --verbose "$apk"
"$tools/zipalign" -c -P 16 4 "$apk"
(cd dist/public && shasum -a 256 "CyberEDC-$version.apk" > "CyberEDC-$version.apk.sha256")
