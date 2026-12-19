#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail
port=${1:?missing port}
scid=${2:?missing session ID}
[[ $port =~ ^[0-9]+$ && $scid =~ ^[0-9a-f]{8}$ ]] || exit 2
root=$(cd "$(dirname "$0")/.." && pwd)
adb=/data/data/com.termux/files/usr/bin/adb
device=127.0.0.1:5555
if ! "$adb" -s "$device" get-state >/dev/null 2>&1; then
    "$adb" connect "$device" >/dev/null
fi
mode=$("$adb" -s "$device" shell dumpsys desktopmode)
grep -q 'mIsWirelessDexEntered=true\|SemDesktopModeState(ENABLED, STATE_UNDEFINED, DISPLAY_TYPE_DUAL)' <<< "$mode" || exit 3
jar=/data/local/tmp/dex-touch-$scid.jar
"$adb" -s "$device" push "$root/.tools/scrcpy-server-v3.3.4" "$jar" >/dev/null
"$adb" -s "$device" forward --no-rebind "tcp:$port" "localabstract:scrcpy_$scid" >/dev/null
trap '"$adb" -s "$device" forward --remove "tcp:$port" >/dev/null 2>&1 || true; "$adb" -s "$device" shell rm -f "$jar" >/dev/null 2>&1 || true' EXIT
"$adb" -s "$device" shell "CLASSPATH=$jar app_process / com.genymobile.scrcpy.Server 3.3.4 scid=$scid tunnel_forward=true audio=false control=true cleanup=false display_id=2 max_size=960 max_fps=20 video_bit_rate=2000000 send_device_meta=false send_dummy_byte=true clipboard_autosync=false"
