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
#   S2  alice (discovered) and bob (manual address) chat in the general chat and in a direct chat
#   S3  server restart: both clients notice it and reconnect on their own, history is not repeated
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
# Exactly this name: an older build may have left joint-server-<version>.jar next to it.
JAR="$ROOT/server/build/libs/joint-server.jar"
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
# Keep Java preferences out of the owner's home without overriding HOME.
export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Djava.util.prefs.userRoot=$WORK/prefs"

start_server() {
    start_on server java -jar "$JAR" --joint.data-dir="$WORK/data" --joint.server-name="Sim Server" \
        > "$WORK/server$1.log" 2>&1 &
    SERVER_JOB=$!
    wait_for "$WORK/server$1.log" "Started JointServerApplication" 60
    # JmDNS announces the service only after probing the network (about 5 s).
    wait_for "$WORK/server$1.log" "mDNS announcement of 'Sim Server' sent" 30
}

# Clients read their input from a FIFO (fd 7 = alice, fd 8 = bob), so we can type step by step.
# Each client has its own settings directory (like each user on their own computer) and
# speaks English, whatever the language of this computer is.
start_client() { # name fd [address]
    mkfifo "$WORK/$1.in"
    JOINT_CONFIG_DIR="$WORK/$1-config" start_on "$1" "$TUI" --lang en ${3:+"$3"} \
        < "$WORK/$1.in" > "$WORK/$1.out" 2>&1 &
    eval "exec $2>\"$WORK/$1.in\""
}
type_line() { printf '%s\n' "$2" >&"$1"; } # fd text

step "Starting the server on 'server' (10.77.0.1)"
start_server 1
ok "server started and advertised via mDNS"

step "S1: discovery from the other machines"
for machine in alice bob; do
    if run_on "$machine" "$TUI" --discover > "$WORK/discover-$machine.out" 2>&1 \
            && grep -qE "Sim Server \(10.77.0.1:27346\).*\[.*mdns" "$WORK/discover-$machine.out"; then
        ok "$machine discovered 'Sim Server (10.77.0.1:27346)'"
    else
        fail "$machine did not discover the server: $(cat "$WORK/discover-$machine.out")"
    fi
done

step "S1b/S1c: client-side packet filters (isolated namespace only)"
if ! command -v nft >/dev/null; then
    echo "   SKIP S1b multicast blocked: nft not installed"
    echo "   SKIP S1c strict stateful filter: nft not installed"
elif ! run_on bob nft add table inet joint_test 2>"$WORK/filter-error.out"; then
    echo "   SKIP S1b/S1c: nft unavailable inside namespace: $(cat "$WORK/filter-error.out")"
else
    run_on bob nft 'add chain inet joint_test input { type filter hook input priority 0; policy accept; }'
    run_on bob nft add rule inet joint_test input ip daddr 224.0.0.0/4 drop
    run_on bob "$TUI" --discover > "$WORK/multicast-blocked.out" 2>&1 || fail "multicast-blocked search failed"
    grep -q 'Sim Server.*\[.*probe' "$WORK/multicast-blocked.out" || fail "broadcast probe did not find server with multicast blocked"
    if grep -q 'Sim Server.*\[.*mdns' "$WORK/multicast-blocked.out"; then fail "mDNS passed multicast drop rule"; fi
    ok "multicast blocked: UDP broadcast probe found the server"
    run_on bob nft flush chain inet joint_test input
    run_on bob nft add rule inet joint_test input iifname lo accept
    run_on bob nft add rule inet joint_test input ct state established,related accept
    run_on bob nft add rule inet joint_test input counter drop
    run_on bob "$TUI" --discover > "$WORK/strict-filter.out" 2>&1 || fail "strict-filter search failed"
    grep -q 'Sim Server.*\[.*sweep' "$WORK/strict-filter.out" || fail "unicast sweep did not pass stateful filter"
    if grep -qE 'Sim Server.*\[.*(mdns|probe)' "$WORK/strict-filter.out"; then fail "unsolicited discovery passed strict filter"; fi
    ok "strict stateful filter: unicast subnet sweep found the server"
    run_on bob nft delete table inet joint_test
fi

step "S2: alice (via discovery) and bob (manual address) chat"
start_client alice 7
wait_for "$WORK/alice.out" "1) Sim Server (10.77.0.1:27346)" 20
type_line 7 "1"
wait_for "$WORK/alice.out" "(l)og in or (r)egister?" 10
type_line 7 "r"; type_line 7 "alice"; type_line 7 "password1"
wait_for "$WORK/alice.out" "[connected]" 15
wait_for "$WORK/alice.out" "--- #general" 15
start_client bob 8 "10.77.0.1:27346"
wait_for "$WORK/bob.out" "(l)og in or (r)egister?" 10
type_line 8 "r"; type_line 8 "bob"; type_line 8 "password1"
wait_for "$WORK/bob.out" "[connected]" 15
wait_for "$WORK/bob.out" "--- #general" 15
type_line 7 "Hello from alice"
wait_for "$WORK/bob.out" "alice: Hello from alice" 10
ok "bob received alice's message"
type_line 8 "Hi alice, bob here"
wait_for "$WORK/alice.out" "bob: Hi alice, bob here" 10
ok "alice received bob's message"
# A direct chat between the two machines, then back to the general chat.
type_line 7 "/dm bob"
wait_for "$WORK/alice.out" "--- @bob" 10
type_line 7 "only for bob"
wait_for "$WORK/bob.out" "(@alice) alice: only for bob" 10
ok "bob received alice's direct message"
type_line 7 "/open #general"
wait_count "$WORK/alice.out" "--- #general" 2 10

step "S3: server restart"
kill "$SERVER_JOB"
wait "$SERVER_JOB" 2> /dev/null || true
wait_for "$WORK/alice.out" "[disconnected] The server is shutting down (WebSocket status 1001" 15
wait_for "$WORK/bob.out" "[disconnected] The server is shutting down (WebSocket status 1001" 15
ok "both clients noticed that the server stopped"
start_server 2
# No command is typed: the clients try again by themselves (after 1, 2, 5, 10, then every 30 s).
wait_count "$WORK/alice.out" "[connected]" 2 75
wait_count "$WORK/bob.out" "[connected]" 2 75
ok "both clients reconnected on their own"
type_line 7 "After the restart"
wait_for "$WORK/alice.out" "alice: After the restart" 15
wait_for "$WORK/bob.out" "alice: After the restart" 15
[[ "$(count "$WORK/alice.out" "] alice: Hello from alice")" == 2 ]] || fail "history was repeated after reconnecting"
[[ "$(count "$WORK/bob.out" "] alice: Hello from alice")" == 1 ]] || fail "history was repeated after reconnecting"
ok "old messages were not shown again after reconnecting"

step "S4: pulled cable between bob and the switch (nothing is sent: no close, no reset)"
ip link set bob-sw down
wait_for "$WORK/bob.out" "No answer from the server" 40
ok "bob's heartbeat noticed the dead connection"
ip link set bob-sw up
# Bob's client finds the server again by itself ...
wait_count "$WORK/bob.out" "[connected]" 3 60
ok "bob reconnected on his own after the cable was back"
# ... and /reconnect opens a fresh connection on request.
type_line 8 "/reconnect"
wait_count "$WORK/bob.out" "[connected]" 4 30
type_line 8 "Back online"
wait_for "$WORK/alice.out" "bob: Back online" 20
ok "/reconnect works, and alice received bob's next message"

type_line 7 "/quit"
type_line 8 "/quit"
printf '\nAll %d checks passed.\n' "$PASSED"
