#!/usr/bin/env bash
# One-off: CPU time of a start and of the settings: not compiled, with the libraries' profile, with the app's too.
set -u
P=io.github.xplod24.forgegen
say() { echo "::notice::$*"; }
state() { adb shell dumpsys package dexopt | grep -A6 "\[$P\]" | grep -oE "status=[a-z-]+" | head -1; }
ticks() { adb shell "cat /proc/\$(pidof $P)/stat" | awk '{print ($14+$15)*10}'; }
size=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1); W=${size%x*}; H=${size#*x}
round() {
  adb uninstall $P > /dev/null 2>&1
  if [ $1 = none ]; then adb install libs.apk; else adb install-multiple $1.apk $1.dm; fi > /dev/null
  adb shell pm grant $P android.permission.POST_NOTIFICATIONS
  for i in 1 2 3 4; do
    adb shell am start -W -n $P/com.example.forgegen.MainActivity > /dev/null; sleep 5
    a=$(ticks); echo $a >> start.$1
    adb shell input tap $((W*88/100)) $((H*7/100)); sleep 1
    for k in 1 2; do adb shell input swipe $((W/2)) $((H*7/10)) $((W/2)) $((H*2/10)) 250; adb shell input swipe $((W/2)) $((H*3/10)) $((W/2)) $((H*8/10)) 250; done
    echo $(( $(ticks) - a )) >> settings.$1; state > state.$1; adb shell am force-stop $P
  done
}
for turn in 1 2; do for v in none libs new; do round $v; done; done
for v in none libs new; do say "$v $(cat state.$v) | start $(sort -n start.$v | tr '\n' ' ') | settings $(sort -n settings.$v | tr '\n' ' ')"; done
