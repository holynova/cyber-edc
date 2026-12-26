#!/bin/sh
set -eu
adb="${ANDROID_HOME:?请设置 ANDROID_HOME}/platform-tools/adb"
if [ "$#" -ne 1 ]; then
    "$adb" devices -l
    echo '用法：scripts/device-check.sh 设备序列号' >&2
    exit 2
fi
device() { "$adb" -s "$1" shell "$2" | tr -d '\r'; }
"$adb" -s "$1" get-state
device "$1" 'getprop ro.product.model; getprop ro.build.version.release'
device "$1" 'dumpsys package cc.xiaosang.edc' | grep 'versionName='
device "$1" 'dumpsys vibrator_manager' | awk '
/supportedPrimitives = |capabilities = |TOUCH = |MEDIA = / { print }
/cc\.xiaosang\.edc / && /usage: (TOUCH|MEDIA)/ { print; found=1 }
END { if (!found) { print "未找到触感记录。先在前台试玩，部分系统不提供历史记录。"; exit 1 } }
'
