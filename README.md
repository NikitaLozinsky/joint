# Joint

Joint is an autonomous communication and task management system for software development
teams in local networks. It works without internet access: clients find the server in the
local network automatically (mDNS), or the user enters its address.

Current state: **vertical slice**. A server with one chat room (`general`), user registration
and login, a shared client library and a minimal terminal client. Messages are stored in
SQLite and survive a server restart.

## Requirements

* **JDK 21** (any distribution, e.g. Eclipse Temurin). Nothing else: the Gradle wrapper
  downloads Gradle 9.6.0 and all libraries. If no JDK 21 is installed, Gradle can download one
  automatically (foojay toolchain resolver).
* Linux, Windows or macOS. Commands below use `./gradlew`; on Windows (cmd/PowerShell) use
  `gradlew` or `.\gradlew.bat`.

## Modules

| Module           | Java | Package                          | Purpose                                                                 |
|------------------|------|----------------------------------|-------------------------------------------------------------------------|
| `protocol`       | 17   | `org.milk13.joint.protocol`      | Message envelope, message types, REST bodies, JSON codec (Jackson)      |
| `client-core`    | 17   | `org.milk13.joint.client.core`   | Server discovery (JmDNS), `AuthClient`, `ChatConnection`; no UI code    |
| `server`         | 21   | `org.milk13.joint.server`        | Spring Boot: REST auth, WebSocket chat, SQLite (Flyway, WAL), mDNS      |
| `client-tui`     | 21   | `org.milk13.joint.client.tui`    | Minimal terminal client for debugging                                  |
| `client-desktop` | 21   | `org.milk13.joint.client.desktop`| JavaFX desktop client (empty skeleton for now)                         |

`protocol` and `client-core` will also be used by the Android client, so they contain plain
Java 17 only: no Spring, JavaFX or other desktop libraries. HTTP and WebSocket come from the
JDK (`java.net.http`).

All modules are compiled with a JDK 21 toolchain; `options.release` limits `protocol` and
`client-core` to the Java 17 API, so using a newer API there is a compile error.

## Build and test

```bash
./gradlew build
```

This compiles everything and runs all tests: protocol serialization tests, client library
tests, and server integration tests (a real server on a random port with two WebSocket
clients, plus a restart test).

The mDNS discovery test needs working multicast and is skipped by default. To run it:

```bash
JOINT_MDNS_TEST=1 ./gradlew :client-core:test --tests '*ServerDiscoveryTest'
```

## Run the server

During development:

```bash
./gradlew :server:bootRun
```

As an executable JAR (the main way to run the server):

```bash
./gradlew :server:bootJar
java -jar server/build/libs/joint-server-0.1.0-SNAPSHOT.jar
```

The server listens on port 8080, advertises itself via mDNS as `Joint Server`
(`_joint._tcp`) and stores its database in `data/joint.db` below the working directory
(with `bootRun`: `server/data/`).

### Configuration

Settings are in `server/src/main/resources/application.yml`. Each one can be overridden on the
command line, e.g. `java -jar joint-server.jar --server.port=9000 --joint.server-name="Lab 3"`,
or with `./gradlew :server:bootRun --args='--server.port=9000'`.

| Property             | Default        | Meaning                                                     |
|----------------------|----------------|-------------------------------------------------------------|
| `server.port`        | `8080`         | HTTP and WebSocket port                                     |
| `joint.server-name`  | `Joint Server` | Name shown to clients that discover the server              |
| `joint.data-dir`     | `data`         | Directory of the SQLite database `joint.db`                 |
| `joint.mdns-enabled` | `true`         | Advertise the server in the local network via mDNS          |

## Run the terminal client

```bash
./gradlew :client-tui:installDist
client-tui/build/install/joint-tui/bin/joint-tui            # search the network first
client-tui/build/install/joint-tui/bin/joint-tui localhost  # or give host[:port] directly
```

On Windows: `client-tui\build\install\joint-tui\bin\joint-tui.bat`.

The client finds servers in the local network (or lets you type an address), asks whether to
log in or register, and then joins `#general`: it shows the last 100 messages, every line you
type is sent, `/quit` leaves.

`./gradlew -q --console=plain :client-tui:run --args='localhost'` also works, but then the
password is visible while typing, because Gradle does not pass a real console to the program.

Try it: start the server, then two clients in two terminals, register two users and chat.

## Desktop client

```bash
./gradlew :client-desktop:run
```

Opens a placeholder window for now. The JavaFX plugin downloads the JavaFX 21 jars for the current
operating system.

## Documentation

* [`docs/protocol.md`](docs/protocol.md): REST endpoints, WebSocket message envelope and
  message types.
* [`docs/mdns-docker-check.md`](docs/mdns-docker-check.md): how to test discovery on a plain
  network and in Docker, and why the JAR is the primary way to run the server.

## Security notes

* Passwords are stored as BCrypt hashes (Spring Security); session tokens are random 256-bit
  values, and only their SHA-256 hashes are stored.
* There is **no TLS yet**: traffic, including passwords at login, is unencrypted. Use the
  current version only in trusted networks. Planned: a self-signed server certificate that
  clients pin on first connection (like SSH).

## Design decisions

* **Jackson 2.x in `protocol`**: Jackson 3 requires Android API 34+, Jackson 2.x works from
  API 26. The server uses Spring Boot 4, which uses Jackson 3 for its REST layer; both versions
  coexist because they use different Java packages. WebSocket messages are always encoded by
  the shared `JsonCodec`, so client and server use the same code.
* **Spring JDBC (`JdbcClient`) instead of JPA/Hibernate**: plain SQL, works well with SQLite.
* **WebSocket authentication with the first message** (`auth`) instead of an HTTP header:
  works with every WebSocket client library (also on Android and in browsers).
* **Plain console TUI** (no Lanterna): the TUI is only a debugging tool, and a line-based
  client is simpler to test and works in every terminal.
