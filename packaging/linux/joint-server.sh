#!/usr/bin/env bash
# joint-server: runs the local Joint server. Installed by Joint's ./gradlew buildAndInstall.
#
#   joint-server run [OPTIONS]     in this terminal; Ctrl+C (or closing the window) stops it
#   joint-server start [OPTIONS]   in the background; log in @STATE_DIR@/server.log
#   joint-server stop              stops the background server (and waits until it has exited)
#   joint-server status            is it running?
#   joint-server log               shows the end of the log and follows it (Ctrl+C to leave)
#   joint-server version           which build is installed (version, build number, commit)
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

prepare_server_args() {
    SERVER_ARGS=("$@")
    for arg in "$@"; do
        if [[ "$arg" == --joint.data-dir=* ]]; then
            DATA_DIR="${arg#--joint.data-dir=}"
            [[ -n "$DATA_DIR" ]] || { echo "joint-server: --joint.data-dir needs a path" >&2; exit 2; }
            return
        fi
    done
    SERVER_ARGS=("--joint.data-dir=$DATA_DIR" "$@")
}

# Discovery is convenient but not guaranteed (packet filters, Wi-Fi), so always show the
# addresses that clients can enter by hand.
print_addresses() { # port
    echo "Clients can always connect with an address:"
    echo "  localhost:$1   (on this computer)"
    echo "Other local interface addresses (if reachable from the client):"
    ip -4 -o addr show scope global 2> /dev/null | while read -r _ dev _ cidr _; do
        echo "  ${cidr%/*}:$1   (interface $dev)"
    done
}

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

# Waits for the mDNS announcement, then checks what a client on this computer really finds.
# The announcement alone proves nothing: a packet filter can still drop it.
check_discovery() {
    local announced=false
    for _ in $(seq 1 30); do
        grep -q "mDNS announcement of" "$LOG" && { announced=true; break; }
        sleep 0.5
    done
    if ! $announced; then
        echo "mDNS: the announcement was not sent within 15 s (see $LOG)."
        return
    fi
    local report="$STATE_DIR/discovery-check.txt"
    if JAVA_HOME="$JAVA_HOME" "@JOINT_HOME@/app/tui/bin/joint-tui" --discover > "$report" 2>&1; then
        echo "mDNS check: a client on this computer found the server."
    else
        echo "mDNS check: a client on this computer did NOT find the server via mDNS."
        echo "  Details per interface, with a multicast self-test: $report"
    fi
}

command="${1:-run}"
[[ $# -gt 0 ]] && shift
case "$command" in
    run)
        prepare_server_args "$@"
        mkdir -p "$DATA_DIR"
        echo "Joint server: Ctrl+C or closing this window stops it. Data: $DATA_DIR"
        echo "Clients: localhost:<port> on this computer, or this computer's IP address and the port"
        echo "(default port 8080; 'ip -4 addr' shows the IP addresses)."
        exec "$JAVA" -jar "$JAR" "${SERVER_ARGS[@]}"
        ;;
    start)
        prepare_server_args "$@"
        if pid="$(running_pid)"; then
            echo "Joint server is already running (PID $pid). Log: $LOG"
            exit 0
        fi
        mkdir -p "$DATA_DIR" "$STATE_DIR" "$(dirname "$PID_FILE")"
        nohup "$JAVA" -jar "$JAR" "${SERVER_ARGS[@]}" > "$LOG" 2>&1 < /dev/null &
        echo $! > "$PID_FILE"
        # Wait until it is ready (or has failed), so that "start" means "can be used now".
        for _ in $(seq 1 60); do
            if grep -q "Started JointServerApplication" "$LOG" 2> /dev/null; then
                port="$(grep -oE 'Tomcat started on port [0-9]+' "$LOG" | grep -oE '[0-9]+$' | head -n 1)"
                echo "Joint server started (PID $(cat "$PID_FILE"), port ${port:-?}). Log: $LOG"
                if ! grep -q "mDNS advertising is disabled" "$LOG"; then
                    check_discovery
                fi
                print_addresses "${port:-8080}"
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
    version|--version)
        exec "$JAVA" -jar "$JAR" --version
        ;;
    -h|--help|help)
        sed -n '2,12p' "$0" | sed 's/^# \{0,1\}//'
        ;;
    *)
        echo "joint-server: unknown command '$command' (try: run, start, stop, status, log, version)" >&2
        exit 2
        ;;
esac
