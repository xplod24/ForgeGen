#!/usr/bin/env bash
# One-off: the theme test until the emulator dies, then what the runner knows about it.
P=io.github.xplod24.forgegen
adb install -r app.apk; adb install -r test.apk
free -m; sudo dmesg -C
adb logcat -c; adb logcat -v time > logcat.txt 2>&1 &
LC=$!
for i in $(seq 14); do
  T=$(date +%s)
  timeout 90 adb shell am instrument -w -e class com.example.forgegen.SettingsNavigationUiTest#aThemeIsPickedAndTheWholeAppFollows $P.test/androidx.test.runner.AndroidJUnitRunner > out.txt 2>&1
  if grep -q "^OK" out.txt; then echo "round $i ok $(( $(date +%s)-T )) s"; continue; fi
  echo "::notice::round $i BAD after $(( $(date +%s)-T )) s; emulator processes: $(pgrep -fc qemu-system)"
  tail -n 15 out.txt; echo "--- devices"; timeout 5 adb devices
  echo "--- kernel"; sudo dmesg | tail -n 40; echo "--- memory"; free -m; ps aux --sort=-rss | head -6 | cut -c1-160
  echo "--- steps"; grep -E "ThemeTest" logcat.txt | tail -n 14
  echo "--- last lines of logcat"; tail -n 60 logcat.txt | cut -c1-260
  ls -la /tmp/android-runner/ 2>/dev/null | head -20
  kill $LC; pkill -9 -f qemu-system; exit 0
done
kill $LC; echo "::notice::all rounds ok"
