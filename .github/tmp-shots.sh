mkdir -p shots
P=org.smarttube.beacon
adb install -r $(ls smarttubetv/build/outputs/apk/ststable/debug/*x86.apk | head -1)
s(){ adb exec-out screencap -p > shots/$1.png; }
k(){ for i in "$@"; do adb shell input keyevent $i; sleep 1; done; }
adb shell monkey -p $P -c android.intent.category.LEANBACK_LAUNCHER 1; sleep 45; k 22; sleep 3; s 01-start
adb shell am start -a android.intent.action.VIEW -d "'https://www.youtube.com/results?search_query=lofi+music+playlist'" $P; sleep 30; k 20 20 22; sleep 3; s 02-search
exit 0
