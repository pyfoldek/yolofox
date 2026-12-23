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
adb install -r "$1" || exit 1
adb shell pm grant $pkg android.permission.POST_NOTIFICATIONS
adb shell settings put global window_animation_scale 0; adb shell cmd uimode night yes; adb logcat -c
adb shell monkey -p $pkg -c android.intent.category.LAUNCHER 1 >/dev/null; shot home 20
open https://en.wikipedia.org/wiki/Fox; shot page 15
tap '^(More options|Menu|Open menu|Main menu).*'; shot menu
tap '^Eraser$'; sleep 2; adb shell input tap 500 700; shot eraser 2
tap '^Erase$'; shot erased 2; tap '^Done$'
tap '^(More options|Menu|Open menu|Main menu).*'; sleep 2; tap '^Dark page$'; shot dark-page 4
tap '^(More options|Menu|Open menu|Main menu).*'; sleep 2; tap '^Burn site$'; shot burn 2; tap '^(Burn|BURN)$'; shot burned 5
tap '^(More options|Menu|Open menu|Main menu).*'; sleep 2; tap '^YoloFox$'; shot yolofox 3
adb shell input swipe 500 1700 500 500 300; shot yolofox-bottom 2
adb shell input swipe 500 500 500 1700 300; sleep 1; tap '^#2B8A3E$'; shot green 2; adb shell input keyevent BACK; shot green-home 5
tap '^(More options|Menu|Open menu|Main menu).*'; sleep 2; tap '^Settings$'; shot settings 3
adb shell cmd uimode night no; shot settings-light 5; adb shell cmd uimode night yes
adb logcat -d > shots/logcat.txt
if grep -E "FATAL EXCEPTION|Fatal signal" shots/logcat.txt; then grep -A40 "FATAL EXCEPTION" shots/logcat.txt | head -80; exit 1; fi
adb shell pidof $pkg
