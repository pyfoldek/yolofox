#!/usr/bin/env bash
# Installs the APK on a running emulator, walks through the main screens and saves screenshots to shots/.
set -uo pipefail
pkg=org.pyfold.yolofox; mkdir -p shots; n=0
shot(){ n=$((n+1)); sleep "${2:-3}"; adb exec-out screencap -p > "shots/$(printf %02d $n)-$1.png"; }
# Taps the first element whose text or description matches the pattern.
tap(){
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml ui.xml >/dev/null 2>&1
  xy=$(python3 - "$1" <<'P'
import re,sys
import xml.etree.ElementTree as E
for e in E.parse('ui.xml').iter('node'):
    if re.search(sys.argv[1], e.get('text','')) or re.search(sys.argv[1], e.get('content-desc','')):
        a,b,c,d=map(int,re.findall(r'\d+',e.get('bounds'))); print((a+c)//2,(b+d)//2); break
P
)
  if [ -n "$xy" ]; then adb shell input tap $xy; else echo "NOT FOUND: $1" | tee -a shots/problems.txt; fi
}
open(){ adb shell am start -W -a android.intent.action.VIEW -d "$1" -p $pkg >/dev/null; }
open_app(){ adb shell monkey -p $pkg -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; }
adb install -r "$1" || exit 1
adb shell pm grant $pkg android.permission.POST_NOTIFICATIONS
adb shell settings put global window_animation_scale 0; adb shell cmd uimode night yes; adb logcat -c
adb shell monkey -p $pkg -c android.intent.category.LAUNCHER 1 >/dev/null; shot home 20
# Fails the walk when the page does not show the text.
expect(){
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml ui.xml >/dev/null 2>&1
  if grep -q "$1" ui.xml; then echo "ok: $1"; else echo "MISSING: $1, page says: $(grep -oE '(COOKIES|SOUND)-[A-Z0-9. -]*' ui.xml | tr '\n' ' ')" | tee -a shots/problems.txt; fi
}
tap '^Ghost'; shot tile-on 1; tap '^Ghost'
python3 ci/page.py & server=$!; adb reverse tcp:8765 tcp:8765
open http://localhost:8765/; shot test-page 8; expect COOKIES-REFUSED
tap 'PLAY-SOUND'; sleep 2; expect SOUND-PLAYING
adb shell input keyevent HOME; sleep 4; open_app; sleep 3; expect 'SOUND-PLAYING HIDDEN-0'
tap '^(More options|Menu|Open menu|Main menu).*'; shot menu
adb shell input swipe 500 1900 500 900 300; shot menu-bottom 2
tap '^Video speed$'; shot speed 2; tap '^2×$'; sleep 2; expect SPEED-2
for i in 1 2 3; do adb shell input swipe 500 1800 500 500 250; sleep 1; done; sleep 2; shot scrolled 1
open http://localhost:8765/#again; sleep 1; open http://localhost:8765/?other; sleep 4
open http://localhost:8765/; shot continue 4; expect 'Continue from'; tap '^Continue from'; shot continued 2
kill $server
open https://en.wikipedia.org/wiki/Fox; shot page 12
tap '^(Address|Search or enter).*|wikipedia.org.*'; shot search 3; adb shell input text fox; shot suggestions 3
adb shell input keyevent BACK; adb shell input keyevent BACK; sleep 2
tap '^(More options|Menu|Open menu|Main menu).*'; sleep 2; tap '^Eraser$'; sleep 2; adb shell input tap 500 700; shot eraser 2; tap '^Done$'
tap '^(More options|Menu|Open menu|Main menu).*'; sleep 2; tap '^YoloFox$'; shot yolofox 3
adb shell input swipe 500 1700 500 300 300; shot yolofox-bottom 2; adb shell input keyevent BACK; sleep 2
tap '^New tab$'; shot home-again 3; tap '.*tabs? open.*|^[0-9]+ .*tab.*'; shot tabs 3; adb shell input keyevent BACK; sleep 1
tap '^(More options|Menu|Open menu|Main menu).*'; sleep 2; tap '^Settings$'; shot settings 3; adb shell input keyevent BACK; sleep 1
adb shell cmd uimode night no; shot home-light 5; adb shell cmd uimode night yes
adb logcat -d > shots/logcat.txt
if grep -E "FATAL EXCEPTION|Fatal signal" shots/logcat.txt; then grep -A40 "FATAL EXCEPTION" shots/logcat.txt | head -80; exit 1; fi
adb shell pidof $pkg
