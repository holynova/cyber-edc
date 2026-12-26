#!/bin/bash
set -eu
: "${1:?Provide the LAN interface}" "${2:?Provide the private IPv4 subnet in CIDR notation}"
cd "$(dirname "$0")/../.."
label=cc.xiaosang.edc.download
home="$HOME/Library/Application Support/$label"
plist="$HOME/Library/LaunchAgents/$label.plist"
domain="gui/$(id -u)"
mkdir -p "$home" "$HOME/Library/LaunchAgents" "$HOME/Library/Logs"
python="$(command -v python3)"
uv pip install --target "$home/vendor" 'segno==1.6.6'
"$python" - "$label" "$home" "$plist" "$python" "$1" "$2" <<'PY'
import pathlib, plistlib, sys
label, home, plist, python, device, network = sys.argv[1:]
log = str(pathlib.Path.home() / "Library/Logs" / (label + ".log"))
script = str(pathlib.Path("scripts/lan/server.py").resolve())
pathlib.Path(plist).write_bytes(plistlib.dumps({
    "Label": label, "ProgramArguments": [python, script, "--interface", device, "--network", network],
    "EnvironmentVariables": {"PYTHONPATH": home + "/vendor", "PYTHONNOUSERSITE": "1"},
    "RunAtLoad": True, "KeepAlive": True, "ThrottleInterval": 15,
    "StandardOutPath": log, "StandardErrorPath": log,
}))
PY
plutil -lint "$plist"
if launchctl print "$domain/$label" >/dev/null 2>&1; then
    launchctl bootout "$domain/$label"
fi
launchctl bootstrap "$domain" "$plist"
