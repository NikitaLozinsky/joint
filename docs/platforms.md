# Linux, Windows and Android in one repository

Goal: one Git repository, one Gradle build, opened as one project in the IDE; Linux and
Windows build from the same root; the Android client is added as a module, not as a separate
repository.

## Module boundaries

```
protocol          Java 17   shared by everything: message format, JsonCodec          (Android-safe, checked)
client-core       Java 17   shared client logic: discovery, auth, chat connection,    (Android-safe, checked)
                            Transport interface (no HTTP/WebSocket implementation)
client-jvm        Java 17   Transport for desktop JVMs (java.net.http) + heartbeat    (Linux, Windows, macOS)
client-tui        Java 21   terminal client                                           (desktop)
client-desktop    Java 21   JavaFX client                                             (desktop: Linux, Windows)
server            Java 21   Spring Boot server                                        (any JVM)
packaging/linux             per-user installation (XDG)                               (Linux only)
client-android    (later)   Android app: UI + Transport implementation (e.g. OkHttp)  (Android)
packaging/windows (later)   e.g. jpackage app image / installer                       (Windows only)
```

Rules:

* Shared code (`protocol`, `client-core`) never depends on a platform: no Spring, JavaFX,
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
JavaFX jars automatically. The CI workflow builds on `windows-latest`. **Not verified yet**:
no Windows machine or CI run was available; the first CI run after a push is the check.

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
module never download it. The Android module depends on `project(":client-core")` and
implements `Transport`.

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
