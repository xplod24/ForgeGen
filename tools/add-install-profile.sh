#!/usr/bin/env bash
# Puts the install profile Gradle made for this very APK (a .dm file: which parts of the app to compile ahead) into the
# APK itself, as assets/dexopt/base.dm. The in-app updater hands it to Android together with the APK (SelfUpdate.kt), so
# the update is compiled as it is installed. Run it before tools/sign-apk.sh: it takes the build's signature off.
#
# Usage: tools/add-install-profile.sh <apk>    changes the file in place
set -euo pipefail

fail() {
  echo "::error::$*" >&2
  exit 1
}

apk="${1:-}"
[[ -f "$apk" ]] || fail "Usage: tools/add-install-profile.sh <apk> (no APK at '$apk')"
# Next to the APK; "0" is the one for Android 12 and newer (output-metadata.json).
dm="$(dirname "$apk")/baselineProfiles/0/$(basename "$apk" .apk).dm"
[[ -f "$dm" ]] || fail "Gradle left no install profile at '$dm'"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
zipalign="$(ls -d "$sdk"/build-tools/*/zipalign 2> /dev/null | sort -V | tail -n 1 || true)"
[[ -n "$zipalign" ]] || fail "No zipalign in the Android SDK's build-tools (set ANDROID_HOME)"

work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
mkdir -p "$work/assets/dexopt"
cp "$dm" "$work/assets/dexopt/base.dm"
cp "$apk" "$work/app.apk"
(cd "$work" && zip -q -0 -X app.apk assets/dexopt/base.dm)
"$zipalign" -f -P 16 4 "$work/app.apk" "$work/aligned.apk"
"$zipalign" -c -P 16 4 "$work/aligned.apk" || fail "The APK is not aligned"
unzip -p "$work/aligned.apk" assets/dexopt/base.dm | cmp - "$dm" || fail "The profile in the APK is not the one Gradle made"
mv "$work/aligned.apk" "$apk"
echo "Added the install profile ($(stat -c %s "$dm") bytes) to $apk"
