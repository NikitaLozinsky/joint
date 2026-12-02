# Testing Joint

Automated tests simulate devices with separate processes and, on Linux, network namespaces.
Additional physical Arch/Windows acceptance covers direct LAN and external TLS; see below.

## Publication checks (2026-12-02)

The prepared public dev snapshot passed `build :client-desktop:guiTest`: 259 test cases,
0 failures/errors, 7 skips. The product-only master snapshot passed
`build :client-tui:installDist :client-desktop:installDist`; it contains no test sources.
These builds ran in separate checkouts without installing over the owner’s application.
Runtime source bytes match between the two publication trees. The earlier Windows
acceptance remains separate; this publication preparation was run on Arch.

Before publication, run the privacy guard from dev, including its self-test:

```bash
python scripts/check-publication.py --self-test
python scripts/check-publication.py --ref PUBLIC_DEV_REF --mode dev
python scripts/check-publication.py --ref PUBLIC_MASTER_REF --mode master
```

Private deny values may be supplied from a JSON file outside Git. Current trees and
reachable historical blobs/commit messages are checked separately: a clean HEAD cannot
remove private data from old commits. See [publication policy](publication.md) and
[dependency audit](dependencies.md). Full local logs and backups are not publication files.

## Levels and commands

| Level | Command | What it covers | Needs | Time |
|-------|---------|----------------|-------|------|
| 1. Unit | `./gradlew test` | JSON format of every message and REST body, the rules of the roles (`RolesTest`), addresses, `ChatConnection` against a fake server that misbehaves or is newer, saved settings and session (`ClientStoreTest`), English/Russian texts (`client-texts`, `MessagesTest`); terminal client: cell widths, word wrap and cleaning of hostile texts (`CellsTest`, `TerminalTest`), the input field (`LineEditorTest`), the message layout (`BubblesTest`), the key hints (`HintsTest`) | JDK 21 | ~10 s |
| 2. Static | (part of `check`) | `protocol`, `client-core` and `client-texts` use only Android API 26 (animal-sniffer); `checkSources` (root project): no invisible characters (Unicode Cf, Co) or U+FFFD in any non-binary file under `src/` of a module, no Cyrillic in string literals of `src/main/java` (texts belong in the `.properties` files; allowed files are listed in `build.gradle.kts` with the exact number of such literals and the reason); **sample JSON** of every DTO (`Name.json`, variants `Name.<variant>.json`) and of one envelope per message type, every record component with `@JsonProperty` (`GoldenFilesTest`, samples in `protocol/src/test/resources/golden/`) | - | ~2 s |
| 3. Integration | `./gradlew integrationTest` | real server (temporary DB, random port) with several clients: accounts, chats, groups, history, unread counters (`ChatApiTest`); **what the server refuses** (`ChatPermissionTest`, `RolePermissionTest`); the server setting for the role of new users (`RoleConfigurationTest`); the client state with reconnect and catching up (`MessengerIntegrationTest`); update of an old database (`MigrationTest`); the table "Method and path" of `docs/protocol.md` lists exactly the REST paths of the server (`ProtocolDocTest`); persistence, slow client, heartbeat and shutdown (`ConnectionLifecycleTest` waits for the real 10/30/60 s deadlines and checks the close frames); **multi-process**: server JAR + terminal clients in line mode as separate processes (`TuiProcessTest`); the **full-screen terminal client** on a virtual terminal against the server JAR (`ScreenClientTest`) | JDK 21 | several minutes |
| — | `./gradlew build` | 1 + 2 + 3; what CI runs on Linux and Windows | | several minutes |
| 4. Network: mDNS | `./gradlew :client-core:mdnsTest` | advertise and discover via real multicast on this machine's interfaces; on failure prints what happened per interface and a multicast self-test (where packets are lost). historical same-host failure; physical two-host mDNS now diagnosed separately with WFP traces, see `network-scenarios.md` | multicast on a real interface | ~15 s |
| 5. Network: simulated LAN | `./gradlew lanSimulation` | 3 machines (server, alice, bob) in network namespaces on a virtual switch: mDNS discovery, general and direct chat, server shutdown reported by both clients and automatic reconnect after restart, pulled cable (heartbeat) | Linux, user namespaces, `ip`, `unshare`, `nsenter`; **no root** | ~85 s |
| 6. UI | `./gradlew :client-desktop:guiTest` | real JavaFX views against the server JAR: server choice, register, general chat with a second user, direct chat with unread counter, new group, Russian and dark theme, server stop/restart, narrow window, saved session, log out; second scenario: own role, a guest's window, **People and roles**, an administrator changes a role; third scenario: the conversation opens at its end and follows new messages, reading the history is not interrupted; fourth scenario: two saved accounts, switching without the password, log out removes only one, a revoked account leads to the login with its name, the account and server screens at 420 px; screenshots in `client-desktop/build/reports/gui-screenshots/` | nothing: JavaFX runs without a display ("Monocle"). Real windows: add `-Pjoint.gui.display`. The transitions are off in the test (setting "less animation", U9); `-Pjoint.gui.motion` runs it with them | ~25 s |
| 7. Installation | `./gradlew buildAndInstall`, then the steps of `quickstart-linux.md` | installed commands and menu entries, update, uninstall | Linux | manual |
| 8. Platforms | see below | Windows build, Android emulator | VM / CI / emulator | later |

Success criterion for every command: exit code 0 (`BUILD SUCCESSFUL`, or `All 12 checks
passed.` for the LAN simulation). Test reports: `<module>/build/reports/tests/<task>/index.html`.

Levels 4-6 are not part of `build`: they need multicast or Linux namespaces, or take longer.

### Card 17.2: live discovery screens

`DesktopUiTest` and `ScreenClientTest` inject `DiscoverySearch` with the shared
`ControlledDiscovery` fixture. They publish one and several results before completing the
search, preserve selection, exercise the empty-search help after 3 s and thorough retry,
disable individual address queries, and publish a late result from the cancelled search.
Settings are reloaded from a temporary directory; the desktop is also checked at 420 px and
the TUI at 44×12. Desktop diagnostics remain reachable when results exist.
`BeaconSearchTest` separately checks that disabling the sweep still sends broadcasts and
never queries individual addresses; `ClientStoreTest` checks persistence and old settings.
`MessagesTest` checks the explanation and entry modes in both languages.

```bash
./gradlew :client-tui:integrationTest --tests '*ScreenClientTest'
./gradlew :client-desktop:guiTest
```

Inspect PNGs in `client-desktop/build/reports/gui-screenshots/17-2-*.png` and text screens in
`client-tui/build/reports/tui-screens/17-2-*.txt`. These controlled search tests verify the UI;
actual network discovery is covered separately by the beacon integration and LAN tests.

`RestErrorHandlerTest` verifies the HTTP statuses and JSON bodies for the existing service
error codes. `MessengerIntegrationTest` checks the capability list during connection and
reconnection against responses with a missing field, unfamiliar names and JSON `null`.

`ChatIntegrationTest` verifies duplicate sends on one connection and concurrently across two
connections, the refusal to reuse the id in another chat, and ids outside the supported
length. `MessengerIntegrationTest` drops a real server acknowledgement, reconnects, and
checks that retrying produces one delivered message in the client and one row in history.

## Permission checks (thesis experiment "access without permission")

`ChatPermissionTest` runs against a real server and checks, for each case, the error code and
that the refused request changed nothing in the database:

* every endpoint except server information, register and login: no token, a wrong token, a
  token sent in the wrong form: `401 unauthorized`;
* a user who is not a member of a direct chat or group: cannot read its history (in either
  direction), cannot mark it as read, cannot add anyone, cannot write over the WebSocket
  (`forbidden`), does not see it in the chat list, and receives neither its messages nor its
  changes;
* a member who is not the owner cannot add members; the general chat and direct chats cannot
  get members;
* an id that does not exist: `not_found`;
* after logout the token does not work for REST or WebSocket, and open connections are closed.

To see that these tests can fail, the membership check in `ChatService.requireMember` was
switched off once: `ChatPermissionTest` and `MessengerIntegrationTest` failed, as they must.

### Roles

`RolePermissionTest` runs against a real server as well:

* the first user who registers is the owner, the next ones are members;
* **who may give which role**: for each of the 4 × 4 × 4 combinations of the role of the user
  who asks, the present role of the other user and the new role, the request is sent to the
  server; the answer and the role stored in the database afterwards are compared with an
  explicit table of the 13 allowed changes (`RolesTest`), so a refused request is shown to
  change nothing;
* nobody changes their own role; a role that does not exist is `bad_request`; someone who may
  not change roles gets `forbidden` also for a user that does not exist;
* a guest reads the general chat (live, history, read mark), but cannot write to it, see the
  users, open a new direct chat (same answer for a name that exists and one that does not) or
  create a group; nothing is stored, and the connection stays usable;
* a guest writes in the direct chat and the group others brought them into, and opens the
  direct chat that exists, but adds nobody to a group, not even to one they created while
  they were a member;
* the owner and an administrator who are not members of a group or direct chat cannot read
  it, mark it as read, write to it or add anyone, and do not see it in their chat list; an
  administrator who is a member of a group adds users, a plain member does not;
* a role change applies on an open WebSocket connection and with the existing token at once;
  the user is told with `user.updated`, others are not.

`RoleConfigurationTest` starts server processes: with `--joint.default-role=guest` new users
are guests and the roles survive a restart; with a value other than `member` or `guest` the
server does not start. `MigrationTest` upgrades SQLite schemas 1 through 3 and verifies that
accounts, chats and messages survive. The schema 3 fixture also checks the backup and that
new messages use retry ids while older rows retain their original message ids.

**Can these tests fail?** Each role check of the server was switched off, one at a time, and
the three permission test classes were run (a script; not part of the build):

| Check switched off | Tests that failed |
|--------------------|-------------------|
| a guest may not write to the general chat | 2 in `RolePermissionTest` |
| a guest may not create a group | 1 in `RolePermissionTest` |
| a guest may not start a direct chat | 1 in `RoleConfigurationTest`, 1 in `RolePermissionTest` |
| only the group owner and the staff add members | 1 in `ChatPermissionTest`, 2 in `RolePermissionTest` |
| a guest may not see the users | 1 in `RoleConfigurationTest`, 2 in `RolePermissionTest` |
| only the owner and administrators change roles | 1 in `RolePermissionTest` |
| which role may give which (`Roles.canAssign`) | 1 in `RolePermissionTest` |

So none of the seven checks can be removed unnoticed. The separate check "nobody changes their
own role" was not switched off: `Roles.canAssign` refuses every such case as well (the role of
the owner is never changed, and an administrator never changes an administrator), so removing
it changes nothing a test could see. It stays for its clearer error text.

## The full-screen terminal client

`ScreenClientTest` runs `ScreenClient` on Lanterna's virtual terminal (110 x 32): the test presses
keys and reads the characters on the screen, with the same cell widths a real terminal uses.
The other users act through the client library against the server JAR. Three scenarios:

* English: register on the login screen; a message of another user at the left with the name
  in its frame, the user's own at the right with a check mark; a long text wrapped without
  cutting a word; **a direct message does not appear in the open chat**, only as `[+1]` in the
  chat list; Tab, arrow, Enter opens it and the counter goes away; the new group and new chat
  dialogs; 40 messages scroll with PgUp/PgDn up to "Start of the chat"; Esc keeps the session,
  the next start shows the chats without the login; Ctrl+L asks, logs out and deletes the saved
  session.
* Russian: the server choice with a server used before; a user made a guest by the owner is
  told at once, the input field becomes read-only, new chats are refused; a narrow terminal
  shows one panel, Tab switches; a too small terminal shows a note; the help.
* Saved accounts: two accounts on one server are listed at the start, the latest first; Enter
  continues one without the password, F3 lists them again and changes to the other; Ctrl+L logs
  out only that account (its token is refused by the server, the other one still works); an
  account whose session was ended elsewhere leads to the login with its name filled in and the
  cursor in the password field; `/accounts` opens the list, Del removes the last account and the
  server choice follows.

The screens are saved as text to `client-tui/build/reports/tui-screens/`.

What the virtual terminal cannot show: how a real terminal emulator draws it (fonts, colours,
emoji widths), and the terminal settings (`stty`). That was checked by hand in a real
terminal: tmux 3.x with two clients and a test server, keys sent with `tmux send-keys`,
screens read with `tmux capture-pane`: login and registration, messages of two users, emoji and
CJK in a frame, a direct chat with `[+1]`, the help, people and roles (owner makes bob a guest
and a member again), a new group, a narrow window, the server stopped and started (red line,
the text stays in the field, Ctrl+R), log out, Esc and the saved session. Not checked: other
terminal emulators than tmux, a real keyboard with the Russian layout.

## Cleanup and isolation

* Temporary servers use `@TempDir` databases and random ports; the Spring contexts are closed
  after each test class (`@DirtiesContext`), so the files can be deleted (needed on Windows).
* Processes started by tests (`ServerProcess`, `TuiProcess`) are stopped in `finally` blocks.
  They run with a small heap (`-Xmx256m` and `-Xmx96m`), so that a test with a server and
  four clients does not need gigabytes.
* Clients started by tests keep their settings and session in a temporary directory
  (`-Djoint.configDir`, in the LAN simulation `JOINT_CONFIG_DIR`): a test never reads or
  changes your real saved session in `~/.config/joint`. They are started with `--lang en`
  (or with `Locale.ENGLISH` in the UI test), so the expected texts do not depend on the
  language of the computer.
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

## Platforms (level 8)

* **Windows 11**: the GitHub Actions workflow (`.github/workflows/build.yml`) runs
  `./gradlew build` on `windows-latest` (levels 1-3, including the multi-process TUI test).
  Not run yet: it needs a push. Alternatively a Windows 11 VM with JDK 21:
  `gradlew.bat build`, then `gradlew.bat :client-desktop:guiTest`.
  Physical Windows 11 Home x64 (build 26100), JDK 21.0.4, was checked on 2026-12-01:
  both client `installDist` tasks PASS, `test` PASS (160 executed, 9 expected skips),
  `:client-desktop:guiTest` PASS (10 scenarios, screenshots inspected). Real plain TUI
  messages between Windows and Arch PASS over direct LAN HTTP/HTTPS/WSS. Visible Windows
  JavaFX auto-discovery, UTF-8 chat, automatic TLS reconnect and restart history PASS.
  Full Windows `build`/`integrationTest` is not claimed. [LAN/TLS acceptance](windows-arch-lan-tls.md).
* **Android**: there is no Android module yet (see `platforms.md`). Until then, level 2 checks
  the shared code, including the new `JointApi` and `Messenger`, against the Android API.

## What is not covered (honestly)

* Other physical networks, VPN-off and disconnected-internet scenarios. Direct LAN between
  Arch and Windows with Amnezia enabled passed, including HTTPS discovery via broadcast probe.
* Android. Windows build/unit/headless GUI checks
  have passed as described above; CI remains unverified.
* Visible desktop checks on other machines. The rebuilt Windows JavaFX client was observed
  on the real desktop; automated GUI coverage still runs without a display by default.
* The full-screen terminal client in terminal emulators other than tmux (Ghostty, Alacritty,
  kitty, GNOME Terminal, Windows Terminal with WSL), and with a real keyboard.
* The installed programs of stages 4 and 5 (`buildAndInstall`, then the quickstart by hand),
  including the update of a real server database from stage 3 or 4: the migration is covered
  by `MigrationTest` with databases made by the test, not with a user's own.
* The historical same-host `mdnsTest` failure has not been repeated across every interface.
  Physical Arch/Windows multicast loss is now localized to a Windows WFP filter and
  passes with temporary narrow exceptions; see `network-scenarios.md`.
* Application VPN/proxy profiles and full stage 11 fingerprint trust/downgrade protection.
  External-CA HTTPS/WSS passed with AmneziaVPN left enabled; that does not verify arbitrary routes.
* Load and latency measurements for the thesis (number of clients, delivery latency) are not
  automated yet.

## Discovery beacon (card 17.1)

`./gradlew build lanSimulation` includes `BeaconCodecTest` (strict UTF-8, prefix, size, nonce,
UUID, port types/ranges, names), `BeaconSearchTest` (private /16, /22, /23, /24, /30, /31,
/32 targets, merge, one UDP sweep per interface, send failures), `BeaconResponderTest`
(sliding rate windows, subnet predicate, persistent/corrupt identity) and the loopback
`BeaconIntegrationTest` with its own UDP port. Test servers disable the beacon unless they
are testing it. No test changes the owner's firewall or uses the owner's data directory.

LAN S1 checks **mDNS specifically**. S1b drops multicast on bob and requires `probe`, without
`mdns`. S1c accepts only loopback and established/related inbound traffic on bob, requires
`sweep`, without `probe` or `mdns`. These nftables rules exist only in the private namespace.
Missing `nft` or denied namespace filtering is an explicit SKIP; other scenario failures fail
the task. S2–S4 retain chat, restart and cable checks.

Diagnostics (no login required):

```bash
joint-tui --discover
joint-tui --probe 127.0.0.1
joint-tui --probe 127.0.0.1:27346
```

The optional port in `--probe` is the **UDP beacon port**, not a changed HTTP service port.
The result advertises the actual HTTP port. Full discovery takes about 6–8 s; an empty result
also runs the existing multicast self-test. A multi-address interface uses one primary private
IPv4 address for its bounded UDP sweep; mDNS checks all eligible IPv4 addresses. Point-to-point
VPN interfaces and public/CGNAT address sweeps are excluded; use a manual address there.

## External TLS regression

`ExternalTlsIntegrationTest` starts a real HTTPS/WSS server with a temporary PKCS12 generated
by JDK keytool: TLS beacon and mDNS metadata, trusted REST/WSS Cyrillic exchange, unknown
certificate rejection, and wrong SAN rejection. It restores the JVM SSLContext in finally.
`TlsAdvertisementTest` checks all three C9.1 fingerprint vectors. HTTP beacon regression is
covered by `BeaconIntegrationTest`. UI tests use isolated discovery: VirtualScreen never
selects a real LAN server. Physical two-PC results: [LAN/TLS report](windows-arch-lan-tls.md).

```bash
./gradlew :server:test --tests '*TlsAdvertisementTest' \
  :server:integrationTest --tests '*ExternalTlsIntegrationTest' --tests '*BeaconIntegrationTest'
```


## Windows process termination and SQLite test files (2026-12-02)

A full Windows build on `ab95cb6` exposed five TUI integration failures while JUnit deleted
its temporary databases. A separate five-run probe reproduced the cause: `Process.waitFor`
had returned and `isAlive` was false, but renaming `joint.db` still failed for 27–34 ms.
A second probe confirmed that opening the file with Windows exclusive sharing flags succeeds
when rename/delete becomes available. This is separate from the application network tests.

`ServerProcess.stop()` now waits for exclusive access to its own DB/WAL/SHM after a Windows
forced termination, polling the file condition for at most five seconds. It never deletes or
renames the database; persistent errors propagate. JVM test fixtures use the JDK's
`ExtendedOpenOption` only on platforms without normal process termination. The regression
`stoppedServerReleasesItsDatabaseFiles` moves and deletes its isolated DB immediately after
stop. Linux `:client-tui:integrationTest`: PASS (1m28s); Windows full build+headless GUI
on `2d036a8`: PASS (6m04, 259 cases, 0 errors/failures, 9 expected SKIP). On final
`3be1ec8`, installDist+new regression also PASS (38s), `0.17.6+120.3be1ec8`.
Production server/client code and wire contracts are unchanged.


## Card 17.6: repeatable discovery matrix and two physical hosts

See [conditions, timings, exact directions, PKI/WFP diagnoses and rollback](network-scenarios.md).
`scripts/discovery-matrix.sh ARTIFACT_DIRECTORY` runs 6 conditions × 10 searches inside
user/network/PID namespaces, never applying simulation filters to physical interfaces.
Build the server JAR and TUI installDist first. The helper records progress from actual
`ServerDiscovery`, forces sweep even when mDNS/probe already succeeded, and verifies the
expected serverId/IP. It also checks an explicit URL separately; invitations remain SKIP.
Final run: 60 JSONL records, positive/negative assertions PASS; retained first-run harness
failure is documented separately. Bash syntax and ShellCheck PASS.

The saved physical `repeat-physical.py` reuses the earlier Client helper and launches both
real TUI processes from one Arch coordinator (Windows through SSH; no application tunnels).
It verifies both isolated serverIds before registration, exchanges UTF-8 in general/direct/
group chats, reconnects and restarts both clients to check saved sessions and history.
Its executed result is PASS on both Arch27446 and Windows37347. A visible Windows JavaFX
check separately covers offline state, automatic reconnect, chats and retained history.

Iteration on `3be1ec8`: `scripts/iteration-build.sh --gui` PASS (build 2m30 + install 2s),
`Joint 0.17.6+120.3be1ec8`. Alternative XDG install roots under `~/.local/*/joint-iterations/`
keep the active primary server JAR intact; global launchers and owner DB are preserved.
