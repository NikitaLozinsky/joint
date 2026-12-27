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
client-okhttp     Java 17   Transport on OkHttp 5.5.1; D8 matrix PASS, API 26 checked  (JVM/Android)
client-jvm        Java 17   ClientTransports factory, saved settings and sessions      (Linux, Windows, macOS)
client-tui        Java 21   terminal client: full screen on Unix terminals,           (desktop)
                            line mode everywhere (Windows: line mode only)
client-desktop    Java 21   JavaFX client                                             (desktop: Linux, Windows)
server            Java 21   Spring Boot server                                        (any JVM)
packaging/linux             per-user installation (XDG)                               (Linux only)
client-android    Java 17   Kotlin/Compose + OkHttp + client-core/client-texts       (Android API 26+)
                            manual address, login/register, general chat; token in memory
packaging/windows (later)   e.g. jpackage app image / installer                       (Windows only)
```

Rules:

* Shared code (`protocol`, `client-core`, `client-texts`, `client-okhttp`) never depends on a platform: no Spring, JavaFX,
  `java.net.http`, Android SDK. The build enforces the Java part: `--release 17` plus an
  **Android API 26 signature check** (animal-sniffer with the gummy-bears signature) that runs
  in `check`/`build` and needs no Android SDK. It fails, for example, on `java.net.http.*` or
  `String.isBlank()` (Java 11, missing on Android 8).
* `client-okhttp` implements the `Transport` interface defined in `client-core`.
* Packaging is per platform and outside `build` (no side effects in `build`).

### Why the Transport interface (verified)

Before this change `client-core` used `java.net.http` directly. The API check reported
every use of `java.net.http` (HttpClient, HttpRequest, WebSocket, ...) as an undefined
reference, plus `String.isBlank()` and `String.strip()`: the module could not have run on
Android, although it compiled with `--release 17`. The core now uses only `Transport` and
`WebSocketChannel`.

### Shared transport (card 8.2)

JavaFX, both TUI modes, Android and server integration tests use `OkHttpTransport` for
HTTP and WebSocket. JVM clients create one instance per application through
`ClientTransports.create()`. It survives account changes and reconnects. Exiting the
client closes active channels, cancels HTTP requests and releases the dispatcher and pool.
`TransportTestSupport` owns and closes each test’s instances. The JDK implementation and
the test selector have been removed. See [acceptance](reports/cards/CARD8_2_OKHTTP_CLIENTS_2026-12-21.md).

## Building on Windows

Everything except `packaging-linux` and `lanSimulation` (both skip themselves on non-Linux
systems) builds the same way: `gradlew.bat build`. The JavaFX plugin picks the Windows
JavaFX jars automatically. The [dev build on Linux and Windows](https://github.com/NikitaLozinsky/joint/actions/runs/51980823916) passed at `32b51a7`. On 2026-12-01, Windows 11 Home x64 build 26100 with Oracle JDK 21.0.4
built both client distributions, passed unit tests (160 executed, 9 expected skips) and
all 10 headless JavaFX scenarios. Later checks included a [full Windows build](agent-state.md).

The terminal client starts in line mode on Windows: its full-screen mode uses Lanterna's Unix
terminal (`stty`), which a Windows console does not have. (WSL, being Linux, gets the full
screen.) Real Windows and Arch plain clients have now exchanged general/direct/group
messages, Cyrillic text and restored sessions/history over direct LAN HTTPS/WSS, with
AmneziaVPN enabled on both machines. Visible Windows JavaFX discovery, chat, automatic
reconnect and persisted history also passed. On this link, broadcast worked and mDNS initially failed. See [the LAN/TLS report](network/windows-arch-lan-tls.md) and the [later multicast diagnosis](network/network-scenarios.md).

## What an Android client gets from the shared code (stages 4 and 5)

`Messenger` in `client-core` is the whole client state behind a user interface: connection
with automatic reconnect, chat list with unread counters, loaded conversations, delivery
states. It needs a `Transport`, an address, a user name and a token, and calls a listener on
its own background thread. The desktop and terminal clients are thin layers over it; an
Android client wraps it in application-level `JointSession` and publishes StateFlow to Compose. It uses
only what the Android API 26 check allows (`ScheduledExecutorService`, `CompletableFuture`,
`java.time`). All clients use `client-okhttp` for network requests. Session storage remains
platform-specific. JavaFX and TUI use `ClientStore` from `client-jvm`, while Android keeps
the token in memory. All clients use `Messages` from `client-texts`, which loads both
dictionaries as UTF-8.

Stage 5 added the roles to the same shared code, and it still passes the API 26 check:
`Messenger.role()` with a listener call when the role changes, `Messenger.setRole(...)`, and
`Roles` in `protocol`, whose methods say what to offer (`canStartChats`, `canWriteTo`,
`canManageGroup`, `assignable`). An Android client shows and hides the same things the desktop
client does without rules of its own.

## The Android template project (found in November 2026, not built in stages 4 and 5)

Historical template configuration, retained for comparison with the unchanged original.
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
session, while the Android Gradle Plugin and an emulator need several gigabytes. At that historical point, nothing in the table
was verified by a build; the later original-template FAIL and integrated-client results are below. The template directory was not changed.
Stage 5 (roles) did not touch Android either.

## Adding Android to the same build

### Physical Android preparation, 2026-12-05

A Samsung A50 running Android 11 (API 30) is available through authorized USB ADB.
scrcpy 5.0.1 mirrors it successfully; sending HOME and inspecting the Android UI hierarchy
confirmed control. No Android MCP is needed for this setup. The separate template remains
unchanged: it displays `Hello Android`, has no Joint networking, and its minSdk 33 excludes
this phone. Building a template does not verify Android chat or direct LAN connectivity.
See [card 8.3 evidence and build results](reports/cards/CARD8_3_ANDROID_DEVICE_CHECK_2026-12-05.md).
The unchanged template build failed in `checkDebugAarMetadata`: AndroidX core/core-ktx
1.19.1 require compileSdk 37 while the template selects 36.1. This failure is separate
from the minimum-SDK installation restriction and the missing Joint client implementation.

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

`settings.gradle.kts` now loads `local.properties` with `java.util.Properties`, or uses
`ANDROID_HOME`, and includes `client-android` only when the configured SDK directory exists.
Google Maven is restricted to Android-related groups; Android version-catalog keys are separate.
A clean copy without SDK and `local.properties` passed JVM `build` in 6m23s (I9).
The original standalone template remains unchanged.

### Android compatibility and remaining risks

1. **Records and Jackson:** the integrated module uses minSdk 26. All 24 shared golden JSON
   samples passed DTO-content checks and round-trip on physical ART API 30, including records
   desugaring with explicit D7 annotations. API 26 emulator execution remains SKIP; the API 26
   signature check alone does not replace this runtime test.
2. **mDNS on Android:** JmDNS works, but the app must hold a `WifiManager.MulticastLock` and
   the permission `CHANGE_WIFI_MULTICAST_STATE`. Alternative: Android's own `NsdManager`.
3. **Cleartext traffic:** Android blocks `http://`/`ws://` by default; the current Android
   spike permits cleartext for testing. The shared TLS policy is available. Android confirmation
   and storage of certificate trust still require [13.2](../tasks/13/13.2.md).

### First Android milestone (verifiable)

An emulator test (`connectedCheck`) that: registers through `AuthClient`, opens a
`ChatConnection` with the Android `Transport`, receives the history and sends one message;
and decodes every protocol message type with `JsonCodec` (risk 1).

## Shared OkHttp module: card 8.1 result, 2026-12-05

`client-okhttp` now implements `Transport` on Java 17 with OkHttp 5.5.1 and passes
its own Android API 26 signature check. It supports an optional SocketFactory and DNS
function for a future Android-selected Network, blocks until WebSocket open/failure and
closes its channels, dispatcher and pool. Proxy is explicitly disabled by default.
The D8 JVM matrix passed: contract JDK 11/11, OkHttp 12/12; ChatConnection 7+7;
OkHttp server integration 65/65, TUI 11/11, GUI 10/10 and LAN simulation 14/14.
At the time of 8.1, JVM clients still used JDK by default. Independent review accepted the corrected transport; final
broad regression after the corrections is recorded separately. Android module
integration and physical acceptance are documented in the following report, separately from this JVM result.
[Card 8.1 evidence](reports/cards/CARD8_1_OKHTTP_TRANSPORT_2026-12-05.md).

## Integrated Android spike: cards 8.4–8.5, 2026-12-05

`client-android` is integrated (`f5d96bb`, `0b5a9e8`): Kotlin/Compose, Java 17, compileSdk 37,
targetSdk 36, minSdk 26; real core/texts/OkHttp modules. Manual address → register/login →
general chat/history/reconnect is implemented. Five JVM tests and two physical A50/API 30
instrumentation tests (all 24 golden samples and RU/EN UTF-8) passed.
Two-way phone↔real PC TUI messaging passed over an explicit ADB USB tunnel, with exactly one
SQLite row for each message. Rotation retains session/history; language changes live and
persists across process restart. The token stays in process memory; process death needs login.
Direct phone↔PC Wi-Fi failed with No route to host; no network rules were changed. USB is not
LAN acceptance. HTTP/WS is a marked test mode; Android TLS/pinning, saved sessions/Keystore,
other chats/groups, boards, discovery, notifications and route profiles remain unfinished.
[Full evidence and commands](reports/cards/CARD8_4_8_5_ANDROID_SPIKE_2026-12-05.md).
