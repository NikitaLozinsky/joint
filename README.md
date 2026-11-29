# Joint

<img src="branding/joint-logo-512.png" alt="Joint logo" width="220">

Joint is an autonomous communication and task management system for software development
teams in local networks. It works without internet access: clients find the server in the
local network automatically (mDNS), or the user enters its address.

Current state: **messenger slice with roles**. A server with a general chat, direct chats and
groups, registration and login, roles (owner, administrator, member, guest) and permission
checks on the server, unread counters and message history; a JavaFX desktop client and a
terminal client (full screen: chat list, chat, input field; or line by line), both in English
and Russian, both installable on Linux with one command. Several accounts (on one or more
servers) are saved and switched without the password, and a lost connection is re-established
automatically.
Messages are stored in SQLite and survive a server restart and a server update. Task boards,
Git integration, the Android client, TLS and end-to-end encryption are planned.

**Try it on Linux:** [`docs/quickstart-linux.md`](https://github.com/NikitaLozinsky/joint/blob/dev/docs/quickstart-linux.md)
(build → install → start the server → open both clients → chat → uninstall).

The application icon and logo are in [`branding/`](branding/).
The terminal client shows an ASCII logo on its start screens.

## Requirements

* **JDK 21** (any distribution; on Arch Linux `jdk21-openjdk`). Nothing else: the Gradle
  wrapper downloads Gradle 9.6.0 and all libraries. If no JDK 21 is installed, Gradle can
  download one (foojay toolchain resolver).
* Linux or Windows (macOS untested). Commands use `./gradlew`; on Windows use `gradlew.bat`.

## Modules

| Module            | Java | Package                           | Purpose                                                                  |
|-------------------|------|-----------------------------------|--------------------------------------------------------------------------|
| `protocol`        | 17   | `org.milk13.joint.protocol`       | Message envelope, message types, REST bodies, JSON codec (Jackson 2), the rules of the roles (`Roles`) |
| `client-core`     | 17   | `org.milk13.joint.client.core`    | `Messenger` (chat list, messages, unread counters, reconnect), `JointApi`, `AuthClient`, `ChatConnection`, discovery (JmDNS), `Transport` interface |
| `client-jvm`      | 17   | `org.milk13.joint.client.jvm`     | For desktop JVMs: `Transport` on `java.net.http` with a heartbeat, saved settings and session, English/Russian texts |
| `server`          | 21   | `org.milk13.joint.server`         | Spring Boot: REST, WebSocket, chats, roles and permissions, SQLite (Flyway, WAL), mDNS |
| `client-tui`      | 21   | `org.milk13.joint.client.tui`     | Terminal client (`joint-tui`): full screen (`screen`, Lanterna) or line mode |
| `client-desktop`  | 21   | `org.milk13.joint.client.desktop` | JavaFX desktop client (`joint`)                                          |
| `packaging-linux` | -    | (`packaging/linux`)               | `buildAndInstall` / `uninstallJoint` for the current Linux user          |

`protocol` and `client-core` are shared with the future Android client: plain Java 17, no
Spring/JavaFX/desktop libraries, and **checked against the Android 8.0 (API 26) API** during
the build (animal-sniffer). Android has no `java.net.http`, so the network access is behind
the `Transport` interface; `client-jvm` implements it for desktop JVMs, an Android module
will implement it with an Android HTTP/WebSocket library. Details and the plan for Windows
and Android in the same repository: [`docs/platforms.md`](https://github.com/NikitaLozinsky/joint/blob/dev/docs/platforms.md).

## Build, test, install

```bash
./gradlew build             # compile, unit + integration tests, Android API check (several minutes)
./gradlew buildAndInstall   # the same, then install for the current user (Linux)
./gradlew uninstallJoint    # remove the installation (keeps the server data)
scripts/iteration-build.sh  # build + tests + install, then print the installed build (version)
```

**Version.** Every program shows the release version, build number and Git commit. The server JAR is `server/build/libs/joint-server.jar`.

`build` has no side effects; only `buildAndInstall` writes to your home directory. All test
levels (unit, integration, multi-process, simulated LAN, UI) and their commands:
[`docs/testing.md`](https://github.com/NikitaLozinsky/joint/blob/dev/docs/testing.md).

## Run without installing

```bash
./gradlew :server:bootRun                               # server on port 8080, data in server/data/
./gradlew :client-tui:installDist
client-tui/build/install/joint-tui/bin/joint-tui        # continue the saved session, or search the network
client-tui/build/install/joint-tui/bin/joint-tui localhost:8080
client-tui/build/install/joint-tui/bin/joint-tui --lang ru localhost:8080   # Russian (remembered)
client-tui/build/install/joint-tui/bin/joint-tui --plain localhost:8080     # line mode
client-tui/build/install/joint-tui/bin/joint-tui --discover   # mDNS diagnostics per interface
./gradlew :client-desktop:run                           # desktop client
```

In a terminal, `joint-tui` uses the whole window: the chat list with unread counters on the
left, the open chat on the right (your messages at the right, the others' at the left), the
input field below it and the keys in the bottom line: Tab moves between the panels, Enter opens
a chat or sends, Shift+Enter starts a new line in a message (Ghostty, kitty, Alacritty, foot,
xterm; in other terminals Alt+Enter), Ctrl+N new direct chat, Ctrl+G new group, Ctrl+A add a member, Ctrl+P people
and roles, Ctrl+L log out, F3 saved accounts, F2 language, F1 all keys, Esc quit (the session is
kept). Without a
terminal (a pipe, a script), on Windows, with `TERM=dumb` or with `--plain` it works line by
line; there `/help` lists the commands: `/chats`, `/open`, `/dm USER`,
`/group TITLE USER ...`, `/add USER`, `/users`, `/whoami`, `/role USER admin|member|guest`,
`/older`, `/reconnect`, `/lang en|ru`, `/accounts`, `/switch N`, `/logout`, `/quit` (they work
in the full-screen input
field too). In the desktop client the same functions are behind **New chat**, **New group**,
**Add member**, **People and roles** and the settings button next to your name.

The first user who registers on a server is its owner; what each role may do is described in
[`docs/quickstart-linux.md`](https://github.com/NikitaLozinsky/joint/blob/dev/docs/quickstart-linux.md), section 5, and exactly in
[`docs/protocol.md`](https://github.com/NikitaLozinsky/joint/blob/dev/docs/protocol.md), section 2.4.

### Saved accounts

Every login is saved as an account ("server · user"; the password never). With one saved
account a client starts straight in the chats; with several it shows the list of saved
accounts: **Log in** continues the chosen one without the password, **Remove** forgets it (and
ends its session on the server if it can be reached), **Other account** logs in with another
user on the same server, **Other server** goes to the server choice. While chatting, switch with
**Settings → Switch account** (desktop), F3 or `/accounts` (full-screen terminal), or
`/accounts` and `/switch N` (line mode, which continues the account used last at the start).
**Log out** removes only the current account. An account whose session has ended (expired after
30 days, or ended on the server) leads to the login with the server and the user name filled in.

Both clients keep their settings, servers and accounts in `~/.config/joint` (Windows:
`%APPDATA%\Joint`): `settings.json`, `servers.json` and `accounts.json`. The files of earlier
versions (`settings.json` with servers, `session.json`) are taken over automatically at the first
start; the old ones are kept as `session.json.bak` and `settings.json.bak`.
`JOINT_CONFIG_DIR` chooses another directory, for example for a completely separate set of
accounts: `JOINT_CONFIG_DIR=/tmp/second joint-tui localhost:8080`.

The server JAR: `./gradlew :server:bootJar`, then
`java -jar server/build/libs/joint-server.jar`.

### Server configuration

Settings are in `server/src/main/resources/application.yml`; each one can be overridden on
the command line, e.g. `joint-server run --server.port=9000 --joint.server-name="Lab 3"`.

| Property             | Default        | Meaning                                                     |
|----------------------|----------------|-------------------------------------------------------------|
| `server.port`        | `8080`         | HTTP and WebSocket port                                     |
| `joint.server-name`  | `Joint Server` | Name shown to clients that discover the server              |
| `joint.data-dir`     | `data`         | Directory of the SQLite database `joint.db`                 |
| `joint.mdns-enabled` | `true`         | Advertise the server in the local network via mDNS          |
| `joint.default-role` | `member`       | Role of a new user: `member` or `guest` (the first user is always the owner) |

About 5 s after start the server logs `mDNS announcement of '...' sent`. That does not prove
that clients receive it: on some machines a packet filter drops multicast. Clients can always
connect with an address (`localhost:8080` on the same computer). `joint-server start` checks
discovery for real and prints the addresses; `joint-tui --discover` explains a failure.

## REST API

Requests marked as requiring a token use the `Authorization: Bearer <token>` header.
The current server returns `"features":[]` in its server information response.

| Method and path                   | Token | Purpose                                             |
|-----------------------------------|-------|-----------------------------------------------------|
| `GET /api/server`                 | no    | server name, protocol version and capabilities             |
| `POST /api/auth/register`         | no    | create an account, returns a token                  |
| `POST /api/auth/login`            | no    | returns a token                                     |
| `POST /api/auth/logout`           | yes   | revokes the token of the request                    |
| `GET /api/me`                     | yes   | the user the token belongs to, with their role      |
| `GET /api/users?q=part`           | yes   | the other users of the server with their roles (not for guests) |
| `PUT /api/users/{name}/role`      | yes   | change the role of a user (owner and administrators) |
| `GET /api/chats`                  | yes   | the chats of the user                               |
| `POST /api/chats`                 | yes   | open a direct chat or create a group (not for guests) |
| `GET /api/chats/{id}/messages`    | yes   | messages of a chat (members only)                   |
| `POST /api/chats/{id}/read`       | yes   | mark messages as read (members only)                |
| `POST /api/chats/{id}/members`    | yes   | add a user to a group (its owner, or a member of it who is owner or administrator of the server) |

## Documentation

| Document | Content |
|----------|---------|
| [`docs/quickstart-linux.md`](https://github.com/NikitaLozinsky/joint/blob/dev/docs/quickstart-linux.md) | Install and try Joint on Linux, step by step |
| [`docs/protocol.md`](https://github.com/NikitaLozinsky/joint/blob/dev/docs/protocol.md) | REST endpoints, chats, roles and permissions, WebSocket envelope and message types, heartbeat |
| [`docs/testing.md`](https://github.com/NikitaLozinsky/joint/blob/dev/docs/testing.md) | Test levels, exact commands, success criteria, what is not covered |
| [`docs/mdns-docker-check.md`](https://github.com/NikitaLozinsky/joint/blob/dev/docs/mdns-docker-check.md) | mDNS on a plain network, in Docker, in network namespaces; diagnosing failures |
| [`docs/platforms.md`](https://github.com/NikitaLozinsky/joint/blob/dev/docs/platforms.md) | One repository for Linux, Windows and Android; module boundaries; tool versions |

## Security notes

* Passwords are stored as BCrypt hashes; session tokens are random 256-bit values, only their
  SHA-256 hashes are stored on the server.
* The server decides who may do what: every chat operation checks that the user is a member,
  and then the user's role (owner, administrator, member, guest), read from the database for
  each request. A role never opens a chat: the owner and the administrators of a server cannot
  read a direct chat or group they are not a member of. (Whoever can read the server's
  database file can read everything; there is no end-to-end encryption.) The checks have
  negative tests, see [`docs/testing.md`](https://github.com/NikitaLozinsky/joint/blob/dev/docs/testing.md).
* Registration is open: anyone who can reach the server can create an account. With
  `joint.default-role=guest` a new account can only read the general chat until the owner or
  an administrator makes it a member.
* There is **no TLS yet**: traffic, including passwords at login and all messages, is
  unencrypted. Use this version only in a trusted network and only with test accounts; the
  login screen says so.
* Texts of other users (messages, names, chat titles) are cleaned before the terminal client
  prints them: they cannot send escape sequences to the terminal.
* A client saves the session tokens of its accounts (never the passwords) in
  `~/.config/joint/accounts.json`, readable by the user's account only (`rw-------`). Other
  programs of the same user can read it, as with SSH keys. **Log out** removes that account
  from the file and revokes its token on the server; the other accounts stay.
* Before a newer server changes the database schema, it saves a copy of the database in
  `<data-dir>/backups/`.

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
* **Roles belong to the server, not to a chat, and are not part of the session**: the role is
  read from the database for every check, so a change applies at once, also to connections and
  tokens that exist. The rules are one class (`Roles` in `protocol`): the server decides with
  it, the clients use the same methods only to hide what would be refused.
* **Clients skip messages of a type they do not know**, so a newer server can tell about new
  things without breaking them; the server stays strict towards clients.
* **One client state for every user interface** (`Messenger` in `client-core`): chat list,
  messages, unread counters, delivery states and reconnecting are implemented and tested once;
  the JavaFX and terminal clients only show that state, and the Android client will do the same.
* **History over REST, new messages over WebSocket**: a client connects the WebSocket first
  and reads the history afterwards, so nothing falls between the two; a message that arrives
  both ways is recognized by its id.
* **Texts in resource files** (`messages.properties`, `messages_ru.properties`): the server
  sends stable error codes, the clients translate them.
