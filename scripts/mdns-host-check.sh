#!/usr/bin/env bash
# Collects observations about mDNS/multicast on THIS computer into one report file, to find out
# why Joint's discovery fails here. Read-only: no sudo, no changes to the system, no services
# started or stopped. Commands that need root are only printed at the end, for the owner to
# decide on.
#
# Usage (Joint server running or not, both are useful):
#     scripts/mdns-host-check.sh            private report under the XDG state directory
#
# Needs the terminal client: built (./gradlew :client-tui:installDist) or installed (joint-tui).

set -uo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TUI="$ROOT/client-tui/build/install/joint-tui/bin/joint-tui"
[[ -x "$TUI" ]] || TUI="$(command -v joint-tui || true)"
[[ -x "$TUI" ]] || TUI="$HOME/.local/bin/joint-tui"
umask 077
REPORT_DIR="${XDG_STATE_HOME:-$HOME/.local/state}/joint/diagnostics"
mkdir -p "$REPORT_DIR" || exit 1
REPORT="$(mktemp "$REPORT_DIR/mdns-host-report-XXXXXXXX.txt")" || exit 1

section() { printf '\n===== %s\n' "$*"; }
run() { printf '$ %s\n' "$*"; "$@" 2>&1; printf '(exit %s)\n' "$?"; }

{
    echo "Joint mDNS host check, $(date -Is), kernel $(uname -r)"

    section "1. What a Joint client on this computer finds (with multicast self-test if nothing)"
    if [[ -x "$TUI" ]]; then
        run "$TUI" --discover
    else
        echo "joint-tui not found: run ./gradlew :client-tui:installDist first"
    fi

    section "2. Interfaces and multicast group memberships"
    run ip -br address
    run ip maddress show
    # 224.0.0.251 (mDNS) appears as FB0000E0 in /proc/net/igmp while a program has joined it.
    run cat /proc/net/igmp

    section "3. Programs using UDP port 5353 (mDNS); names only for your own processes"
    run ss -ulpn 'sport = :5353'

    section "4. Routing: policy rules (VPNs add some) and the route a multicast packet takes"
    run ip rule show
    run ip route get 224.0.0.251
    while read -r dev; do
        run ip route get 224.0.0.251 oif "${dev%@*}"   # "veth0@if5" -> "veth0"
    done < <(ip -br -4 address | awk '$1 != "lo" {print $1}')

    section "5. Packet filter: loaded kernel modules and firewall services (rules need root, see below)"
    # Module name and use count (> 0: rules or tables exist). Built-in modules do not appear here.
    run sh -c "grep -E '^(nf_tables|nft_[a-z_]+|ip_tables|iptable_[a-z]+|ip6_tables|x_tables|nf_conntrack) ' /proc/modules | cut -d' ' -f1,3 || echo 'none of these modules loaded (or built into the kernel)'"
    for unit in ufw firewalld nftables iptables docker libvirtd; do
        printf '%-10s %s\n' "$unit" "$(systemctl is-active "$unit" 2> /dev/null || true)"
    done

    section "6. UDP statistics (drops would show up as RcvbufErrors / InErrors)"
    run sh -c "grep -E '^Udp:' /proc/net/snmp"
} > "$REPORT" || exit 1

cat << EOF
Report written to: $REPORT

How to read section 1 (multicast self-test), as checked in the Joint test sandbox:
  SEND FAILED (Operation not permitted)  -> an outgoing packet filter rule blocks multicast
                                            (for example a VPN 'kill switch')
  NOT received on both ports             -> incoming multicast is dropped on this computer
  NOT received only on :5353             -> a rule for the mDNS port, or a program on port 5353
  received on both ports                 -> multicast works here; the cause is elsewhere

Further checks need root or stop a program, so they are NOT run automatically.
Only if the owner agrees:
  sudo nft list ruleset | grep -n -E '5353|224\.0\.0|multicast|drop|reject'
  sudo iptables-save | grep -n -E '5353|224\.0\.0|DROP|REJECT'
  sudo tcpdump -ni <interface> -c 20 'udp port 5353'   # while: joint-tui --discover
  adb kill-server; joint-tui --discover; adb start-server   # does adb on port 5353 matter?
EOF
