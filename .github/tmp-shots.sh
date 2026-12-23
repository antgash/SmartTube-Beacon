mkdir -p shots
P=org.smarttube.beacon
adb install -r $(ls smarttubetv/build/outputs/apk/ststable/debug/*x86.apk | head -1)
s(){ adb exec-out screencap -p > shots/$1.png; }
adb shell monkey -p $P -c android.intent.category.LEANBACK_LAUNCHER 1; sleep 40
q(){ adb shell am start -a android.intent.action.VIEW -d "'https://www.youtube.com/results?search_query=$2'" $P; sleep 25; s $1; }
q 01-hbo hbo+max+and+hbo+trailer
q 02-bloomberg What+China+Is+Doing+to+Save+Its+Stock+Market+bloomberg
q 03-obama obama+tan+suit+life+larry
q 04-switch switch+and+click+keyboard
adb shell run-as $P cat shared_prefs/beacon_channel_names.xml > shots/names.txt
curl -s "https://www.youtube.com/oembed?format=json&url=https://www.youtube.com/watch?v=crNcV0k0aMQ" > shots/oembed.txt
adb logcat -d | grep -i "BeaconChannelNames\|FATAL" | head -20 >> shots/names.txt
exit 0
