# Linux, Windows and Android in one repository

Goal: one Git repository, one Gradle build, opened as one project in the IDE; Linux and
Windows build from the same root; the Android client is added as a module, not as a separate
repository.

## Module boundaries

```
protocol          Java 17   shared by everything: message format, REST bodies, JsonCodec  (Android-safe, checked)
client-core       Java 17   shared client logic: Messenger (chats, messages, unread,     (Android-safe, checked)
                            reconnect), JointApi, AuthClient, ChatConnection, discovery,
                            Transport interface (no HTTP/WebSocket implementation)
client-texts      Java 17   shared English/Russian strings, plural forms, errors        (Android-safe, checked)
client-jvm        Java 17   for desktop JVMs: Transport on java.net.http + heartbeat,     (Linux, Windows, macOS)
                            saved settings and session (files)
client-tui        Java 21   terminal client: full screen on Unix terminals,           (desktop)
                            line mode everywhere (Windows: line mode only)
client-desktop    Java 21   JavaFX client                                             (desktop: Linux, Windows)
server            Java 21   Spring Boot server                                        (any JVM)
packaging/linux             per-user installation (XDG)                               (Linux only)
client-android    (later)   Android app: Compose UI + Transport (e.g. OkHttp) +       (Android)
                            session in a Keystore-protected store + client-texts for app strings
packaging/windows (later)   e.g. jpackage app image / installer                       (Windows only)
```

Rules:

* Shared code (`protocol`, `client-core`, `client-texts`) never depends on a platform: no Spring, JavaFX,
  `java.net.http`, Android SDK. The build enforces the Java part: `--release 17` plus an
  **Android API 26 signature check** (animal-sniffer with the gummy-bears signature) that runs
  in `check`/`build` and needs no Android SDK. It fails, for example, on `java.net.http.*` or
  `String.isBlank()` (Java 11, missing on Android 8).
* Platform code implements small interfaces from the shared code (`Transport`), so the
  protocol and the connection logic exist only once.
* Packaging is per platform and outside `build` (no side effects in `build`).

### Why the Transport interface (verified)

Before this change `client-core` used `java.net.http` directly. The API check reported
every use of `java.net.http` (HttpClient, HttpRequest, WebSocket, ...) as an undefined
reference, plus `String.isBlank()` and `String.strip()`: the module could not have run on
Android, although it compiled with `--release 17`. Now `client-core` uses only `Transport`/`WebSocketChannel`; the JDK
implementation is in `client-jvm`. An Android implementation needs about 100 lines on top of
an HTTP/WebSocket library that exists on Android (OkHttp has both and a built-in ping interval).

## Building on Windows

Everything except `packaging-linux` and `lanSimulation` (both skip themselves on non-Linux
systems) builds the same way: `gradlew.bat build`. The JavaFX plugin picks the Windows
JavaFX jars automatically. The CI workflow builds on `windows-latest`, but that CI run has
not been verified. On 2026-12-01, Windows 11 Home x64 build 26100 with Oracle JDK 21.0.4
built both client distributions, passed unit tests (160 executed, 9 expected skips) and
all 10 headless JavaFX scenarios. The full Windows `build`/`integrationTest` remains unrun.

The terminal client starts in line mode on Windows: its full-screen mode uses Lanterna's Unix
terminal (`stty`), which a Windows console does not have. (WSL, being Linux, gets the full
screen.) Real Windows and Arch plain clients have now exchanged general/direct/group
messages, Cyrillic text and restored sessions/history over direct LAN HTTPS/WSS, with
AmneziaVPN enabled on both machines. Visible Windows JavaFX discovery, chat, automatic
reconnect and persisted history also passed. mDNS remains unsuccessful on this link;
the UDP broadcast probe finds both servers. See [the LAN/TLS report](windows-arch-lan-tls.md).

## What an Android client gets from the shared code (stages 4 and 5)

`Messenger` in `client-core` is the whole client state behind a user interface: connection
with automatic reconnect, chat list with unread counters, loaded conversations, delivery
states. It needs a `Transport`, an address, a user name and a token, and calls a listener on
its own background thread. The desktop and terminal clients are thin layers over it; an
Android client would wrap it in a `ViewModel` and show the same states with Compose. It uses
only what the Android API 26 check allows (`ScheduledExecutorService`, `CompletableFuture`,
`java.time`). What stays platform-specific, and exists only for desktop JVMs so far
(`client-jvm`): the `Transport` and where the session token is stored. Desktop and TUI use
`Messages` from `client-texts`, which loads both dictionaries as UTF-8. Android can reuse it
for app strings and keep Android resources for system-visible names.

Stage 5 added the roles to the same shared code, and it still passes the API 26 check:
`Messenger.role()` with a listener call when the role changes, `Messenger.setRole(...)`, and
`Roles` in `protocol`, whose methods say what to offer (`canStartChats`, `canWriteTo`,
`canManageGroup`, `assignable`). An Android client shows and hides the same things the desktop
client does without rules of its own.

## The Android template project (found in November 2026, not built in stages 4 and 5)

The template lies outside this repository, in `~/IdeaProjects/jointandroid`: one module
`app`, Kotlin with Jetpack Compose, one screen "Hello Android", no network code.

| Setting in the template | Value | For the move into this repository |
|-------------------------|-------|-----------------------------------|
| Android Gradle Plugin   | 9.1.1 | needs Gradle 9.3.1 or newer: this build has 9.6.0 |
| Gradle wrapper          | 9.3.1 | not needed: the module uses this repository's wrapper |
| Kotlin (Compose compiler plugin) | 2.0.21 | keep; declared in the Android module only |
| `compileSdk` / `targetSdk` | 36.1 / 36 | installed on the developer's machine: platform `android-36.1`, build tools 36.0.0, 36.1.0, 37.0.0 |
| `minSdk`                | 33    | a template default, not a decision; the shared code is checked against API 26, see risk 1 below |
| Java level              | 11    | must be 17: the shared modules are compiled for Java 17 |
| Application id          | `com.milk13.joint_android` | to decide (the Java packages here are `org.milk13.joint...`) |
| Emulator                | AVD `Medium_Phone`, system image `android-37.0` | for `connectedCheck`; the server on the host is `10.0.2.2:27346` from inside the emulator |

Not done in stage 4, and why: building the template or an Android module was not attempted,
because the developer's machine had about 1 GB of free memory and a full swap during the
session, while the Android Gradle Plugin and an emulator need several gigabytes. Nothing here
is verified by a build; the table is what the files say. The template directory was not changed.
Stage 5 (roles) did not touch Android either.

## Adding Android to the same build

### Tool versions (checked in November 2026, official Android tables)

| Android Gradle Plugin | Minimum Gradle | JDK to run the build |
|-----------------------|----------------|----------------------|
| 9.0 | 9.1.0 | 17+ |
| 9.1 | 9.3.1 | 17+ |
| 9.2 | 9.4.1 | 17+ |
| 9.3 | 9.5.0 | 17+ |
| 9.4 | 9.6.0 | 17+ |
| 9.5 (newest stable, 9.5.1) | 9.6.0 | 17+ |
| 9.6 (alpha) | 9.7.1 | 17+ |

* The current wrapper **Gradle 9.6.0 works with AGP 9.0-9.5**: no wrapper change is needed.
* JDK 21 (which the build already uses) is fine for AGP 9.x.
* **Android Studio** Rabbit 2 (2026.2.2) supports AGP up to 9.5.
* **IntelliJ IDEA** (with its Android plugin) lags behind: according to JetBrains issue
  reports, IntelliJ IDEA 2026.2 syncs AGP up to about 9.1; newer AGP versions need the
  2026.3 builds or a hidden "future AGP versions" option. This is not an official table: check
  the IDEA version you have.

**Recommendation:** use **AGP 9.1.x** for the Android module, so that the whole project
(server, desktop, TUI, Android) opens in **IntelliJ IDEA** as one project. If IntelliJ cannot
sync the Android module, open the **same root directory in Android Studio** (it is IntelliJ
based and also shows the Java/JavaFX/Spring modules); no second repository or project is
needed. Raise AGP once IntelliJ supports newer versions.

### Keeping the normal build independent of the Android SDK

An Android module needs the Android SDK to configure. So that `./gradlew build` keeps working
on machines and CI runners without it, include the module only when an SDK is configured.
Planned `settings.gradle.kts` addition (not added yet, because the Android language decision,
Kotlin or Java, is still open):

```kotlin
// Android client: only when an Android SDK is available (local.properties sdk.dir or ANDROID_HOME).
val androidSdkConfigured = providers.environmentVariable("ANDROID_HOME").isPresent
        || file("local.properties").let { it.exists() && it.readText().contains("sdk.dir") }
if (androidSdkConfigured && file("client-android").isDirectory) {
    include("client-android")
}
```

Plus `google()` in `pluginManagement` and `dependencyResolutionManagement` repositories, and
the AGP plugin version declared only in the Android module, so that machines without the
module never download it. The Android module uses `client-core` for client state and
`client-texts` for translations. Android supplies its own implementation of `Transport`.

### Open Android risks (to check with the emulator first)

1. **Records and Jackson (risk, not verified):** with `minSdk` below 34, Android's D8 compiler
   rewrites Java records into ordinary classes. Jackson 2.21 recognizes records only through
   `Class.isRecord()` (checked in its bytecode), so it would treat the protocol records as
   plain classes and could fail to deserialize them. Options: (a) `minSdk 34` (Android 14;
   the developer's phone has Android 15+), or (b) add `@JsonProperty` to the record
   components so Jackson does not depend on record detection. Decide together with `minSdk`;
   the first emulator test (deserialize every protocol message) shows whether it is needed.
2. **mDNS on Android:** JmDNS works, but the app must hold a `WifiManager.MulticastLock` and
   the permission `CHANGE_WIFI_MULTICAST_STATE`. Alternative: Android's own `NsdManager`.
3. **Cleartext traffic:** Android blocks `http://`/`ws://` by default; until TLS exists, the app
   needs a network security config that allows cleartext for local addresses.

### First Android milestone (verifiable)

An emulator test (`connectedCheck`) that: registers through `AuthClient`, opens a
`ChatConnection` with the Android `Transport`, receives the history and sends one message;
and decodes every protocol message type with `JsonCodec` (risk 1).
