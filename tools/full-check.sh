#!/usr/bin/env bash
# Everything CI checks, on this machine, one after another (two Gradle builds at once would disturb the harness's
# timing). Needs JDK 21, the Android SDK and a connected emulator or phone.
set -euo pipefail
cd "$(dirname "$0")/.."
bash gradlew -p tools/harness test
bash gradlew testDebugUnitTest assembleDebugAndroidTest
bash gradlew connectedDebugAndroidTest -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true
bash gradlew assembleDebug -Pforgegen.publish
