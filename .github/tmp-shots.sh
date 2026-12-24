mkdir -p shots
P=org.smarttube.beacon
adb install -r $(ls smarttubetv/build/outputs/apk/ststable/debug/*x86.apk | head -1)
s(){ adb exec-out screencap -p > shots/$1.png; }
k(){ for i in "$@"; do adb shell input keyevent $i; sleep 1; done; }
go(){ adb shell monkey -p $P -c android.intent.category.LEANBACK_LAUNCHER 1; }
pages(){
  adb shell am start -a android.intent.action.VIEW -d "'https://www.youtube.com/results?search_query=lofi+music+playlist'" $P; sleep 20; k 20 20 22; s $1-search
  adb shell am start -a android.intent.action.VIEW -d "'https://www.youtube.com/@NASA'" $P; sleep 20; k 20 20; s $1-channel; k 20; s $1-channel2
  adb shell am start -a android.intent.action.VIEW -d "'https://www.youtube.com/watch?v=jNQXAC9IVRw'" $P; sleep 20; k 23; k 20 20 20; sleep 2; s $1-player; k 20; s $1-player2
  adb shell am force-stop $P; sleep 2
}
ui(){ go; sleep 35; k 21 21; for i in $(seq 1 16); do adb shell input keyevent 20; sleep 0.5; done; k 22; sleep 2; k 20 20 20 20 20 20 20 22 20 20 20; }
adb logcat -c
go; sleep 40; adb shell am force-stop $P
ui; k 23 20 20 20 20 20 20 20 20 20; s b-list; k 23; s b-picked; k 4 4; sleep 30; s b-relaunched
pages c-1.5
ui; k 23 20; s d-list; k 23; s d-picked; k 4 4; sleep 30; s d-relaunched
pages e-0.7
adb logcat -d -s AndroidRuntime:E > shots/crash.txt
adb shell "run-as $P sh -c 'grep -rho \"[^>]*card_text_scale[^/]*\" shared_prefs'" > shots/prefs.txt
exit 0
