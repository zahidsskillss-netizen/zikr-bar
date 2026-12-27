#!/bin/bash
# Emulator check of the automatic adhan (temporary test branch only)
set -x
P=com.ghora.zikrbar; mkdir -p shots
adb root; sleep 3; adb wait-for-device
adb install -g app/build/outputs/apk/debug/app-universal-debug.apk
adb shell setprop persist.sys.timezone Asia/Kabul
adb shell service call alarm 3 s16 Asia/Kabul
adb shell appops set $P SCHEDULE_EXACT_ALARM allow
adb shell settings put global auto_time 0; adb shell settings put global hide_error_dialogs 1
adb shell am start -W -n $P/.PrayerActivity; sleep 8
shot(){ adb exec-out screencap -p > shots/$1.png; }
shot 0_prayer_first
D=/data/data/$P/shared_prefs; O=$(adb shell stat -c %U /data/data/$P | tr -d '\r')
adb shell am force-stop $P
cat > prayer.xml <<X
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map><int name="mode_0" value="7" /><int name="off_0" value="10" /><int name="mode_2" value="6" /><int name="voice_2" value="1" /><int name="jam_2" value="840" /><int name="jamBefore_2" value="15" /><boolean name="jamOn_2" value="true" /><int name="mode_4" value="6" /><int name="jam_4" value="1020" /><int name="jamBefore_4" value="30" /><boolean name="jamOn_4" value="true" /><int name="mode_5" value="6" /><int name="jam_5" value="20" /><int name="jamBefore_5" value="5" /><boolean name="jamOn_5" value="true" /></map>
X
adb push prayer.xml $D/prayer.xml; adb shell chown $O:$O $D/prayer.xml; adb shell restorecon -R /data/data/$P
adb shell am start -W -n $P/.PrayerActivity; sleep 5; shot 1_prayer
adb shell input swipe 500 1500 500 500; sleep 2; shot 2_prayer_down
adb shell am start -W -n $P/.AdhanActivity; sleep 4; shot 3_adhan
adb shell input swipe 500 1500 500 300; sleep 2; shot 4_adhan_down
adb shell am start -W -n $P/.PrayerAlertActivity --ei prayer 0; sleep 4; shot 5_alert
adb shell input keyevent HOME
state(){ echo "== $1"; adb shell date; adb shell dumpsys activity services $P/.AdhanService | grep -E 'ServiceRecord|isForeground|foregroundId'; adb shell dumpsys notification --noredact | grep -E 'NotificationRecord.*zikrbar|android.title=|android.text=' ; adb shell dumpsys audio | grep -iE "state:started|USAGE_ALARM" | head -5; }
next(){ adb shell dumpsys alarm > alarm.txt; python3 - <<'PY'
import re
t=open('alarm.txt').read().split('\n')
for i,l in enumerate(t):
    if 'PRAYER_TIME' in l and 'tag=' in l:
        for j in range(i,max(0,i-3),-1):
            m=re.search(r'origWhen[ =](\d{12,})',t[j])
            if m: print(int(m.group(1))//1000); raise SystemExit
print(0)
PY
}
fire(){ T=$(next); echo "NEXT $1 = $T"; grep -B2 -A3 PRAYER_TIME alarm.txt | head -12
adb shell date @$((T-15)); adb shell am broadcast -a android.intent.action.TIME_SET -n $P/.BootReceiver; sleep 22; state "$1 playing"
adb shell cmd statusbar expand-notifications; sleep 2; shot "$1_shade"; adb shell cmd statusbar collapse; }
go(){ adb shell date @$(date -d "$1 +0430" +%s); adb shell am broadcast -a android.intent.action.TIME_SET -n $P/.BootReceiver; sleep 3; }
{ next >/dev/null; go "2026-12-28 09:00"; fire dhuhr_expect_1345; sleep 3; go "2026-12-28 16:00"; fire maghrib_expect_entry_1650; sleep 5
fire isha_expect_0015; sleep 3; go "2026-12-29 00:05"; echo "RESCHEDULE after midnight"; next; fire isha2_expect_0015; fire fajr_expect_entry_plus10; } 2>&1 | tee shots/log.txt
adb shell am force-stop $P; adb shell am start -W -n $P/.AdhanActivity; sleep 5; adb shell input swipe 500 1700 500 700 600; sleep 2; shot 6_mid
adb shell uiautomator dump /sdcard/u.xml; adb pull /sdcard/u.xml shots/u.xml
tap(){ XY=$(python3 - "$1" <<'PY'
import re,sys
t=open('shots/u.xml',encoding='utf-8').read()
for n in re.findall(r'<node [^>]*>',t):
    if sys.argv[1] in n:
        b=list(map(int,re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n).groups())); print((b[0]+b[2])//2,(b[1]+b[3])//2); break
PY
); adb shell input tap $XY; sleep 3; }
tap "د جماعت وخت"; shot 7_time; adb shell input keyevent BACK; sleep 1; tap "د چمتووالي وخت"; shot 8_minutes
adb logcat -d -b crash > shots/crash.txt; adb logcat -d | grep -iE 'zikrbar|ForegroundServiceStart' | tail -200 > shots/logcat.txt
true
