#!/usr/bin/env bash
# Puts the freshly built release APK into dist/ under its version name and points the README link at it.
# Run from the project root after:  gradle :app:testReleaseUnitTest :app:assembleRelease
set -euo pipefail
ver=$(sed -n "s/.*versionName '\([^']*\)'.*/\1/p" app/build.gradle)
[ -n "$ver" ] || { echo "versionName not found in app/build.gradle" >&2; exit 1; }
apk=app/build/outputs/apk/release/app-release.apk
[ -f "$apk" ] || { echo "build the release first: $apk is missing" >&2; exit 1; }
mkdir -p dist
# Exactly one APK is kept, so the page has a single download link for update trackers to find.
find dist -maxdepth 1 -name 'chasy-i-pogoda-*.apk' -delete
cp "$apk" "dist/chasy-i-pogoda-$ver.apk"
sed -i -E "s#chasy-i-pogoda-[0-9][0-9.]*\.apk#chasy-i-pogoda-$ver.apk#g" README.md
echo "dist/chasy-i-pogoda-$ver.apk ready, README link updated"
