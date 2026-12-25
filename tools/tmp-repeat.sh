#!/usr/bin/env bash
# One-off: the settings tests again and again, with the crash log of every bad round.
P=io.github.xplod24.forgegen
adb install -r app/build/outputs/apk/debug/app-debug.apk; adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
bad=0
for i in $(seq 8); do
  adb logcat -c; T=$(date +%s)
  adb shell am instrument -w -e class com.example.forgegen.SettingsNavigationUiTest $P.test/androidx.test.runner.AndroidJUnitRunner > out.txt 2>&1
  if grep -q "^OK" out.txt; then echo "round $i ok $(( $(date +%s)-T )) s"; else
    bad=$((bad+1)); echo "round $i BAD $(( $(date +%s)-T )) s"; tail -n 40 out.txt
    adb logcat -d -b crash,main,system | grep -E "AndroidRuntime|DEBUG  *:|ANR in|Fatal signal|TestRunner|$P|lowmemory|Killing|WATCHDOG" | tail -n 150
  fi
done
echo "::notice::$bad of 8 rounds bad"
exit 0
