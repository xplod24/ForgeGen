#!/usr/bin/env bash
# One-off: the app updates itself from a stand-in for GitHub, then CPU time with the libraries' profile and with ours.
set -u
P=io.github.xplod24.forgegen
say() { echo "::notice::API $(adb shell getprop ro.build.version.sdk | tr -d '\r'): $*"; }
state() { adb shell dumpsys package dexopt | grep -A6 "\[$P\]" | grep -oE "status=[a-z-]+|reason=[a-z-]+" | sort -u | tr '\n' ' '; }
version() { adb shell dumpsys package $P | grep -m1 -oE "versionName=[0-9.-]+"; }
mkdir -p www/repos/xplod24/ForgeGen/releases && cp new.apk www/ForgeGen.apk
SHA=$(sha256sum new.apk | cut -d' ' -f1)
cat > www/repos/xplod24/ForgeGen/releases/latest <<J
{"tag_name":"v3.13.0","name":"v3.13.0","body":"- Better","published_at":"2026-12-25T10:00:00Z","assets":[{"name":"ForgeGen.apk","browser_download_url":"http://10.0.2.2:8000/ForgeGen.apk","size":$(stat -c %s new.apk),"digest":"sha256:$SHA"}]}
J
(cd www && python3 -m http.server 8000 > ../http.log 2>&1) &
adb install before.apk; adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb shell appops set $P REQUEST_INSTALL_PACKAGES allow
adb shell am start -W -n $P/com.example.forgegen.MainActivity > /dev/null; sleep 10
adb shell input keyevent 3; sleep 3; adb shell am kill $P; sleep 1
D=/data/data/$P/shared_prefs/updates.xml
adb shell cat $D
adb shell "echo '<?xml version=\"1.0\" encoding=\"utf-8\" standalone=\"yes\" ?><map><boolean name=\"auto_install\" value=\"true\" /></map>' > $D"
say "before: $(version) $(state)"
adb logcat -c; adb shell cmd jobscheduler run -f $P 4201
for i in $(seq 40); do sleep 2; version | grep -q 3.13.0 && break; done; sleep 3
say "after its own update: $(version) $(state)"
adb logcat -d | grep -iE "SelfUpdate|UpdateCheckJob|INSTALL_FAILED|dexopt|artd|PackageInstaller" | tail -40; cat http.log
ticks() { adb shell "cat /proc/\$(pidof $P)/stat" | awk '{print ($14+$15)*10}'; }
measure() {
  adb uninstall $P > /dev/null 2>&1; adb install-multiple $1.apk $1.dm; adb shell pm grant $P android.permission.POST_NOTIFICATIONS
  st="$(state)"; s=""; w=""
  size=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1); W=${size%x*}; H=${size#*x}
  for i in 1 2 3 4 5; do
    adb shell pm clear $P > /dev/null; adb shell pm grant $P android.permission.POST_NOTIFICATIONS
    adb shell am start -W -n $P/com.example.forgegen.MainActivity > /dev/null; sleep 5
    a=$(ticks); s="$s $a"
    adb shell input tap $((W*88/100)) $((H*7/100)); sleep 1
    for k in 1 2; do adb shell input swipe $((W/2)) $((H*7/10)) $((W/2)) $((H*2/10)) 250; adb shell input swipe $((W/2)) $((H*3/10)) $((W/2)) $((H*8/10)) 250; done
    b=$(ticks); w="$w $((b-a))"
  done
  say "$1 $st | start CPU ms:$(echo $s | tr ' ' '\n' | sort -n | tr '\n' ' ') | settings CPU ms:$(echo $w | tr ' ' '\n' | sort -n | tr '\n' ' ')"
}
measure libs; measure new
exit 0
