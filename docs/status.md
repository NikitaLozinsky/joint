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
| mDNS discovery between machines on one link | LAN simulation S1 (network namespaces), `mdnsTest` |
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
| Server looked discoverable before it was (announced ~5 s after "Advertising") | measured: 4-5 s | logs "is now discoverable"; `joint-server start` waits for it |
| Desktop window opened at 200x200 under openbox | screenshot | explicit window size after showing |

## mDNS test failure on the developer machine

Not reproduced on that machine (it was not available). In the sandbox, the exact symptom
(empty list, no exception) appeared with a firewall rule that drops incoming UDP 5353; the
other suspects (an extra veth interface, a second process on UDP 5353) gave different
results. The test now prints, per interface, what was seen and resolved, and a hint; on the
developer machine `./gradlew :client-core:mdnsTest` and `joint-tui --discover` will show the
actual cause. See `mdns-docker-check.md`.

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
  JmDNS's implementation class) to log the real announcement.
* The installed commands need JDK 21 on the machine (the JDK that built Joint is recorded);
  a bundled runtime (`jlink`/`jpackage` app image) would remove that dependency.
* JavaFX runs from the class path ("Unsupported JavaFX configuration" warning in the
  terminal); harmless, would disappear with a module path launch.
* No load/latency measurements yet (needed for the thesis experiments).
