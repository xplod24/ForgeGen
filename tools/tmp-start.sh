#!/usr/bin/env bash
# One-off: real starts of the app in each theme, filmed, a strip of frames in the log.
P=io.github.xplod24.forgegen; A=$P/com.example.forgegen.MainActivity; D=/data/data/$P/databases
adb install -r app.apk; adb shell pm grant $P android.permission.POST_NOTIFICATIONS; adb shell cmd package compile -m speed -f $P > /dev/null
adb shell am start -W -n $A > /dev/null; sleep 6; adb shell input keyevent 3; sleep 2; adb shell am force-stop $P
adb shell ls -l $D
for look in $LOOKS; do
  adb shell am force-stop $P; sleep 1
  mkdir -p db && rm -f db/*; for f in forge_db forge_db-wal forge_db-shm; do adb pull $D/$f db/$f > /dev/null 2>&1; done
  python3 - $look <<'PY'
import json,sqlite3,sys
n,mode=(sys.argv[1].split('-')+['dark'])[:2]
style={'vice':('VICE','FIRE','RONIN'),'forge':('FORGE','FIRE','RONIN')}.get(n) or (('ELEMENTAL',n.upper(),'RONIN') if n in('fire','water','earth','air') else ('ANIME_HERO','FIRE','MY_PICTURE' if n=='picture' else n.upper()))
c=sqlite3.connect('db/forge_db'); row=c.execute("select value from app_settings where key='config'").fetchone()
j=json.loads(row[0]) if row else {}
j.update(themeStyle=style[0],themeElement=style[1],themeHero=style[2],themeMode='Dark' if mode=='dark' else 'Light',lastSeenVersion='9.9.9',themePictureColor=-1228976)
c.execute("insert or replace into app_settings(key,value) values('config',?)",(json.dumps(j),)); c.commit(); c.execute('pragma wal_checkpoint(truncate)'); c.close()
PY
  [ $? = 0 ] || echo "::error::no config for $look"
  adb push db/forge_db $D/forge_db > /dev/null; adb shell "rm -f $D/forge_db-wal $D/forge_db-shm; chown \$(stat -c %u:%g /data/data/$P) $D/forge_db; restorecon $D/forge_db"
  if [ $look = picture ]; then
    python3 -c "
from PIL import Image,ImageDraw
i=Image.new('RGB',(1080,1920));d=ImageDraw.Draw(i)
[d.line((0,y,1080,y),fill=(60+y*170//1920,40+y*60//1920,150-y*60//1920)) for y in range(1920)]
d.ellipse((240,420,840,1020),fill=(255,214,120));d.polygon([(0,1500),(400,1050),(760,1450),(1080,1200),(1080,1920),(0,1920)],fill=(40,24,70));i.save('picture.jpg')"
    adb shell mkdir -p /data/data/$P/files/theme; adb push picture.jpg /data/data/$P/files/theme/picture.jpg; adb shell "chown -R \$(stat -c %u:%g /data/data/$P) /data/data/$P/files/theme; restorecon -R /data/data/$P/files"
  fi
  # The first start in the theme names its splash for the next one, and leaving the app sets light or dark.
  adb logcat -c; adb shell am start -W -n $A > /dev/null; sleep 5; adb shell input keyevent 3; sleep 2; adb shell am force-stop $P; sleep 1
  # Started as people do it, from the launcher: a start from the shell gets a splash without its icon.
  adb shell input swipe 540 1900 540 500 200; sleep 1.5; adb shell uiautomator dump /sdcard/u.xml > /dev/null; adb pull /sdcard/u.xml u.xml > /dev/null
  TAP=$(python3 -c "
import re;t=open('u.xml').read();m=re.search(r'text=\"ForgeGen\"[^>]*bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]',t);a=list(map(int,m.groups())) if m else [0,0,0,0];print((a[0]+a[2])//2,(a[1]+a[3])//2-20)")
  echo "icon of ForgeGen at $TAP"
  [ "$TAP" = "0 -20" ] && { adb shell input swipe 540 1900 540 300 150; sleep 3; adb shell uiautomator dump /sdcard/u.xml; adb pull /sdcard/u.xml u.xml; TAP="108 746"; grep -oE 'text="[A-Za-z]+"' u.xml | head; }
  adb shell "screenrecord --size 540x960 --bit-rate 8000000 --time-limit 8 /sdcard/v.mp4" & sleep 1.2
  adb shell input tap $TAP; wait $!
  adb logcat -d | grep -E "AndroidRuntime|MainActivity.*(Could not|failed)|Displayed.*forgegen" | tail -5
  adb pull /sdcard/v.mp4 $look.mp4 > /dev/null
  $FF -v error -y -i $look.mp4 -vf "fps=30,scale=112:-1" -q:v 6 f_%03d.jpg
  python3 - $look <<'PY'
import sys,glob,base64,io
from PIL import Image, ImageChops
fs=[Image.open(f).convert('RGB') for f in sorted(glob.glob('f_*.jpg'))]
first=next((i for i in range(1,len(fs)) if sum(ImageChops.difference(fs[i],fs[0]).resize((8,8)).tobytes())>8*8*3*12),0)
pick=fs[first+30::4][:48]
w,h=pick[0].size; s=Image.new('RGB',(16*(w+2),3*(h+2)),(120,120,120))
for i,f in enumerate(pick): s.paste(f,((i%16)*(w+2),(i//16)*(h+2)))
b=io.BytesIO(); s.save(b,'JPEG',quality=62); d=base64.b64encode(b.getvalue()).decode()
print(f'STRIP {sys.argv[1]} frames={len(fs)} first={first} {len(d)}')
for i in range(0,len(d),4000): print(f'STRIP64 {sys.argv[1]} {d[i:i+4000]}')
PY
  rm -f f_*.jpg
done
exit 0
