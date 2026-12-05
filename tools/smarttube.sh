#!/usr/bin/env bash
# Installs (or updates) SmartTube, the ad-free YouTube app, from its official GitHub releases.
# Picks the APK that matches the TV's CPU, so a 32-bit TV gets armeabi-v7a. Needs ADB on, like debloat.
set -euo pipefail
cd "$(dirname "$0")/.."
PY=vendor/cleanyourtv/tools/venv/bin/python
TV="$PY -I vendor/cleanyourtv/tools/tv.py"
: "${TV_HOST:?set TV_HOST in .env}"

ABI=$($TV 'getprop ro.product.cpu.abi' | tr -d '\r\n')
case "$ABI" in arm64-v8a|armeabi-v7a|x86) ;; *) ABI=universal ;; esac
URL=$(curl -fsSL https://api.github.com/repos/yuliskov/SmartTube/releases/latest \
  | grep -o "https://[^\"]*SmartTube_stable_[^\"]*_${ABI}\.apk" | head -n 1)
[ -n "$URL" ] || { echo "No stable SmartTube APK for $ABI in the latest release." >&2; exit 1; }

APK=$(mktemp --suffix=.apk); trap 'rm -f "$APK"' EXIT
echo "Downloading ${URL##*/}"
curl -fL --progress-bar -o "$APK" "$URL"
$PY -I vendor/cleanyourtv/tools/b64push.py "$APK" /data/local/tmp/smarttube.apk
OUT=$($TV 'pm install -r /data/local/tmp/smarttube.apk; rm -f /data/local/tmp/smarttube.apk')
echo "$OUT"
case "$OUT" in *Success*) echo "SmartTube installed. Open it from the home screen and sign in with the TV code." ;;
  *) echo "pm install failed. If it says not enough space, free some (README: storage tips) and run it again" >&2; exit 1 ;; esac
