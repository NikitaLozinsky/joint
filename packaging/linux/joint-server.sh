#!/usr/bin/env bash
# joint-server: runs the local Joint server. Installed by Joint's ./gradlew buildAndInstall.
#
#   joint-server run [OPTIONS]     in this terminal; Ctrl+C (or closing the window) stops it
#   joint-server start [OPTIONS]   in the background; log in @STATE_DIR@/server.log
#   joint-server stop              stops the background server (and waits until it has exited)
#   joint-server status            is it running?
#   joint-server log               shows the end of the log and follows it (Ctrl+C to leave)
#
# OPTIONS are passed to the server, e.g.  --server.port=9000  --joint.server-name="Lab 3"
# Data (SQLite database): @JOINT_HOME@/server-data

set -euo pipefail

JAVA_HOME="${JOINT_JAVA_HOME:-@JAVA_HOME@}"
JAVA="$JAVA_HOME/bin/java"
[[ -x "$JAVA" ]] || JAVA="$(command -v java || true)"
[[ -n "$JAVA" ]] || { echo "joint-server: Java 21 not found (install jre21-openjdk or set JOINT_JAVA_HOME)" >&2; exit 1; }
JAR="@JOINT_HOME@/app/server/joint-server.jar"
DATA_DIR="@JOINT_HOME@/server-data"
STATE_DIR="@STATE_DIR@"
LOG="$STATE_DIR/server.log"
PID_FILE="${XDG_RUNTIME_DIR:-$STATE_DIR}/joint-server.pid"

server_args() { echo "--joint.data-dir=$DATA_DIR"; }

# Prints the PID of the background server if it is running. The PID must really be a Joint
# server: after a reboot the same number can belong to another program.
running_pid() {
    [[ -f "$PID_FILE" ]] || return 1
    local pid
    pid="$(cat "$PID_FILE")"
    if [[ -r "/proc/$pid/cmdline" ]] && tr '\0' ' ' < "/proc/$pid/cmdline" | grep -qF "$JAR"; then
        echo "$pid"
        return 0
    fi
    rm -f "$PID_FILE"
    return 1
}

command="${1:-run}"
[[ $# -gt 0 ]] && shift
case "$command" in
    run)
        mkdir -p "$DATA_DIR"
        echo "Joint server: Ctrl+C or closing this window stops it. Data: $DATA_DIR"
        exec "$JAVA" -jar "$JAR" "$(server_args)" "$@"
        ;;
    start)
        if pid="$(running_pid)"; then
            echo "Joint server is already running (PID $pid). Log: $LOG"
            exit 0
        fi
        mkdir -p "$DATA_DIR" "$STATE_DIR" "$(dirname "$PID_FILE")"
        nohup "$JAVA" -jar "$JAR" "$(server_args)" "$@" > "$LOG" 2>&1 < /dev/null &
        echo $! > "$PID_FILE"
        # Wait until it is ready (or has failed), so that "start" means "can be used now".
        for _ in $(seq 1 60); do
            if grep -q "Started JointServerApplication" "$LOG" 2> /dev/null; then
                port="$(grep -oE 'Tomcat started on port [0-9]+' "$LOG" | grep -oE '[0-9]+$' | head -n 1)"
                echo "Joint server started (PID $(cat "$PID_FILE"), port ${port:-?}). Log: $LOG"
                # mDNS needs a few more seconds before clients can discover the server.
                if ! grep -q "mDNS advertising is disabled" "$LOG"; then
                    for _ in $(seq 1 20); do
                        if grep -q "is now discoverable via mDNS" "$LOG"; then
                            echo "Discoverable in the local network via mDNS."
                            exit 0
                        fi
                        sleep 0.5
                    done
                    echo "Not (yet) announced via mDNS; clients can connect with the address instead."
                fi
                exit 0
            fi
            if ! running_pid > /dev/null; then
                echo "Joint server failed to start. Last lines of $LOG:" >&2
                tail -n 20 "$LOG" >&2
                exit 1
            fi
            sleep 1
        done
        echo "Joint server is still starting; see $LOG"
        ;;
    stop)
        if ! pid="$(running_pid)"; then
            echo "Joint server is not running."
            exit 0
        fi
        kill "$pid"
        for _ in $(seq 1 15); do
            kill -0 "$pid" 2> /dev/null || { rm -f "$PID_FILE"; echo "Joint server stopped."; exit 0; }
            sleep 1
        done
        echo "Joint server did not stop within 15 s; killing it." >&2
        kill -9 "$pid" 2> /dev/null || true
        rm -f "$PID_FILE"
        ;;
    status)
        if pid="$(running_pid)"; then
            echo "Joint server is running (PID $pid). Log: $LOG"
        else
            echo "Joint server is not running."
            exit 3
        fi
        ;;
    log)
        exec tail -n 50 -f "$LOG"
        ;;
    -h|--help|help)
        sed -n '2,13p' "$0" | sed 's/^# \{0,1\}//'
        ;;
    *)
        echo "joint-server: unknown command '$command' (try: run, start, stop, status, log)" >&2
        exit 2
        ;;
esac
