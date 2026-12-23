mkdir -p shots
P=org.smarttube.beacon
adb install -r $(ls smarttubetv/build/outputs/apk/ststable/debug/*x86.apk | head -1)
s(){ adb exec-out screencap -p > shots/$1.png; }
m(){ adb shell "log -p i -t BSND '== $1'"; }
k(){ for i in "$@"; do m "key $i"; adb shell input keyevent $i; sleep 1; done; }
adb logcat -c
adb logcat -v time -s BSND:I > /tmp/sounds.txt &
m "launch, no keys"
adb shell monkey -p $P -c android.intent.category.LEANBACK_LAUNCHER 1; sleep 45; s 01-start
m "to side menu"; k 21 21; s 02-menu
for i in $(seq 1 16); do k 20; done; s 03-menu-bottom
m "into settings"; k 22; sleep 2; s 04-settings
k 20 20 20 20 20 20 20; s 05-ui
k 22; s 06-pane; k 20; s 07-sounds-row
m "switch off"; k 23; s 08-off; m "silent moves"; k 20 19
m "switch on"; k 23; s 09-on
m "volume list"; k 20 23; s 10-volume; k 20 20 23; s 11-volume-picked
m "leave"; k 4 4; s 12-left
m "top bar"; for i in $(seq 1 19); do k 19; done; s 13-top; k 21 21 21; s 14-profile; k 23; sleep 3; s 15-popup; k 20; k 4; s 16-popup-closed
m "search page, no keys"
adb shell am start -a android.intent.action.VIEW -d "'https://www.youtube.com/results?search_query=lofi+music+playlist'" $P; sleep 30; s 20-search
k 20 20 22 22; s 21-search-card
m "long press"; adb shell input keyevent --longpress 23; sleep 3; s 22-long-press; k 20 20 4; s 23-back
m "play video"; k 23; sleep 20; s 24-video
m "player hidden?"; k 22 22; s 25-player; k 23; s 26-player-ok; k 20 22 22; s 27-player-controls; k 4 4; s 28-after
sleep 2; cp /tmp/sounds.txt shots/sounds.txt
adb logcat -d -s AndroidRuntime:E > shots/crash.txt
cat shots/sounds.txt shots/crash.txt
exit 0
