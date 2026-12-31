#!/usr/bin/env bash
# One-off: real starts of the app in each theme, filmed, a strip of frames in the log.
P=io.github.xplod24.forgegen; A=$P/com.example.forgegen.MainActivity; D=/data/data/$P/databases
adb install -r app.apk; adb shell pm grant $P android.permission.POST_NOTIFICATIONS; adb shell cmd package compile -m speed -f $P > /dev/null
adb shell am start -W -n $A > /dev/null; sleep 6; adb shell input keyevent 3; sleep 2; adb shell am force-stop $P
adb shell ls -l $D
for look in $LOOKS; do
  mkdir -p db && rm -f db/*; for f in forge_db forge_db-wal forge_db-shm; do adb pull $D/$f db/$f > /dev/null 2>&1; done
  python3 - $look <<'PY'
import json,sqlite3,sys
n,mode=(sys.argv[1].split('-')+['dark'])[:2]
style={'vice':('VICE','FIRE','RONIN'),'forge':('FORGE','FIRE','RONIN')}.get(n) or (('ELEMENTAL',n.upper(),'RONIN') if n in('fire','water','earth','air') else ('ANIME_HERO','FIRE',n.upper()))
c=sqlite3.connect('db/forge_db'); row=c.execute("select value from app_settings where key='config'").fetchone()
j=json.loads(row[0]) if row else {}
j.update(themeStyle=style[0],themeElement=style[1],themeHero=style[2],themeMode='Dark' if mode=='dark' else 'Light',lastSeenVersion='9.9.9')
c.execute("insert or replace into app_settings(key,value) values('config',?)",(json.dumps(j),)); c.commit(); c.execute('pragma wal_checkpoint(truncate)'); c.close()
PY
  [ $? = 0 ] || echo "::error::no config for $look"
  adb push db/forge_db $D/forge_db > /dev/null; adb shell "rm -f $D/forge_db-wal $D/forge_db-shm; chown \$(stat -c %u:%g /data/data/$P) $D/forge_db; restorecon $D/forge_db"
  # The first start in the theme names its splash for the next one, and leaving the app sets light or dark.
  adb logcat -c; adb shell am start -W -n $A > /dev/null; sleep 5; adb shell input keyevent 3; sleep 2; adb shell am kill $P; sleep 1
  adb shell "screenrecord --size 540x960 --bit-rate 6000000 --time-limit 6 /sdcard/v.mp4" & sleep 1.2
  adb shell am start -n $A > /dev/null; wait $!
  adb logcat -d | grep -E "AndroidRuntime|MainActivity.*(Could not|failed)|Displayed.*forgegen" | tail -5
  adb pull /sdcard/v.mp4 $look.mp4 > /dev/null
  $FF -v error -y -i $look.mp4 -vf "fps=30,scale=135:-1" -q:v 6 f_%03d.jpg
  python3 - $look <<'PY'
import sys,glob,base64,io
from PIL import Image, ImageChops
fs=[Image.open(f).convert('RGB') for f in sorted(glob.glob('f_*.jpg'))]
first=next((i for i in range(1,len(fs)) if sum(ImageChops.difference(fs[i],fs[0]).resize((8,8)).tobytes())>8*8*3*12),0)
pick=fs[max(0,first-1):first+96:4][:24]
w,h=pick[0].size; s=Image.new('RGB',(12*(w+2),2*(h+2)),(120,120,120))
for i,f in enumerate(pick): s.paste(f,((i%12)*(w+2),(i//12)*(h+2)))
b=io.BytesIO(); s.save(b,'JPEG',quality=62); d=base64.b64encode(b.getvalue()).decode()
print(f'STRIP {sys.argv[1]} frames={len(fs)} first={first} {len(d)}')
for i in range(0,len(d),4000): print(f'STRIP64 {sys.argv[1]} {d[i:i+4000]}')
PY
  rm -f f_*.jpg
done
exit 0
