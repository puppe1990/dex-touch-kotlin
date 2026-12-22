#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail
scid=${1:?missing session ID}
[[ $scid =~ ^[0-9a-f]{8}$ ]] || exit 2
adb=/data/data/com.termux/files/usr/bin/adb
device=127.0.0.1:5555
"$adb" -s "$device" shell "pkill -f '^app_process / com\\.genymobile\\.scrcpy\\.Server 3\\.3\\.4 scid=$scid '" || true
