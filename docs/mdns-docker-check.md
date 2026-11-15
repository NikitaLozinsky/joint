# mDNS discovery check: plain network and Docker

Goal: find out where automatic server discovery (mDNS, service type `_joint._tcp`) works, and
decide how the server should be run.

**Result in short.** mDNS uses multicast UDP (224.0.0.251, port 5353). Multicast stays inside
one network segment (link-local), and Docker's default bridge network is a separate segment
behind NAT. So:

| How the server runs                   | Discovered by clients on other machines? | Reachable with a manual address? |
|---------------------------------------|------------------------------------------|----------------------------------|
| `java -jar` on the host               | yes                                      | yes                              |
| Docker, default bridge, `-p 8080:8080`| **no**                                   | yes (host IP + published port)   |
| Docker on Linux, `--network host`     | yes                                      | yes                              |
| Docker Desktop (Windows/macOS)        | **no** (expected, see 3.3)               | yes (published port)             |

Decision: the **executable JAR is the primary way to run the server**, a Docker image is
secondary, and **manual address entry** (`host[:port]`) is always available as fallback.

What was and was not tested in the development sandbox is marked in section 4.

## 1. Tools

* `joint-tui --discover` (or `client-tui/build/install/joint-tui/bin/joint-tui --discover`):
  searches for 3 s and prints, **per network interface**, how many announcements arrived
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

The JAR is `server/build/libs/joint-server-0.1.0-SNAPSHOT.jar`, the TUI start script is
`client-tui/build/install/joint-tui/bin/joint-tui` (`joint-tui.bat` on Windows).

## 2. Plain network (no Docker)

1. On machine A, start the server:
   ```bash
   java -jar server/build/libs/joint-server-0.1.0-SNAPSHOT.jar
   ```
   The log must contain, for every network interface, a line like
   `Advertising 'Joint Server' via mDNS (_joint._tcp.local.) on 192.168.1.10:8080`
   and about 5 s later `'Joint Server' is now discoverable via mDNS on 192.168.1.10:8080`.
   (Measured: JmDNS probes the network for 4-5 s before it announces the service; a client
   searching earlier finds nothing. `joint-server start` waits for this line.)
2. On machine B (same Wi-Fi / switch) run `joint-tui --discover`, or start the TUI without
   arguments. It must list `Joint Server (192.168.1.10:8080)`.
3. Cross-check with `avahi-browse -rt _joint._tcp` or `dns-sd -B _joint._tcp` on machine B.
4. Repeat with A and B swapped between Linux and Windows, and with the Android phone as B.

Things that block multicast on a plain network:

* **Firewall.** UDP port 5353 must be allowed in, and the server port (8080) for TCP.
  * Windows: when Java starts listening for the first time, Windows asks whether to allow it.
    Allow it for *private* networks. If the network is marked *public*, discovery fails.
  * Arch Linux with `firewalld`: `firewall-cmd --add-service=mdns --add-port=8080/tcp`
    (add `--permanent` to keep it). With `ufw`: `ufw allow 5353/udp` and `ufw allow 8080/tcp`.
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
docker run --rm --name joint-bridge -p 8080:8080 \
  -v "$PWD/server/build/libs/joint-server-0.1.0-SNAPSHOT.jar:/app/joint-server.jar:ro" \
  eclipse-temurin:21-jre java -jar /app/joint-server.jar --joint.data-dir=/tmp/joint-data
```

Expected:

* The log says `Advertising ... on 172.17.0.2:8080`: the container only knows its own bridge
  address.
* Clients on **other machines find nothing**: the multicast packets stay on the `docker0`
  bridge and never reach the physical network.
* A client **on the Docker host itself** may find `Joint Server (172.17.0.2:8080)`, because
  the host is also attached to `docker0`. That address works only on this host. Do not take
  this as proof that discovery works in the LAN.
* Manual address entry works from everywhere: `<host-LAN-IP>:8080` (the published port).

### 3.2 Host network (Linux only)

```bash
docker run --rm --name joint-host --network host \
  -v "$PWD/server/build/libs/joint-server-0.1.0-SNAPSHOT.jar:/app/joint-server.jar:ro" \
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
published port (`-p 8080:8080`) does.

To check: run the command from 3.1 in PowerShell (replace `$PWD/...` with the full Windows
path), then run the TUI on another machine (nothing found expected) and connect manually to
the Windows machine's LAN address and port 8080 (works expected). Optionally enable host
networking in Docker Desktop settings and repeat with the command from 3.2.

## 4. Results from the development sandbox

The sandbox is one Linux machine (container) with one network interface `eth0`
(192.0.2.2) and the Docker bridge `docker0` (172.17.0.1). There was no second machine, so "a
client on another machine" was simulated by listening for mDNS **only on `eth0`**: that is
exactly the traffic another machine in the LAN would receive.

| Check                                                                 | Result in sandbox                                   |
|-----------------------------------------------------------------------|-----------------------------------------------------|
| Plain JAR, discovery from a second process on the same machine        | **works**: `Joint Server (192.0.2.2:8080)` found    |
| Two TUI clients chatting (one via discovery, one via manual address)  | **works** (both on the same machine)                |
| Discovery right after the server started                              | nothing during the first 4-5 s (measured with a running browser: announcement 4.0 s after `registerService`); found at once after the "is now discoverable" log line |
| Simulated LAN: 3 network namespaces on a bridge (`lanSimulation`)     | **works**: both client machines discover the server; chat, restart, pulled cable OK |
| Docker bridge: what is visible on `eth0`                              | **nothing** (as expected)                           |
| Docker bridge: discovery on the Docker host (all interfaces)          | finds `172.17.0.2:8080` via `docker0` (host-only address) |
| Docker bridge: manual address `192.0.2.2:8080` (published port)       | **works** (register returned HTTP 201)              |
| Docker `--network host`: what is visible on `eth0`                    | **found** `Joint Server -> 192.0.2.2:8080`          |

**Not tested in the sandbox** (must be checked on real machines):

* discovery between two different physical machines (Linux, Windows, Android) on Wi-Fi/Ethernet;
* Windows firewall behaviour and Windows as server or client;
* Docker Desktop on Windows (bridge and host networking);
* networks with client isolation;
* Android (needs a `WifiManager.MulticastLock` while discovering).

## 5. Diagnosing "no server found"

Run `joint-tui --discover` (or `./gradlew :client-core:mdnsTest`) while a server runs, and
read the per-interface lines:

| Report | Meaning | What to check (read-only commands) |
|--------|---------|------------------------------------|
| `0 seen, 0 resolved` on every interface | no mDNS announcement arrived at all | firewall: `sudo nft list ruleset \| grep -n 5353`, `sudo ufw status`, `sudo firewall-cmd --list-all`; Wi-Fi client isolation; server really running and "discoverable" in its log? |
| `ERROR java.net.BindException: Address already in use` | another program holds UDP 5353 without sharing it | `ss -ulpn 'sport = :5353'` (for example `avahi-daemon` is fine, it shares the port) |
| `1 seen, 0 resolved` | the announcement arrived, but address/port could not be resolved | the server's other records are filtered; report the output |
| interface missing, listed under `skipped` | interface down, loopback, VPN (point-to-point) or without IPv4 | expected |

Experiments in the development sandbox (to explain the failure reported on the developer
machine, where `ServerDiscoveryTest` returned an empty list twice):

| Experiment | Result |
|------------|--------|
| E1 baseline, one interface | found |
| E2 extra interface `veth_host` (peer in another namespace) | the JDK lists interfaces newest first, so the old test advertised only on `veth_host`; still found in the sandbox |
| E2b veth peer down (`NO-CARRIER`) | interface is skipped as "down"; found via `eth0` |
| E3 other process on UDP 5353 with `SO_REUSEADDR` | found |
| E3 other process on UDP 5353 without `SO_REUSEADDR` | `BindException` (the old code swallowed it: empty list) |
| E4 firewall drops incoming UDP 5353 | **empty list, no exception: exactly the reported symptom**; new report shows `0 seen` everywhere |

So the most likely cause on the developer machine is a firewall rule (or something with the
same effect) that drops incoming mDNS; this is not proven. The new test (advertises on every
interface, retries for 15 s, prints the report) shows the real cause there. Changing the
firewall is the owner's decision; Joint does not change system settings. The manual address
always works.

## 6. Fallbacks if discovery is not available

1. **Manual address** (implemented): the user enters `host` or `host:port`; default port 8080.
2. **UDP broadcast** (not implemented, possible later): the client sends a broadcast to
   255.255.255.255 on a fixed port and the server answers with its port. It works in some
   networks where mDNS is filtered, but has the same problem with Docker bridge networks.
