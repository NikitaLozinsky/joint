# Joint

Joint is a local-network messenger for software development teams. The current version
supports general, direct and group chats, server roles, history and saved sessions in
JavaFX and terminal clients. A running LAN server does not need a cloud account.

## Branches

- **master** contains the runnable application, build files, packaged artwork and this README.
- **dev** additionally contains tests, developer scripts, architecture, task cards, reports,
  agent instructions and Graphify. See [development documentation](../../tree/dev/docs).

Personal addresses, device identifiers, session files, keys and raw host diagnostics do not
belong in either branch. Documentation uses placeholders or reserved documentation addresses;
those addresses are examples, not connection settings.

## Requirements

JDK 21 is used to build and run the desktop, terminal and server modules. The shared
`protocol` and `client-core` modules target Java 17 and are checked against Android API 26.
An Android SDK is not required for this JVM build. There is no functional Android client yet.

## Build and run

Linux/macOS:

```bash
./gradlew build :client-desktop:installDist :client-tui:installDist --console=plain
java -jar server/build/libs/joint-server.jar
```

In another terminal:

```bash
client-desktop/build/install/joint-desktop/bin/joint-desktop
client-tui/build/install/joint-tui/bin/joint-tui --plain http://127.0.0.1:27346
```

Windows PowerShell, with JDK 21 selected:

```powershell
.\gradlew.bat build :client-desktop:installDist :client-tui:installDist --console=plain
java -jar server/build/libs/joint-server.jar
.\client-desktop\build\install\joint-desktop\bin\joint-desktop.bat
.\client-tui\build\install\joint-tui\bin\joint-tui.bat --plain http://127.0.0.1:27346
```

The default TCP and UDP beacon port is 27346. Discovery uses mDNS, broadcast and a bounded
private-subnet sweep; manual address entry remains available. Use the server's actual LAN
address when connecting from another device. Interface addresses are discovered at runtime.
The first registered account is the owner. New accounts are members by default.

For a separate test server, use a free port and a new data directory:

```bash
java -jar server/build/libs/joint-server.jar --server.port=28080 --joint.beacon.enabled=false --joint.mdns-enabled=false --joint.data-dir=./test-server-data
```

Use a separate client profile for tests, and verify `/api/server` before registering users.
The terminal commands include `/chats`, `/dm USER`, `/group TITLE USER`, `/reconnect`,
`/lang ru`, `/lang en` and `/quit`. JavaFX provides the corresponding chat, group and
language controls. Saved sessions and messages survive client/server restarts.

## Install on Linux

```bash
./gradlew :packaging-linux:buildAndInstall --console=plain
joint
joint-tui
joint-server start
```

Programs install under the current user's XDG directories. Do not update a server JAR
while a running process still uses it; prepare an independent installation or schedule a
server restart. Server data is kept separately from the application files.

## TLS and current limits

Default HTTP/WS is a test mode without encryption. Standard Spring Boot `server.ssl.*`
configuration supports an external PKCS12 certificate; JVM clients can use a dedicated
truststore with normal CA and hostname verification. The certificate must cover the actual
server address in SAN. Schannel clients also need available certificate revocation data.

Automatic certificate generation, TOFU/pinning, trust UI and downgrade protection are not
implemented. Android, boards, contacts/profiles, Git integration, deployment wizard,
application VPN/proxy profiles and an offline message queue remain planned work. External
VPN connectivity does not constitute an application VPN profile.

## Development and validation

Use **dev** for the complete test suite and the reproducible discovery experiment:

```bash
git switch dev
./gradlew build :client-desktop:guiTest --console=plain
```

See [project state](../../blob/dev/docs/agent-state.md),
[testing](../../blob/dev/docs/testing.md) and
[network scenarios](../../blob/dev/docs/network-scenarios.md).

## License

[MIT](LICENSE). Copyright (c) 2026 Joint contributors.
