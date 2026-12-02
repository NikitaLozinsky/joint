#!/usr/bin/env bash
# Card 17.6: ten streaming searches per condition, only inside private network namespaces.
# Build first: ./gradlew :server:bootJar :client-tui:installDist
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
if [[ "${1:-}" != --inside ]]; then
    [[ $# == 1 ]] || { echo "usage: $0 ARTIFACT_DIRECTORY" >&2; exit 2; }
    for tool in unshare nsenter ip nft javac java python rg readlink sysctl; do command -v "$tool" >/dev/null; done
    [[ -f "$ROOT/server/build/libs/joint-server.jar" && -d "$ROOT/client-tui/build/install/joint-tui/lib" ]]
    mkdir -p -- "$1"
    OUT="$(cd "$1" && pwd)"
    [[ ! -e "$OUT/matrix.jsonl" ]] || { echo "Refusing to overwrite matrix.jsonl" >&2; exit 2; }
    javac -cp "$ROOT/client-tui/build/install/joint-tui/lib/*" -d "$OUT/classes" "$ROOT/scripts/DiscoverySample.java"
    cp -- "$ROOT/server/build/libs/joint-server.jar" "$OUT/server.jar"
    exec unshare --user --map-root-user --net --pid --mount-proc --fork "$0" --inside "$OUT"
fi
OUT="$2"
CP="$OUT/classes:$ROOT/client-tui/build/install/joint-tui/lib/*"
cleanup() { jobs -p | xargs -r kill 2>/dev/null || true; wait 2>/dev/null || true; }
trap cleanup EXIT
machine() {
    unshare --net sleep infinity & MACHINE_PID=$!
    local end=$((SECONDS + 5))
    while [[ "$(readlink "/proc/$MACHINE_PID/ns/net")" == "$(readlink /proc/self/ns/net)" ]]; do
        ((SECONDS < end)) || return 1
        sleep .02
    done
}
run() { local target="$1"; shift; nsenter --target "$target" --net -- "$@"; }
wait_for() {
    local end=$((SECONDS + 60))
    until rg -qF "$2" "$1" 2>/dev/null; do
        ((SECONDS < end)) || { tail -30 "$1" >&2; return 1; }
        sleep .2
    done
}
ip link set lo up
for bridge in br0 br1; do ip link add "$bridge" type bridge; ip link set "$bridge" up; done
machine; SERVER_NS=$MACHINE_PID
machine; CLIENT_NS=$MACHINE_PID
machine; ROUTER_NS=$MACHINE_PID
for spec in "s $SERVER_NS br0" "c $CLIENT_NS br0" "r $ROUTER_NS br0"; do
    read -r name target bridge <<< "$spec"
    ip link add "$name-sw" type veth peer name eth0 netns "$target"
    ip link set "$name-sw" master "$bridge" up
    run "$target" ip link set lo up
    run "$target" ip link set eth0 up
 done
ip link add r2-sw type veth peer name eth1 netns "$ROUTER_NS"
ip link set r2-sw master br1 up
run "$ROUTER_NS" ip link set eth1 up
run "$SERVER_NS" ip addr add 10.77.0.1/24 dev eth0
run "$CLIENT_NS" ip addr add 10.77.0.2/24 dev eth0
run "$ROUTER_NS" ip addr add 10.77.0.254/24 dev eth0
run "$ROUTER_NS" ip addr add 10.78.0.254/24 dev eth1
run "$ROUTER_NS" sysctl -qw net.ipv4.ip_forward=1
run "$CLIENT_NS" ip route add 10.78.0.0/24 via 10.77.0.254
run "$SERVER_NS" ip route add 10.78.0.0/24 via 10.77.0.254
run "$SERVER_NS" java -Xmx256m -XX:+UseSerialGC -jar "$OUT/server.jar" \
    --joint.data-dir="$OUT/data" --joint.server-name=Matrix17.6 >"$OUT/server.log" 2>&1 &
SERVER_JOB=$!
wait_for "$OUT/server.log" "mDNS announcement of 'Matrix17.6' sent"
SERVER_ID="$(cat "$OUT/data/server-id")"
run "$CLIENT_NS" nft -f - <<'NFT'
add table inet matrix
add chain inet matrix input { type filter hook input priority 0; policy accept; }
add chain inet matrix output { type filter hook output priority 0; policy accept; }
NFT
for condition in clean multicast_drop strict_client broadcast_drop address_changed routed; do
    run "$CLIENT_NS" nft flush chain inet matrix input
    run "$CLIENT_NS" nft flush chain inet matrix output
    HOST=10.77.0.1
    case "$condition" in
        multicast_drop) run "$CLIENT_NS" nft add rule inet matrix input ip daddr 224.0.0.0/4 counter drop ;;
        strict_client)
            run "$CLIENT_NS" nft add rule inet matrix input iifname lo accept
            run "$CLIENT_NS" nft add rule inet matrix input ct state established,related accept
            run "$CLIENT_NS" nft add rule inet matrix input counter drop ;;
        broadcast_drop)
            run "$CLIENT_NS" nft add rule inet matrix output ip daddr '{ 10.77.0.255, 255.255.255.255 }' counter drop ;;
        routed)
            ip link set s-sw master br1
            run "$SERVER_NS" ip addr del 10.77.0.9/24 dev eth0
            run "$SERVER_NS" ip addr add 10.78.0.1/24 dev eth0
            run "$SERVER_NS" ip route replace 10.77.0.0/24 via 10.78.0.254
            HOST=10.78.0.1 ;;
        address_changed)
            run "$SERVER_NS" ip addr del 10.77.0.1/24 dev eth0
            run "$SERVER_NS" ip addr add 10.77.0.9/24 dev eth0
            HOST=10.77.0.9 ;;
    esac
    for repeat in {1..10}; do
        log="$OUT/$condition-$repeat"
        run "$CLIENT_NS" java -Xmx96m -XX:+UseSerialGC -cp "$CP" \
            org.milk13.joint.client.core.DiscoverySample "$SERVER_ID" "$HOST" 27346 6 >"$log.json" 2>"$log.stderr"
        python - "$condition" "$repeat" "$log.json" >>"$OUT/matrix.jsonl" <<'PY'
import json,sys
r=json.load(open(sys.argv[3]));r.update(condition=sys.argv[1],repeat=int(sys.argv[2]));print(json.dumps(r))
PY
        echo "$condition $repeat/10 recorded"
    done
    run "$CLIENT_NS" nft list table inet matrix >"$OUT/$condition-nft.txt"
done
# Each cell is evidence, including expected negatives; these assertions catch broken test wiring.
python - "$OUT/matrix.jsonl" <<'PY'
import json,sys
rows=[json.loads(line) for line in open(sys.argv[1])]
assert len(rows)==60
for r in rows:
    assert r['manual_address']=='PASS',r
    f=r['first_ms'];c=r['condition']
    if c=='clean': assert {'mdns','probe','sweep'} <= f.keys(),r
    if c=='multicast_drop': assert 'mdns' not in f and {'probe','sweep'} <= f.keys(),r
    if c=='strict_client': assert set(f)=={'sweep'},r
    if c=='broadcast_drop': assert 'probe' not in f and {'mdns','sweep'} <= f.keys(),r
    if c=='routed': assert not f,r
    if c=='address_changed': assert 'sweep' in f,r
print('PASS: 60 samples, expected positive and negative discovery paths; invitations SKIP')
PY
kill "$SERVER_JOB"
wait "$SERVER_JOB" || true
