# Testing Joint

Joint is tested without extra physical devices and without installing Joint anywhere else.
Several "devices" are simulated by separate processes, and on Linux also by separate network
namespaces (virtual machines on one computer, sharing a virtual switch).

## Levels and commands

| Level | Command | What it covers | Needs | Time |
|-------|---------|----------------|-------|------|
| 1. Unit | `./gradlew test` | JSON format, addresses, `ChatConnection` against a fake server that misbehaves | JDK 21 | ~10 s |
| 2. Static | (part of `check`) | `protocol` and `client-core` use only Android API 26 (animal-sniffer) | - | ~2 s |
| 3. Integration | `./gradlew integrationTest` | real server (temporary DB, random port) with several clients: auth, chat, persistence, restart, slow client, concurrent join, heartbeat; **multi-process**: server JAR + two TUI processes, server restart, `/reconnect` | JDK 21 | ~20 s |
| — | `./gradlew build` | 1 + 2 + 3; what CI runs on Linux and Windows | | ~30 s |
| 4. Network: mDNS | `./gradlew :client-core:mdnsTest` | advertise and discover via real multicast on this machine's interfaces; on failure prints what happened per interface and a multicast self-test (where packets are lost). **Currently fails on the developer's machine** (host problem under investigation, see `status.md`) | multicast on a real interface | ~15 s |
| 5. Network: simulated LAN | `./gradlew lanSimulation` | 3 machines (server, alice, bob) in network namespaces on a virtual switch: mDNS discovery, chat, server restart, pulled cable (heartbeat) | Linux, user namespaces, `ip`, `unshare`, `nsenter`; **no root** | ~70 s |
| 6. UI | `./gradlew :client-desktop:guiTest` | real JavaFX views against the server JAR: register, chat with a second client, server stop/restart, reconnect, log out; screenshots in `client-desktop/build/reports/gui-screenshots/` | a display; headless: `xvfb-run ./gradlew :client-desktop:guiTest` | ~20 s |
| 7. Installation | `./gradlew buildAndInstall`, then the steps of `quickstart-linux.md` | installed commands and menu entries, update, uninstall | Linux | manual |
| 8. Platforms | see below | Windows build, Android emulator | VM / CI / emulator | later |

Success criterion for every command: exit code 0 (`BUILD SUCCESSFUL`, or `All 10 checks
passed.` for the LAN simulation). Test reports: `<module>/build/reports/tests/<task>/index.html`.

Levels 4-6 are not part of `build`: they need multicast, Linux namespaces or a display, which
a CI runner or a Windows machine may not have.

## Cleanup

* Temporary servers use `@TempDir` databases and random ports; the Spring contexts are closed
  after each test class (`@DirtiesContext`), so the files can be deleted (needed on Windows).
* Processes started by tests (`ServerProcess`, `TuiProcess`) are stopped in `finally` blocks.
* The LAN simulation runs in its own user, network and PID namespaces. When it ends (also on
  error or Ctrl+C), the kernel ends every process inside it and the virtual network disappears.
  Nothing is changed on the real network and no system service is touched.

## The simulated LAN (level 5) in detail

`scripts/lan-sim.sh` (run by `./gradlew lanSimulation`):

```
  server 10.77.0.1        alice 10.77.0.2        bob 10.77.0.3
       \                      |                     /
        +------------------ bridge br0 ------------+
```

* `unshare --user --map-root-user --net --pid --fork`: a new user namespace in which you are
  "root" without being root on the computer; only there network interfaces can be created.
* Each machine is a network namespace kept alive by a `sleep` process; commands run in it with
  `nsenter --net`. Machines are connected with veth pairs to a bridge, so multicast (mDNS)
  works between them exactly like on a switch.
* Requirements on Arch Linux: `util-linux` and `iproute2` (both in `base`), unprivileged user
  namespaces (enabled by default in the Arch kernel; `linux-hardened` disables them).
  If `unshare` reports "Operation not permitted", user namespaces are disabled on that
  machine; the script then cannot run without root, and level 3 still covers the
  multi-process scenario without mDNS.
* Multicast limits: the simulation shows that discovery works between machines on one
  link. It cannot show the behaviour of real Wi-Fi access points (client isolation, multicast
  filtering), of firewalls on the real machines, or of Docker Desktop. Those need real devices
  (see `mdns-docker-check.md`).

Verified in the development sandbox as root and as an unprivileged user (`nobody`): all 10
checks passed, no process left behind.

## Platforms (level 8)

* **Windows 11**: the GitHub Actions workflow (`.github/workflows/build.yml`) runs
  `./gradlew build` on `windows-latest` (levels 1-3, including the multi-process TUI test).
  Not run yet: it needs a push. Alternatively a Windows 11 VM with JDK 21:
  `gradlew.bat build`. The UI test needs a desktop session: `gradlew.bat :client-desktop:guiTest`.
* **Android**: once the Android module exists, `./gradlew :client-android:connectedCheck` with an
  emulator (Android Studio's AVD or `emulator` from the SDK). Not part of the normal build.
  Until then, level 2 checks the shared code against the Android API.

## What is not covered (honestly)

* Two **physical** machines in a real Wi-Fi/Ethernet network (level 5 simulates it).
* Windows and Android: nothing has been run there yet.
* mDNS on the developer's machine fails (`mdnsTest`, `--discover`); the cause is on that
  computer and not yet determined. The test and `scripts/mdns-host-check.sh` now collect the
  evidence (multicast self-test); see `mdns-docker-check.md`, section 5.
* Load and latency measurements for the thesis (number of clients, delivery latency) are not
  automated yet.
