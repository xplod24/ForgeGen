#!/usr/bin/env bash
# One-off measurement: CPU time of a cold start and of a walk through the settings, the published app against this one.
set -u
P=io.github.xplod24.forgegen
curl -sSL -o old.apk https://github.com/xplod24/ForgeGen/releases/download/v3.12.0/ForgeGen.apk
cp app/build/outputs/apk/debug/app-debug.apk new.apk
ticks() { adb shell "cat /proc/\$(pidof $P)/stat" | awk '{print ($14+$15)*10}'; }
measure() {
  adb uninstall $P > /dev/null 2>&1; adb install -r $1.apk > /dev/null
  adb shell pm grant $P android.permission.POST_NOTIFICATIONS
  adb shell am start -W -n $P/com.example.forgegen.MainActivity > /dev/null; sleep 12; adb shell am force-stop $P
  if [ "$2" = profile ]; then adb shell cmd package compile -m speed-profile -f $P > /dev/null; fi
  adb shell dumpsys package dexopt | grep -A4 "\[$P\]" | grep -oE "status=[a-z-]+|reason=[a-z-]+" | tr '\n' ' '
  s=""; w=""
  for i in 1 2 3 4 5 6 7 8; do
    adb shell am force-stop $P; sleep 1
    adb shell am start -W -n $P/com.example.forgegen.MainActivity > /dev/null; sleep 5
    a=$(ticks); s="$s $a"
    adb shell dumpsys gfxinfo $P reset > /dev/null
    # Settings, scrolled, a category, back, back.
    size=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1); W=${size%x*}; H=${size#*x}
    adb shell input tap $((W*88/100)) $((H*7/100)); sleep 1
    for k in 1 2 3; do adb shell input swipe $((W/2)) $((H*7/10)) $((W/2)) $((H*2/10)) 250; adb shell input swipe $((W/2)) $((H*3/10)) $((W/2)) $((H*8/10)) 250; done
    adb shell input keyevent 4; sleep 1
    b=$(ticks); w="$w $((b-a))"
  done
  j=$(adb shell dumpsys gfxinfo $P | grep -E "Total frames|Janky frames:|50th perc|90th perc|95th perc" | head -5 | tr -s ' \n' ' ')
  echo "::notice::$1 $2 | start CPU ms:$(echo $s | tr ' ' '\n' | sort -n | tr '\n' ' ') | settings CPU ms:$(echo $w | tr ' ' '\n' | sort -n | tr '\n' ' ') | $j"
}
measure old installed; measure new installed; measure old profile; measure new profile
