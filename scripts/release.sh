#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
export ANDROID_HOME="${ANDROID_HOME:-$HOME/android-sdk}"
tools="$ANDROID_HOME/build-tools/37.0.0"
if [ ! -d "$tools" ]; then tools="$ANDROID_HOME/build-tools/36.0.0"; fi
keydir="${FLICK_KEY_DIR:-$HOME/.local/share/flick}"
test -r "$keydir/password" && test -r "$keydir/signing.p12" || {
    echo "Missing Flick signing files in $keydir" >&2
    exit 1
}
node --test tests/*.test.mjs
sh ./gradlew --max-workers=3 testDebugUnitTest lintRelease assembleRelease
out=app/build/outputs/apk/release
java -jar "$tools/lib/apksigner.jar" sign --ks "$keydir/signing.p12" --ks-key-alias flick \
    --ks-pass "file:$keydir/password" --out "$out/Flick.apk" "$out/app-release-unsigned.apk"
java -jar "$tools/lib/apksigner.jar" verify --verbose --print-certs "$out/Flick.apk"
cd "$out"
sha256sum Flick.apk > Flick.apk.sha256
sha256sum -c Flick.apk.sha256
