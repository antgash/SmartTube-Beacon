mkdir -p shots
P=org.smarttube.beacon
adb install -r -g $(ls smarttubetv/build/outputs/apk/ststable/debug/*_x86.apk | head -1)
adb logcat -c; (adb logcat > shots/log.txt &)
shot() { adb exec-out screencap -p > shots/$1.png; }
adb shell am start -a android.intent.action.VIEW -d "https://www.youtube.com/@NASA" $P; sleep 30; shot c0
adb shell input keyevent 20; sleep 2; adb shell input keyevent 20; sleep 2; shot c1
adb shell "screenrecord --time-limit 14 /sdcard/c.mp4" & sleep 2
for i in 1 2 3 4 5; do adb shell input keyevent 22; sleep 3; shot r$i; done
adb shell input keyevent 21; sleep 3; shot l1; sleep 3; adb pull /sdcard/c.mp4 shots/c.mp4
adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LEANBACK_LAUNCHER 1; sleep 30; shot h0
adb shell "screenrecord --time-limit 12 /sdcard/v.mp4" & sleep 2
adb shell input keyevent 22; sleep 2; shot h1
for i in 2 3 4 5; do adb shell input keyevent 22; sleep 3; shot h$i; done
sleep 4; adb pull /sdcard/v.mp4 shots/v.mp4
true
