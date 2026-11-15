# Status (November 2026)

What exists, how it was verified, which defects were found and fixed, and what is technical
debt. The thesis features that do not exist yet are listed in `roadmap.md`.

## Works and is verified

| Feature | Verified by |
|---------|-------------|
| Registration, login (BCrypt, hashed session tokens) | `AuthApiTest` |
| Chat in `#general`: delivery, storage, history, order | `ChatIntegrationTest`, `TuiProcessTest`, `DesktopUiTest` |
| Messages and users survive a server restart | `RestartPersistenceTest`, `TuiProcessTest`, manual install test |
| A client that stops reading does not slow down the others | `SlowReceiverTest` |
| Client notices a lost connection and can reconnect without repeated history | `ChatConnectionTest`, `TuiProcessTest`, `DesktopUiTest`, LAN simulation S3/S4 |
| mDNS discovery between machines on one link | LAN simulation S1 (network namespaces); `mdnsTest` in the sandbox. **Fails on the developer's Arch machine** (see below) |
| Manual address when discovery fails | all integration tests, quickstart |
| Desktop client (JavaFX): server choice, login, chat, states, reconnect, log out | `DesktopUiTest` (Xvfb, screenshots); installed app operated with real mouse/keyboard events in Xvfb with a window manager |
| Terminal client: hidden password input in a real terminal, connection loss, `/reconnect` | run in a pseudo-terminal (`script`), `TuiProcessTest` |
| Per-user installation, update, uninstall, no files outside `$HOME` | sandbox run with a test `HOME` (install, 3 updates, uninstall keeping data, reinstall, purge) |
| Shared modules use only Android API 26 | animal-sniffer check in `build` |

Not verified anywhere yet: Windows, Android, two physical machines, the GitHub Actions run.

## Defects found and fixed in this stage

Each was reproduced first (test failing or measured), then fixed; the test now passes.

| Defect | Evidence before the fix | Fix |
|--------|-------------------------|-----|
| `ServerAddress.parse("host:")` accepted as `host:8080` | test failed for `host:` and `[::1]:` | colon without port is rejected |
| Invalid JSON as answer to `auth`: client waited 10 s | test hit its 3 s limit | fails at once |
| One client that stops reading stopped the whole room for 20 s | message 3 of 40 arrived after 20 088 ms | per-connection outbox and sender thread; overflow disconnects the slow client |
| `client-core` not usable on Android (`java.net.http`, `String.isBlank`) | Android API check: undefined references | `Transport` interface, JDK code in `client-jvm` |
| Dead connection not noticed (server crashed right after a message, or cable pulled) | JDK 21 `java.net.http` did not report the TCP close in that case (reproduced) | heartbeat: ping every 15 s, pong timeout 10 s |
| Discovery errors were swallowed (empty list, no reason) | review finding, code | per-interface report, `joint-tui --discover`, details in the desktop client |
| mDNS test advertised only on the first interface (JDK lists newest first, e.g. a veth) | experiment | advertises on all interfaces, retries, prints diagnostics |
| Server looked discoverable before it was (announced ~5 s after "Advertising") | measured: 4-5 s | waits for the announcement before checking |
| "Discoverable" message although no client could find the server | developer machine: message shown, `--discover` found nothing | log says "announcement sent"; `joint-server start` runs a real discovery check and prints manual addresses |
| `this-escape` warning: sender thread started in the constructor | `javac -Xlint` | `ClientConnection.open()` starts it after construction |
| Gradle 10 deprecation (`ReportingExtension.file`) | `--warning-mode all` (from the animal-sniffer plugin's default) | `reportsDir` set explicitly; build passes with `--warning-mode fail` |
| TUI printed a false `[disconnected] ... 1000: bye` on `/reconnect` | found on the developer machine | fixed there (local commit, not in the sandbox history) |
| Desktop window opened at 200x200 under openbox | screenshot | explicit window size after showing |

## mDNS on the developer machine: open, cause not yet determined

Confirmed there (stage-2 verification): `mdnsTest` and `joint-tui --discover` see `0 seen` on
`veth_host` and `wlan0`, also with the installed server running; the LAN simulation passes on
the same machine. Because publisher and searcher run on the same computer, Wi-Fi and router
are not involved (the kernel loops multicast back locally): the cause is on that computer.
Candidates whose symptom matches (from sandbox experiments): an outgoing or incoming packet
filter rule (also loaded by VPN or container software without a firewall service), or a
rule for UDP 5353. A program that shares UDP 5353 (like `adb`) did not break discovery in the
sandbox. None of this is proven for that machine. The multicast self-test (now part of the
discovery report and of the `mdnsTest` failure message) and `scripts/mdns-host-check.sh`
distinguish these cases; see `mdns-docker-check.md`, section 5. Until then: manual address.

## Technical debt

* No TLS; unauthenticated WebSocket connections are not closed by a timeout; no login rate
  limit; no logout/token revocation.
* The server does not close WebSocket sessions with status 1001 when it shuts down (clients
  see 1006 "connection lost"); a `SmartLifecycle` that closes sessions before Tomcat stops
  would fix that.
* The server does not ping clients: a client that vanishes without closing stays in the room
  until TCP gives up (its outbox limit protects the others).
* mDNS: IPv4 only; virtual interfaces (Docker, Hyper-V) are advertised too.
* `LanAddresses` exists twice (server and client-core) to keep the server independent of
  client code.
* `MdnsAdvertiser` uses `javax.jmdns.impl.ServiceInfoImpl.waitForAnnounced` (public method of
  JmDNS's implementation class) to log when the announcement was sent.
* JmDNS reports send failures only as log warnings (its discovery then just finds nothing);
  the multicast self-test makes them visible to users.
* The installed commands need JDK 21 on the machine (the JDK that built Joint is recorded);
  a bundled runtime (`jlink`/`jpackage` app image) would remove that dependency.
* JavaFX runs from the class path ("Unsupported JavaFX configuration" warning in the
  terminal); harmless, would disappear with a module path launch.
* No load/latency measurements yet (needed for the thesis experiments).
