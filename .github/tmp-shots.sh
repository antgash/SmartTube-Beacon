mkdir -p shots
P=org.smarttube.beacon
adb install -r $(ls smarttubetv/build/outputs/apk/ststable/debug/*x86.apk | head -1)
s(){ adb exec-out screencap -p > shots/$1.png; }
k(){ for i in "$@"; do adb shell input keyevent $i; sleep 1; done; }
adb logcat -c
adb shell monkey -p $P -c android.intent.category.LEANBACK_LAUNCHER 1; sleep 45; s 01-start
adb shell am start -a android.intent.action.VIEW -d "'https://www.youtube.com/results?search_query=lofi+music+playlist'" $P; sleep 30; s 02-search
k 20 20; sleep 2; s 03-down; k 22; sleep 2; s 04-right; k 20; sleep 3; s 05-down; k 20; sleep 3; s 06-down
adb shell am start -a android.intent.action.VIEW -d "'https://www.youtube.com/@NASA'" $P; sleep 30; s 07-channel; k 20 20; sleep 2; s 08-channel-down
adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LEANBACK_LAUNCHER 1; sleep 25
k 21; k 20; sleep 8; s 09-menu; k 22; sleep 6; s 10-sec; k 21; k 20; sleep 8; k 22; sleep 4; s 11-sec; k 21; k 20; sleep 8; k 22; sleep 4; s 12-sec
adb logcat -d -s AndroidRuntime:E > shots/crash.txt
exit 0
