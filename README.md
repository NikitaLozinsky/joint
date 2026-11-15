# Joint

<img src="branding/joint-logo.jpg" alt="Joint logo" width="220">

Joint is an autonomous communication and task management system for software development
teams in local networks. It works without internet access: clients find the server in the
local network automatically (mDNS), or the user enters its address.

Current state: **chat slice**. A server with one chat room (`general`), registration and
login, a JavaFX desktop client and a terminal client, both installable on Linux with one
command. Messages are stored in SQLite and survive a server restart. Task boards, Git
integration, TLS and end-to-end encryption are not implemented yet: see
[`docs/status.md`](docs/status.md) and [`docs/roadmap.md`](docs/roadmap.md).

**Try it on Linux:** [`docs/quickstart-linux.md`](docs/quickstart-linux.md)
(build → install → start the server → open both clients → send a message → uninstall).

The original icon and logo are in [`branding/`](branding/). The 256 px icon is used by the
desktop window and Linux application menu; the terminal client shows an ASCII logo on startup.

## Requirements

* **JDK 21** (any distribution; on Arch Linux `jdk21-openjdk`). Nothing else: the Gradle
  wrapper downloads Gradle 9.6.0 and all libraries. If no JDK 21 is installed, Gradle can
  download one (foojay toolchain resolver).
* Linux or Windows (macOS untested). Commands use `./gradlew`; on Windows use `gradlew.bat`.

## Modules

| Module            | Java | Package                           | Purpose                                                                  |
|-------------------|------|-----------------------------------|--------------------------------------------------------------------------|
| `protocol`        | 17   | `org.milk13.joint.protocol`       | Message envelope, message types, REST bodies, JSON codec (Jackson 2)     |
| `client-core`     | 17   | `org.milk13.joint.client.core`    | Discovery (JmDNS), `AuthClient`, `ChatConnection`, `Transport` interface |
| `client-jvm`      | 17   | `org.milk13.joint.client.jvm`     | `Transport` for desktop JVMs (`java.net.http`), with a heartbeat          |
| `server`          | 21   | `org.milk13.joint.server`         | Spring Boot: REST auth, WebSocket chat, SQLite (Flyway, WAL), mDNS       |
| `client-tui`      | 21   | `org.milk13.joint.client.tui`     | Terminal client (`joint-tui`)                                           |
| `client-desktop`  | 21   | `org.milk13.joint.client.desktop` | JavaFX desktop client (`joint`)                                          |
| `packaging-linux` | -    | (`packaging/linux`)               | `buildAndInstall` / `uninstallJoint` for the current Linux user          |

`protocol` and `client-core` are shared with the future Android client: plain Java 17, no
Spring/JavaFX/desktop libraries, and **checked against the Android 8.0 (API 26) API** during
the build (animal-sniffer). Android has no `java.net.http`, so the network access is behind
the `Transport` interface; `client-jvm` implements it for desktop JVMs, an Android module
will implement it with an Android HTTP/WebSocket library. Details and the plan for Windows
and Android in the same repository: [`docs/platforms.md`](docs/platforms.md).

## Build, test, install

```bash
./gradlew build             # compile, unit + integration tests, Android API check (~30 s)
./gradlew buildAndInstall   # the same, then install for the current user (Linux)
./gradlew uninstallJoint    # remove the installation (keeps the server data)
```

`build` has no side effects; only `buildAndInstall` writes to your home directory. All test
levels (unit, integration, multi-process, simulated LAN, UI) and their commands:
[`docs/testing.md`](docs/testing.md).

## Run without installing

```bash
./gradlew :server:bootRun                               # server on port 8080, data in server/data/
./gradlew :client-tui:installDist
client-tui/build/install/joint-tui/bin/joint-tui        # search the network, then chat
client-tui/build/install/joint-tui/bin/joint-tui localhost:8080
client-tui/build/install/joint-tui/bin/joint-tui --discover   # mDNS diagnostics per interface
./gradlew :client-desktop:run                           # desktop client
```

The server JAR: `./gradlew :server:bootJar`, then
`java -jar server/build/libs/joint-server-0.1.0-SNAPSHOT.jar`.

### Server configuration

Settings are in `server/src/main/resources/application.yml`; each one can be overridden on
the command line, e.g. `joint-server run --server.port=9000 --joint.server-name="Lab 3"`.

| Property             | Default        | Meaning                                                     |
|----------------------|----------------|-------------------------------------------------------------|
| `server.port`        | `8080`         | HTTP and WebSocket port                                     |
| `joint.server-name`  | `Joint Server` | Name shown to clients that discover the server              |
| `joint.data-dir`     | `data`         | Directory of the SQLite database `joint.db`                 |
| `joint.mdns-enabled` | `true`         | Advertise the server in the local network via mDNS          |

About 5 s after start the server logs `mDNS announcement of '...' sent`. That does not prove
that clients receive it: on some machines a packet filter drops multicast. Clients can always
connect with an address (`localhost:8080` on the same computer). `joint-server start` checks
discovery for real and prints the addresses; `joint-tui --discover` explains a failure.

## Documentation

| Document | Content |
|----------|---------|
| [`docs/quickstart-linux.md`](docs/quickstart-linux.md) | Install and try Joint on Linux, step by step |
| [`docs/protocol.md`](docs/protocol.md) | REST endpoints, WebSocket envelope and message types, heartbeat |
| [`docs/testing.md`](docs/testing.md) | Test levels, exact commands, success criteria, what is not covered |
| [`docs/mdns-docker-check.md`](docs/mdns-docker-check.md) | mDNS on a plain network, in Docker, in network namespaces; diagnosing failures |
| [`docs/platforms.md`](docs/platforms.md) | One repository for Linux, Windows and Android; module boundaries; tool versions |
| [`docs/status.md`](docs/status.md) | What works and how it was verified; fixed defects; technical debt |
| [`docs/roadmap.md`](docs/roadmap.md) | Next stages: TLS, E2EE, tasks, offline sync/CRDT, Git |

## Security notes

* Passwords are stored as BCrypt hashes; session tokens are random 256-bit values, only their
  SHA-256 hashes are stored.
* There is **no TLS yet**: traffic, including passwords at login and all messages, is
  unencrypted. Use this version only in a trusted network and only with test accounts.
  TLS (transport encryption) and end-to-end encryption are separate next stages, see
  [`docs/roadmap.md`](docs/roadmap.md).

## Design decisions

* **Jackson 2.x in `protocol`**: Jackson 3 requires Android API 34+, Jackson 2.x works from
  API 26. The server's REST layer uses Spring Boot's Jackson 3; both coexist (different
  packages). WebSocket messages always go through the shared `JsonCodec`.
* **Spring JDBC (`JdbcClient`) instead of JPA/Hibernate**: plain SQL, works well with SQLite.
* **WebSocket authentication with the first message** (`auth`) instead of an HTTP header:
  works with every WebSocket client library.
* **One outbox and sender thread per connection on the server**: a client that stops reading
  cannot hold up the room (measured before the change: 20 s stall).
* **Heartbeat (ping/pong) in the client**: a lost connection is detected even when the
  network sends nothing (pulled cable, Wi-Fi gone).
