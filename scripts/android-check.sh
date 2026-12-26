#!/usr/bin/env bash
# Isolated Android chat check over USB (or an emulator), not a direct-LAN acceptance test.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
for tool in adb java python3 curl; do
    command -v "$tool" >/dev/null || { echo "Missing tool: $tool" >&2; exit 1; }
done
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
[[ -d "$ANDROID_HOME" ]] || { echo 'Set ANDROID_HOME to an installed Android SDK.' >&2; exit 1; }
[[ "$(adb get-state)" == device ]] || { echo 'Connect and authorize one Android device (or set ANDROID_SERIAL).' >&2; exit 1; }

# As in iteration-build.sh, these extra arguments are deliberately split into words.
# shellcheck disable=SC2206
EXTRA=(${JOINT_GRADLE_ARGS:-})
./gradlew "${EXTRA[@]}" :server:bootJar :client-android:assembleDebug --console=plain

CACHE="${XDG_CACHE_HOME:-$HOME/.cache}"
mkdir -p "$CACHE"
RUN="$(mktemp -d "$CACHE/joint-android-check.XXXXXX")"
chmod 700 "$RUN"
cp server/build/libs/joint-server.jar "$RUN/server.jar"
SERVER_PID=''
DEVICE_PORT=''
cleanup() {
    if [[ -n "$DEVICE_PORT" ]]; then adb reverse --remove "tcp:$DEVICE_PORT" >/dev/null 2>&1 || true; fi
    if [[ -n "$SERVER_PID" ]]; then
        # Only a still-running child job may be stopped; never an unrelated reused PID.
        local running
        running=" $(jobs -pr | tr '\n' ' ') "
        if [[ "$running" == *" $SERVER_PID "* ]]; then
            kill "$SERVER_PID" 2>/dev/null || true
            wait "$SERVER_PID" 2>/dev/null || true
        fi
    fi
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

PORT="$(python3 - <<'PY'
import socket
with socket.socket() as s:
    s.bind(('127.0.0.1', 0))
    print(s.getsockname()[1])
PY
)"
NAME="Joint Android check ${RUN##*/}"
java -Xmx256m -jar "$RUN/server.jar" --server.address=127.0.0.1 --server.port="$PORT" \
    --joint.mdns-enabled=false --joint.beacon.enabled=false --joint.data-dir="$RUN/data" \
    --joint.server-name="$NAME" >"$RUN/server.log" 2>&1 &
SERVER_PID=$!
READY=false
for ((attempt = 0; attempt < 60; attempt++)); do
    kill -0 "$SERVER_PID" 2>/dev/null || { cat "$RUN/server.log" >&2; exit 1; }
    if curl --noproxy '*' --max-time 1 -fsS "http://127.0.0.1:$PORT/api/server" -o "$RUN/server.json" 2>/dev/null; then
        READY=true
        break
    fi
    sleep 0.5
done
[[ "$READY" == true ]] || { echo "Server did not start; see $RUN/server.log" >&2; exit 1; }
python3 - "$RUN/server.json" "$NAME" <<'PY'
import json, sys
with open(sys.argv[1]) as f:
    info = json.load(f)
assert info['name'] == sys.argv[2] and info['serverId'], 'Wrong test server'
PY

DEVICE_PORT="$(adb reverse tcp:0 "tcp:$PORT")"
[[ "$DEVICE_PORT" =~ ^[0-9]+$ ]] || { echo 'ADB did not return a device port.' >&2; exit 1; }
adb install -r client-android/build/outputs/apk/debug/client-android-debug.apk
echo 'Open Joint on the unlocked phone.'
echo "Phone: http://127.0.0.1:$DEVICE_PORT  (USB tunnel; no LAN claim)"
echo "PC: JOINT_CONFIG_DIR=\"$RUN/pc-profile\" joint-tui --plain http://127.0.0.1:$PORT"
echo 'Register different test users on the phone and PC; exchange messages in #general.'
echo 'For an emulator without USB reverse, the host address is 10.0.2.2 with the PC port above.'
echo "Private test data and logs: $RUN"
read -r -p 'Press Enter to stop this test server and remove its USB mapping. ' _
