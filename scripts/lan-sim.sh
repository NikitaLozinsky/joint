#!/usr/bin/env bash
# Simulated LAN test: three "machines" (Linux network namespaces) on one virtual switch
# (a bridge), all on this computer:
#
#     server 10.77.0.1        alice 10.77.0.2        bob 10.77.0.3
#          \                      |                     /
#           +------------------ bridge br0 ------------+
#
# The Joint server runs on "server"; two terminal clients run on "alice" and "bob". Checked:
#   S1  both clients discover the server via mDNS (multicast over the bridge)
#   S2  alice (discovered) and bob (manual address) chat with each other
#   S3  server restart: both clients notice it, /reconnect works, history is not repeated
#   S4  "pulled cable" (link down, no packets at all): the heartbeat notices it, /reconnect works
#
# No root or sudo needed and the real network is not touched: everything runs inside a new user
# namespace (you are "root" only inside it) with its own network namespaces. When the script
# ends, all namespaces, interfaces and processes disappear.
#
# Requirements: Linux with unprivileged user namespaces (default on Arch Linux), util-linux
# (unshare, nsenter), iproute2 (ip), Java 21. Build first, or use the Gradle task:
#     ./gradlew lanSimulation
# Exit code 0 = all checks passed.

set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
JAR="$(ls "$ROOT"/server/build/libs/joint-server-*.jar 2>/dev/null | head -n 1 || true)"
TUI="$ROOT/client-tui/build/install/joint-tui/bin/joint-tui"

if [[ "${1:-}" != "--inside" ]]; then
    for tool in unshare nsenter ip java; do
        command -v "$tool" > /dev/null || { echo "lan-sim: '$tool' not found" >&2; exit 2; }
    done
    if [[ -z "$JAR" || ! -x "$TUI" ]]; then
        echo "lan-sim: build first: ./gradlew :server:bootJar :client-tui:installDist" >&2
        exit 2
    fi
    # New user namespace (mapped to "root" inside it) with its own network namespace, and its own
    # PID namespace: when this script ends (also on error or Ctrl+C), the kernel ends every
    # process that was started inside, so no server or client is left behind.
    exec unshare --user --map-root-user --net --pid --mount-proc --fork "$0" --inside
fi

# ---------------------------------------------------------------------------------------------
# From here on we are inside the private namespaces.

WORK="$(mktemp -d "${TMPDIR:-/tmp}/joint-lan-sim.XXXXXX")"
PASSED=0
cleanup() {
    exec 7>&- 8>&- 2> /dev/null || true
    # Ends every process started by this script (server, clients, namespace holders).
    jobs -p | xargs -r kill 2> /dev/null || true
    wait 2> /dev/null || true
    rm -rf "$WORK"
}
trap cleanup EXIT

step() { printf '\n== %s\n' "$*"; }
ok() { echo "   ok: $*"; PASSED=$((PASSED + 1)); }
fail() {
    echo "   FAILED: $*" >&2
    for log in "$WORK"/*.out "$WORK"/server*.log; do
        [[ -f "$log" ]] && { echo "----- $log (last 30 lines)" >&2; tail -n 30 "$log" >&2; }
    done
    exit 1
}

# wait_for FILE TEXT SECONDS: waits until FILE contains TEXT (fixed string).
wait_for() {
    local deadline=$((SECONDS + $3))
    while ! grep -qF -- "$2" "$1" 2> /dev/null; do
        ((SECONDS < deadline)) || fail "'$2' did not appear in $(basename "$1") within $3 s"
        sleep 0.2
    done
}
count() { grep -cF -- "$2" "$1" 2> /dev/null || true; }

# wait_count FILE TEXT N SECONDS: waits until TEXT appears at least N times in FILE.
wait_count() {
    local deadline=$((SECONDS + $4))
    while (($(count "$1" "$2") < $3)); do
        ((SECONDS < deadline)) || fail "'$2' did not appear $3 times in $(basename "$1") within $4 s"
        sleep 0.2
    done
}

# A "machine" is a network namespace kept alive by a sleeping process; we enter it with nsenter.
new_machine() {
    unshare --net sleep infinity &
    eval "${1}_PID=$!"
    sleep 0.2
}
run_on() { local pid_var="${1}_PID"; shift; nsenter --target "${!pid_var}" --net -- "$@"; }
# start_on MACHINE COMMAND... &  -- like run_on, but replaces the background subshell, so that
# $! is the PID of the program itself (needed to stop it with kill).
start_on() { local pid_var="${1}_PID"; shift; exec nsenter --target "${!pid_var}" --net -- "$@"; }

ip link set lo up
ip link add br0 type bridge
ip link set br0 up
number=1
for machine in server alice bob; do
    new_machine "$machine"
    pid_var="${machine}_PID"
    ip link add "$machine-sw" type veth peer name eth0 netns "${!pid_var}"
    ip link set "$machine-sw" master br0 up
    run_on "$machine" ip link set lo up
    run_on "$machine" ip addr add "10.77.0.$number/24" dev eth0
    run_on "$machine" ip link set eth0 up
    number=$((number + 1))
done
# Java writes ~/.java preferences etc.; keep the namespaces' writes out of the real home.
export HOME="$WORK/home"
mkdir -p "$HOME"

start_server() {
    start_on server java -jar "$JAR" --joint.data-dir="$WORK/data" --joint.server-name="Sim Server" \
        > "$WORK/server$1.log" 2>&1 &
    SERVER_JOB=$!
    wait_for "$WORK/server$1.log" "Started JointServerApplication" 60
    # JmDNS announces the service only after probing the network (about 5 s).
    wait_for "$WORK/server$1.log" "mDNS announcement of 'Sim Server' sent" 30
}

# Clients read their input from a FIFO (fd 7 = alice, fd 8 = bob), so we can type step by step.
start_client() { # name fd [address]
    mkfifo "$WORK/$1.in"
    start_on "$1" "$TUI" ${3:+"$3"} < "$WORK/$1.in" > "$WORK/$1.out" 2>&1 &
    eval "exec $2>\"$WORK/$1.in\""
}
type_line() { printf '%s\n' "$2" >&"$1"; } # fd text

step "Starting the server on 'server' (10.77.0.1)"
start_server 1
ok "server started and advertised via mDNS"

step "S1: discovery from the other machines"
for machine in alice bob; do
    if run_on "$machine" "$TUI" --discover > "$WORK/discover-$machine.out" 2>&1 \
            && grep -qF "Sim Server (10.77.0.1:8080)" "$WORK/discover-$machine.out"; then
        ok "$machine discovered 'Sim Server (10.77.0.1:8080)'"
    else
        fail "$machine did not discover the server: $(cat "$WORK/discover-$machine.out")"
    fi
done

step "S2: alice (via discovery) and bob (manual address) chat"
start_client alice 7
wait_for "$WORK/alice.out" "1) Sim Server (10.77.0.1:8080)" 20
type_line 7 "1"
wait_for "$WORK/alice.out" "(l)og in or (r)egister?" 10
type_line 7 "r"; type_line 7 "alice"; type_line 7 "password1"
wait_for "$WORK/alice.out" "[connected]" 15
start_client bob 8 "10.77.0.1:8080"
wait_for "$WORK/bob.out" "(l)og in or (r)egister?" 10
type_line 8 "r"; type_line 8 "bob"; type_line 8 "password1"
wait_for "$WORK/bob.out" "[connected]" 15
type_line 7 "Hello from alice"
wait_for "$WORK/bob.out" "alice: Hello from alice" 10
ok "bob received alice's message"
type_line 8 "Hi alice, bob here"
wait_for "$WORK/alice.out" "bob: Hi alice, bob here" 10
ok "alice received bob's message"

step "S3: server restart"
kill "$SERVER_JOB"
wait "$SERVER_JOB" 2> /dev/null || true
wait_for "$WORK/alice.out" "[disconnected]" 15
wait_for "$WORK/bob.out" "[disconnected]" 15
ok "both clients noticed that the server stopped"
start_server 2
type_line 7 "/reconnect"
wait_count "$WORK/alice.out" "[connected]" 2 15
type_line 7 "After the restart"
wait_for "$WORK/alice.out" "alice: After the restart" 15
[[ "$(count "$WORK/alice.out" "alice: Hello from alice")" == 1 ]] || fail "history was repeated after /reconnect"
ok "alice reconnected; old messages were not shown twice"
type_line 8 "/reconnect"
wait_count "$WORK/bob.out" "[connected]" 2 15
wait_for "$WORK/bob.out" "alice: After the restart" 15
ok "bob reconnected and got the message written while he was offline"

step "S4: pulled cable between bob and the switch (nothing is sent: no close, no reset)"
ip link set bob-sw down
wait_for "$WORK/bob.out" "No answer from the server" 40
ok "bob's heartbeat noticed the dead connection"
ip link set bob-sw up
sleep 1
type_line 8 "/reconnect"
wait_count "$WORK/bob.out" "[connected]" 3 15
type_line 8 "Back online"
wait_for "$WORK/alice.out" "bob: Back online" 20
ok "bob reconnected after the cable was back"

type_line 7 "/quit"
type_line 8 "/quit"
printf '\nAll %d checks passed.\n' "$PASSED"
