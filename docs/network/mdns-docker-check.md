# mDNS discovery check: plain network and Docker

Goal: find out where automatic server discovery (mDNS, service type `_joint._tcp`) works, and
decide how the server should be run.

**Result in short.** mDNS uses multicast UDP (224.0.0.251, port 5353). Multicast stays inside
one network segment (link-local), and Docker's default bridge network is a separate segment
behind NAT. So:

| How the server runs                   | Discovered by clients on other machines? | Reachable with a manual address? |
|---------------------------------------|------------------------------------------|----------------------------------|
| `java -jar` on the host               | yes                                      | yes                              |
| Docker, default bridge, `-p 27346:27346`| **no**                                   | yes (host IP + published port)   |
| Docker on Linux, `--network host`     | yes                                      | yes                              |
| Docker Desktop (Windows/macOS)        | **no** (expected, see 3.3)               | yes (published port)             |

Decision: the **executable JAR is the primary way to run the server**, a Docker image is
secondary, and **manual address entry** (`host[:port]`) is always available as fallback.

What was and was not tested in the development sandbox is marked in section 4.

## 1. Tools

* `joint-tui --discover` (or `client-tui/build/install/joint-tui/bin/joint-tui --discover`):
  runs the combined 6–8 s discovery and prints, **per network interface**, how many announcements arrived
  ("seen"), how many servers were resolved, any error, the skipped interfaces and a hint.
  Exit code 0 if a server was found. The desktop client shows the same details when it finds
  nothing.
* `./gradlew :client-core:mdnsTest`: advertises a fake server on every interface of this
  machine and discovers it; on failure it prints the same per-interface report.
* `./gradlew lanSimulation` (Linux, no root): three simulated machines in network namespaces,
  see `testing.md`. Shows whether Joint's discovery works between machines, independent of
  this machine's firewall and Wi-Fi.
* The Joint TUI client: it searches the network on start and lists what it finds.
* Linux: `avahi-browse -rt _joint._tcp` (package `avahi`; on Arch: `pacman -S avahi`, and the
  `avahi-daemon` service must be running).
* Windows: `dns-sd -B _joint._tcp` (comes with Apple Bonjour, e.g. from iTunes or the Bonjour
  SDK). Windows 10/11 also answer mDNS natively, but have no command line browser.
* Android: any "mDNS / Bonjour browser" app, or later the Joint app itself.

Build the server JAR and the TUI first:

```bash
./gradlew :server:bootJar :client-tui:installDist
```

The JAR is `server/build/libs/joint-server.jar`, the TUI start script is
`client-tui/build/install/joint-tui/bin/joint-tui` (`joint-tui.bat` on Windows).

## 2. Plain network (no Docker)

1. On machine A, start the server:
   ```bash
   java -jar server/build/libs/joint-server.jar
   ```
   The log must contain, for every network interface, a line like
   `Advertising 'Joint Server' via mDNS (_joint._tcp.local.) on 192.0.2.10:27346`
   and about 5 s later `mDNS announcement of 'Joint Server' sent on 192.0.2.10:27346`.
   (Measured: JmDNS probes the network for 4-5 s before it announces the service; a client
   searching earlier finds nothing.) The line means "sent", not "received": `joint-server
   start` therefore runs a real discovery from the same computer and reports the result.
2. On machine B (same Wi-Fi / switch) run `joint-tui --discover`, or start the TUI without
   arguments. It must list `Joint Server (192.0.2.10:27346)`.
3. Cross-check with `avahi-browse -rt _joint._tcp` or `dns-sd -B _joint._tcp` on machine B.
4. Repeat with A and B swapped between Linux and Windows, and with the Android phone as B.

Things that block multicast on a plain network:

* **Firewall.** UDP port 5353 must be allowed in, and the server port (27346) for TCP.
  * Windows: when Java starts listening for the first time, Windows asks whether to allow it.
    Allow it for *private* networks. If the network is marked *public*, discovery fails.
  * Arch Linux with `firewalld`: `firewall-cmd --add-service=mdns --add-port=27346/tcp`
    (add `--permanent` to keep it). With `ufw`: `ufw allow 5353/udp` and `ufw allow 27346/tcp`.
* **Wi-Fi client isolation** ("AP isolation", typical for guest networks and many university
  networks): devices cannot see each other at all. Only manual address entry to a reachable
  address helps (or a different network).
* **Different subnets or VLANs**: multicast is not routed between them.
* **VPN** on one of the machines can capture the traffic; switch it off for the test.

## 3. Docker

The checks use the stock image `eclipse-temurin:21-jre` with the JAR mounted into the
container, so no Joint image is needed (building an image is out of scope for now).

### 3.1 Default bridge network

```bash
docker run --rm --name joint-bridge -p 27346:27346 \
  -v "$PWD/server/build/libs/joint-server.jar:/app/joint-server.jar:ro" \
  eclipse-temurin:21-jre java -jar /app/joint-server.jar --joint.data-dir=/tmp/joint-data
```

Expected:

* The log says `Advertising ... on 192.0.2.2:27346`: the container only knows its own bridge
  address.
* Clients on **other machines find nothing**: the multicast packets stay on the `docker0`
  bridge and never reach the physical network.
* A client **on the Docker host itself** may find `Joint Server (192.0.2.2:27346)`, because
  the host is also attached to `docker0`. That address works only on this host. Do not take
  this as proof that discovery works in the LAN.
* Manual address entry works from everywhere: `<host-LAN-IP>:27346` (the published port).

### 3.2 Host network (Linux only)

```bash
docker run --rm --name joint-host --network host \
  -v "$PWD/server/build/libs/joint-server.jar:/app/joint-server.jar:ro" \
  eclipse-temurin:21-jre java -jar /app/joint-server.jar --joint.data-dir=/tmp/joint-data
```

Expected: the container uses the host's network interfaces directly, the log shows the host's
LAN address, and clients on other machines discover the server as with the plain JAR.
`-p` is not needed (and ignored) with `--network host`.

### 3.3 Docker Desktop on Windows (and macOS)

Docker Desktop runs the Linux containers inside a virtual machine. The bridge network and
`docker0` live inside that VM and are not reachable from the Windows host. The `host` network
driver is only an opt-in feature of newer Docker Desktop versions (4.34+), and "host" there
means the VM, not the Windows machine, so multicast from the container is not expected to reach
the physical LAN. Expected result: discovery does not work; manual address entry with a
published port (`-p 27346:27346`) does.

To check: run the command from 3.1 in PowerShell (replace `$PWD/...` with the full Windows
path), then run the TUI on another machine (nothing found expected) and connect manually to
the Windows machine's LAN address and port 27346 (works expected). Optionally enable host
networking in Docker Desktop settings and repeat with the command from 3.2.

## 4. Results from the development sandbox

The sandbox is one Linux machine (container) with one network interface `eth0`
(192.0.2.2) and the Docker bridge `docker0` (192.0.2.1). There was no second machine, so "a
client on another machine" was simulated by listening for mDNS **only on `eth0`**: that is
exactly the traffic another machine in the LAN would receive.

| Check                                                                 | Result in sandbox                                   |
|-----------------------------------------------------------------------|-----------------------------------------------------|
| Plain JAR, discovery from a second process on the same machine        | **works**: `Joint Server (192.0.2.2:27346)` found    |
| Two TUI clients chatting (one via discovery, one via manual address)  | **works** (both on the same machine)                |
| Discovery right after the server started                              | nothing during the first 4-5 s (measured with a running browser: announcement 4.0 s after `registerService`); found at once after the "is now discoverable" log line |
| Simulated LAN: 3 network namespaces on a bridge (`lanSimulation`)     | **works**: both client machines discover the server; chat, restart, pulled cable OK |
| Docker bridge: what is visible on `eth0`                              | **nothing** (as expected)                           |
| Docker bridge: discovery on the Docker host (all interfaces)          | finds `192.0.2.2:27346` via `docker0` (host-only address) |
| Docker bridge: manual address `192.0.2.2:27346` (published port)       | **works** (register returned HTTP 201)              |
| Docker `--network host`: what is visible on `eth0`                    | **found** `Joint Server -> 192.0.2.2:27346`          |

**Not tested in the sandbox** (must be checked on real machines):

* discovery between two different physical machines (Linux, Windows, Android) on Wi-Fi/Ethernet;
* Windows firewall behaviour and Windows as server or client;
* Docker Desktop on Windows (bridge and host networking);
* networks with client isolation;
* Android (needs a `WifiManager.MulticastLock` while discovering).

## 5. Diagnosing "no server found"

### 5.1 First question: does it fail on the same computer?

When the server and the searching client run on **the same computer** (as in `mdnsTest`, or
`joint-tui --discover` next to a local server), the kernel delivers the multicast packets to
the local listeners itself ("multicast loopback"). Wi-Fi, switch and router are not involved,
so Wi-Fi client isolation or a router setting cannot be the cause: the cause is on this
computer. Only if same-computer discovery works but another device does not find the server,
look at the network (section 2).

### 5.2 Read the discovery report

`joint-tui --discover` (and the `mdnsTest` failure message, and the desktop client's details)
show per interface how many announcements were **seen** and **resolved**, errors, skipped
interfaces, and, when nothing was found, a **multicast self-test**: this computer sends a
harmless mDNS query on each interface to the mDNS group (224.0.0.251, UDP 5353) and to an
unused group and port (239.255.77.77, UDP 45353), and checks that it receives it itself.

Reproduced causes in the Joint sandbox (server running on the same computer):

| Cause (simulated) | Discovery | Self-test 224.0.0.251:5353 | Self-test 239.255.77.77:45353 | Verdict printed |
|-------------------|-----------|----------------------------|-------------------------------|-----------------|
| none | found | - | - | - |
| outgoing packet filter drops multicast (like a VPN kill switch) | 0 seen, no error | SEND FAILED (Operation not permitted) | SEND FAILED | outgoing rule |
| incoming packet filter drops multicast | 0 seen | NOT received | NOT received | incoming multicast dropped on this computer |
| incoming rule only for UDP 5353 | 0 seen | NOT received | received | problem specific to port 5353 |
| other program holds UDP 5353 exclusively | BindException | cannot listen | received | port held exclusively |
| other program shares UDP 5353 (like `adb`) | **found** | - | - | - |

(JmDNS itself reports a failed send only as a log warning; the self-test makes it visible.)

### 5.3 Collect evidence on a machine: `scripts/mdns-host-check.sh`

Read-only, no sudo: runs the discovery report with the self-test, lists interfaces and
multicast memberships (`ip maddress`, `/proc/net/igmp`), programs on UDP 5353 (`ss`), policy
routing and the multicast route per interface (`ip rule`, `ip route get 224.0.0.251 oif ...`),
loaded packet filter modules and firewall services, UDP counters. It writes a private report under `${XDG_STATE_HOME:-$HOME/.local/state}/joint/diagnostics/`
and prints, but does not run, the checks that need root or stop a program (nftables and
iptables rules, `tcpdump` on UDP 5353, `adb kill-server` for a comparison). Those are the
owner's decision; Joint never changes system settings.

### 5.4 Status on the developer's Arch machine (stage-2 verification)

Observed: `0 seen, 0 resolved` on `veth_host` and `wlan0` in `mdnsTest` and with the installed
server; `amn0` (point-to-point, VPN?) skipped; the LAN simulation passes on the same machine;
`adb` uses UDP 5353; the services `ufw`, `firewalld`, `nftables`, `iptables` are inactive
(rules can still be loaded by other software). Matching candidates from 5.2: an outgoing or
incoming packet filter rule, or a rule for UDP 5353. **Not determined yet**: the next run of
`mdnsTest` or `scripts/mdns-host-check.sh` on that machine shows the self-test result, which
selects one of the rows above. Until then: manual address (`localhost:27346`).

## 6. Discovery fallbacks (updated in card 17.1)

1. **Manual address** (implemented): the user enters `host` or `host:port`; default port 27346.
2. **UDP broadcast** (implemented in card 17.1): requests to each interface's broadcast
   address and 255.255.255.255, three times, ephemeral client ports. The server's beacon listens
   on UDP 27346 and reports the actual HTTP port. No periodic server broadcasts.
3. **Private-subnet unicast sweep** (implemented in card 17.1): starts after 1.5 s if nothing
   was found; bounded to at most 512 targets per interface and two paced passes (C8). It can
   pass a stateful incoming client filter. It cannot pass a firewall that rejects the server's
   incoming port, client isolation or a missing route. A setting can disable subnet queries.

`joint-tui --discover` now combines all three methods and reports which found each space;
full discovery takes about 6–8 s including cleanup, and an empty result also includes the
multicast self-test. The tables in sections 3–5 describe historical mDNS-only experiments.
For the current packet-filter matrix see the card 17.1 report and `docs/testing.md`.
