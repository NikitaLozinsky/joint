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
[dependency audit](plan/dependencies.md). Full local logs and backups are not publication files.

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

<a id="group-management"></a>
### Card 12.3 — group management and revocation

```bash
./gradlew :protocol:test :client-core:test --tests '*BoardStoreTest'
./gradlew :server:integrationTest --tests '*RolePermissionTest.groupManagement*' --tests '*MessengerIntegrationTest.removal*' --tests '*ProtocolDocTest'
./gradlew :client-tui:integrationTest :client-desktop:guiTest
```

The server test transfers ownership and removes a member with two open connections.
A rejected WebSocket send acts as a barrier after new group traffic. The removed connection
must get the rejection and no intervening chat messages, chat updates or board patches.
Check filtered and unfiltered board lists, assigned cards, reads, writes, chat history
and read marks. Rejoining restores the list without reopening the old board.
BoardStoreTest holds a GET response until the socket delivers chat.removed, then releases
the old snapshot and a later patch. Neither may repopulate the cache. See the
[permissions table](protocol.md#group-management-and-chatremoved).

<a id="server-relocation"></a>
### Card 17.3 — following a pinned server

```bash
./gradlew :server:integrationTest --tests '*ServerFollowerIntegrationTest'
```

The test starts real Joint servers with temporary data on loopback. It injects the order of
UDP probe results to avoid contacting the LAN. The client must retry twice, ignore a copied ID
and short fingerprint with a foreign certificate, ignore HTTP, then resume the same session
on a new port. The request journal records paths and the presence of an authorization header
without credentials. A control request proves that the journal works. The test also checks
the profile after reloading from disk. Broadcast, sweep settings and stale writes are covered by
`BeaconSearchTest` and `ClientStoreTest`. This does not exercise physical LAN roaming.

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
checks that automatic retrying produces one delivered message in the client and one row in history.

Card 7.4b: `MessengerIntegrationTest` also checks automatic delivery of two offline messages
in creation order after reconnect and leaves a server refusal failed even after the user's
role changes to allow sending. `MessengerTest` uses a controlled clock and an in-memory
transport (no sockets): age 599 s retries automatically; ages 600 and 601 s require manual
retry; every retry retains the original envelope id.

```bash
./gradlew :client-core:test --tests '*MessengerTest' :server:integrationTest --tests '*MessengerIntegrationTest'
```

## Historical Android preparation before integration, 2026-12-05

USB ADB authorization, API 30 identification, scrcpy mirroring, HOME input and UI hierarchy
inspection passed on a physical Samsung A50. The standalone template still has minSdk 33
and only `Hello Android`; at this preparation stage Android chat/LAN/TLS/VPN acceptance was SKIP.
The integrated-client acceptance later that day is documented separately below.
The visible desktop registered on an isolated loopback server, sent a general-chat message,
and persisted exactly one matching SQLite row. Raw device identifiers/screenshots stay outside Git.
Commands, build results and limitations: [card 8.3 report](reports/cards/CARD8_3_ANDROID_DEVICE_CHECK_2026-12-05.md).

The initial JVM build exposed a race in `ScreenClientTest`: Space could be sent before the
asynchronous group member list loaded. The test now waits for `[ ] bob` before selection;
the existing `[x] bob` and group-creation assertions remain. The targeted scenario passed.
The complete iteration then passed build + guiTest (5m17s) and installation (3s): 262 XML
cases, no failures/errors, 7 expected skips, including unchanged tasks reported UP-TO-DATE.
The untouched Android template failed `checkDebugAarMetadata` because AndroidX core 1.19.1
requires compileSdk 37 rather than 36.1. Interrupted command sessions (exit 143) are recorded
separately from completed build outcomes.

## Card 9.2: desktop navigation

```bash
./gradlew :client-desktop:test :client-desktop:guiTest :client-texts:test checkSources
```

Existing chat, roles, account and scrolling scenarios keep their expectations; type references
follow the extracted `chat.ChatView.Row`. Added navigation steps check the left rail, hidden
boards, the bottom bar below 640 px, RU/EN accessible labels and returning to the same chat
without losing its draft. Existing guest tests check that People remains unavailable.
The screenshot set includes `03-main-no-chat-selected`, `08-russian-dark`,
`10-narrow-conversation`, and `11-narrow-chat-list`. The GUI task uses Monocle and an isolated
loopback server; no visible window, physical network or emulator is needed.

## Card 9.4: screen states and saved accounts

```bash
./gradlew :client-texts:test :client-desktop:test :client-desktop:guiTest checkSources
```

`DesktopUiTest.screenStatesCoverEmptyLoadingErrorOfflineAndAccountsInBothLanguages` verifies
all four states (empty, loading, error, offline) and the updated `AccountsView` on both English
and Russian, saving `client-desktop/build/reports/gui-screenshots/9-4-{en,ru}-{loading,accounts,error,empty,offline}.png`.
It stops the real test server to verify that disconnection renders the explicit offline state
(`joint-banner-offline` and `PeopleSheet` offline retry view) rather than an empty list.
The narrow 420 px accounts scenario (`24-saved-accounts-420-ru.png`) also covers the new status pills.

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
  [Run on dev at 32b51a7](https://github.com/NikitaLozinsky/joint/actions/runs/51980823916) passed. To reproduce with JDK 21 on Windows 11:
  `gradlew.bat build`, then `gradlew.bat :client-desktop:guiTest`.
  Physical Windows 11 Home x64 (build 26100), JDK 21.0.4, was checked on 2026-12-01:
  both client `installDist` tasks PASS, `test` PASS (160 executed, 9 expected skips),
  `:client-desktop:guiTest` PASS (10 scenarios, screenshots inspected). Real plain TUI
  messages between Windows and Arch PASS over direct LAN HTTP/HTTPS/WSS. Visible Windows
  JavaFX auto-discovery, UTF-8 chat, automatic TLS reconnect and restart history PASS.
  [LAN/TLS acceptance](network/windows-arch-lan-tls.md).
* **Android**: integrated module; physical API 30 instrumentation and USB general chat passed
  as described below. Level 2 checks the shared code and client-okhttp against API 26 signatures.

## What is not covered (honestly)

* Other physical networks, VPN-off and disconnected-internet scenarios. Direct LAN between
  Arch and Windows with Amnezia enabled passed, including HTTPS discovery via broadcast probe.
* Android API 26 emulator, direct Wi-Fi, TLS and no-internet physical acceptance.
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
`FingerprintsTest` checks all three C9.1 fingerprint vectors. HTTP beacon regression is
covered by `BeaconIntegrationTest`. UI tests use isolated discovery: VirtualScreen never
selects a real LAN server. Physical two-PC results: [LAN/TLS report](network/windows-arch-lan-tls.md).

```bash
./gradlew :protocol:test --tests '*FingerprintsTest' \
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

See [conditions, timings, exact directions, PKI/WFP diagnoses and rollback](network/network-scenarios.md).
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

## Card 8.1: dual transport contract and OkHttp full-stack checks

In card 8.1, `TransportContractTest` ran against both real transports:
JDK 11/11 and OkHttp 12/12; the extra OkHttp case closes the AutoCloseable transport.
`ChatConnectionTest` ran 7 cases per transport. The initial client-jvm total was 49/49. With
`-Djoint.test.transport=okhttp`, server integration passed 65/65 including positive and
negative CA/SAN TLS, TUI integration 11/11 (TuiProcessTest 6/6), headless GUI 10/10 and
LAN simulation 14/14. The property reached TUI child JVMs and LAN client JVMs.
`TransportTestSupport` closes test-owned OkHttp transports. `:client-okhttp:check` passed
its own API 26 signature check; existing shared-module checks retain their exclusions.

The first broad OkHttp invocation passed build tasks but failed one GUI count assertion.
The test now waits for the new message to be DELIVERED with no pending row before its
unchanged history-count assertion. GUI+LAN rerun: PASS 3m58s. A separate default-JDK
iteration build+GUI passed 7m7s, installation 2s. This is JVM coverage; it does not claim
Android, Windows or physical LAN acceptance. Independent transport review accepted the
subsequent fixes for empty close status and close/start race. The final OkHttp broad run
passed in 9m17s: 296 XML cases, zero failures/errors and 7 expected skips, GUI 10/10,
LAN 14/14. The targeted client-jvm suite then had 52 passing cases, including contracts
JDK 12/12 and OkHttp 14/14. Initial results above remain historical evidence.

[Historical comparison and limits](reports/cards/CARD8_1_OKHTTP_TRANSPORT_2026-12-05.md).

## Card 8.2 — production transport

Run from a checkout without `local.properties`. The first command excludes the optional
Android module. The second includes it when the SDK is installed at the indicated path.

```bash
env -u ANDROID_HOME -u ANDROID_SDK_ROOT ./gradlew build :client-desktop:guiTest lanSimulation
ANDROID_HOME="$HOME/Android/Sdk" ./gradlew '-Dorg.gradle.jvmargs=-Xmx1536m -XX:MaxMetaspaceSize=768m' build
```

No transport flag is needed. `TransportContractTest` runs 14 OkHttp scenarios and
`ChatConnectionTest` runs seven. Only the retired JDK variants were removed.
`ScreenClientStartupTest` simulates a terminal that refuses full-screen mode and
checks both error output restoration and transport shutdown. See [results](reports/cards/CARD8_2_OKHTTP_CLIENTS_2026-12-21.md).

## Cards 8.4–8.5: integrated Android on a physical API 30 device

Main-code APK + androidTest APK + units build passed in 1m50s. Five unit cases cover
addresses/texts and stale asynchronous results/callbacks. Two instrumentation tests on the
physical A50/Android 11 verify all 24 shared golden JSON DTO contents and round-trip plus
RU/EN UTF-8. A clean copy without SDK/local.properties passed JVM build in 6m23s.

Manual checks: isolated register/login/general history and phone↔real PC TUI messages through
explicit ADB USB forwarding, one SQLite row in each direction; rotation preserves session and
messages, live language switching and persistence across restart pass. Token persistence is
not implemented: killing the process requires login. Direct Wi-Fi returned No route to host.
Windows, API 26 emulator, physical no-internet LAN and Android TLS/pinning are SKIP.
`android-check.sh` passed bash -n/ShellCheck and a real install/run/cleanup check; only its
server and newly-created USB mapping are removed, previous mappings remain intact.
[Commands, outcomes and remaining features](reports/cards/CARD8_4_8_5_ANDROID_SPIKE_2026-12-05.md).

### Android build identity and combined-build memory

APK verification found build 132 packaged while generated/protocol resources had build 136:
root `runtimeClasspath.ignore(build-info.properties)` also hid changes from AGP resource
packaging. Fix `0d78557` excludes client-android from this normalization and retains JVM
test caching. Independent read-only review accepted it. The resulting APK's embedded resource
exactly matches generation: 0.17.6+137.0d78557, modified=false. Verify APK contents as well as
the generation/JAR when checking build identity; compiling Java alone missed this regression.
The installed artifact and SHA-256 are recorded in the [Android report](reports/cards/CARD8_4_8_5_ANDROID_SPIKE_2026-12-05.md).

The first combined SDK build failed in 2m55s with Metaspace 384m exhausted during Android
release/lint and test listener work. Retry uses the agent's private Gradle home with
Xmx1536m/MaxMetaspaceSize768m. Final full SDK build+GUI passed in 9m17s and installation in
4s: all three CLIs report Joint 0.17.6+137.0d78557 (2026-12-05). The combined XML set has
301 cases, zero failures/errors, 7 expected skips, including 5 Android unit cases; some tasks
reused UP-TO-DATE results. The extra androidTest APK/unit stage passed in 3s with 66 tasks
UP-TO-DATE. Physical A50 instrumentation of build 137 executed 2 tests in 0.542s, covering
all 24 golden samples and RU/EN. Final APK login/history/send, receipt by visible JavaFX
and exactly one corresponding SQLite row also passed. That visible JavaFX receiver was
the earlier installed build 130; desktop build 137 was verified by CLI and 10 headless GUI
cases, without another visible check after restarting it. Reproduce the memory argument
as a single quoted value:

```bash
ANDROID_HOME="$HOME/Android/Sdk" ./gradlew '-Dorg.gradle.jvmargs=-Xmx1536m -XX:MaxMetaspaceSize=768m' build
```

Use E1's separate Gradle home/cache and max-workers=2 for an agent run. These limits describe
the tested build environment, not a change to the application's runtime requirements.

<a id="joint-mcp"></a>
## 9.5 · Joint MCP для Codex и Antigravity

В ветке разработки доступны **два** разделённых по контуру безопасности MCP-сервера
(протокол MCP `2025-11-25`, stdio JSON-RPC, с `annotations`, `instructions`, `resources` и `prompts`):

1. **`joint-test`** (`JointMcp`) — изолированный стенд для **разработки, UI-тестирования и отладки**:
   временный loopback-сервер (`127.0.0.1`), временная БД и профили, JavaFX Monocle без дисплея,
   пакетное выполнение (`batch`), ресайз и проверка геометрии (`resize_window`, `inspect(includeBounds=true)`),
   рендер сцены Monocle в память (`snapshot`), пауза/возобновление сервера (`stop_test_server`, `start_test_server`),
   инспекция `Messenger`/`BoardStore` (`client_state`), очищенные логи сервера (`diagnostics(includeLogs=true)`),
   и быстрые headless-действия REST/WS/Kanban (`server_action`).
2. **`joint-client`** (`JointClientMcp`) — лёгкий MCP-сервер (без JavaFX, `-Xmx128m`) для
   **непосредственного использования** приложения Joint ИИ-агентом с любым сервером через
   `ClientStore`, проверку отпечатков TLS (`probe_server`, `trust_server`), живой `Messenger`
   (`list_chats`, `get_messages`, `send_message`, `mark_read`, `wait_events`, группы и личные чаты),
   роли (`list_users`, `set_user_role`) и полный цикл канбан-досок (`list_boards`, `get_board`,
   `my_cards`, `manage_board`, `manage_column`, `manage_card`).

JDK 21, ветка разработки, корень репозитория. Подготовьте оба файла аргументов Java
(повторите после `clean`, переноса проекта и изменений кода или зависимостей):

```bash
./gradlew :client-desktop:prepareAllMcp
# или отдельно: :client-desktop:prepareMcp и :client-desktop:prepareClientMcp
```

Файлы `client-desktop/build/joint-mcp.args` и `client-desktop/build/joint-client-mcp.args`
содержат локальные пути к кешу Gradle и в Git не добавляются. Gradle в протокольный поток не входит.
На Linux можно запускать через обёртки `scripts/joint-test-mcp.sh` и `scripts/joint-client-mcp.sh`
либо напрямую через `java @<путь>`.

Следующие команды меняют настройки соответствующего агента (выполните нужные и перезапустите сессию):

```bash
# 1. Стенд разработки и тестирования (изолированный loopback + JavaFX Monocle)
codex mcp add joint-test -- "$PWD/scripts/joint-test-mcp.sh"
agy mcp add --type stdio joint-test "$PWD/scripts/joint-test-mcp.sh"

# 2. Непосредственное использование Joint (чаты, роли, доски, сохранённые профили + TLS pinning)
codex mcp add joint-client -- "$PWD/scripts/joint-client-mcp.sh"
agy mcp add --type stdio joint-client "$PWD/scripts/joint-client-mcp.sh"
```

Для Windows в PowerShell из корня проекта (повтор приёмки на Windows в 16.4):

```powershell
.\gradlew.bat :client-desktop:prepareAllMcp
$testArgs = "@" + (Resolve-Path .\client-desktop\build\joint-mcp.args).Path
$clientArgs = "@" + (Resolve-Path .\client-desktop\build\joint-client-mcp.args).Path
codex mcp add joint-test -- java $testArgs
codex mcp add joint-client -- java $clientArgs
agy mcp add --type stdio joint-test java $testArgs
agy mcp add --type stdio joint-client java $clientArgs
```

Для проверки без настройки агентов запустите автотесты ([joint-test](../scripts/test-joint-mcp.py)
и [joint-client](../scripts/test-joint-client-mcp.py)). Python 3.11+ и SDK требуются только им:

```bash
./gradlew :client-desktop:test :client-desktop:prepareAllMcp
uv run --no-project --with mcp==1.30.0 python scripts/test-joint-mcp.py
uv run --no-project --with mcp==1.30.0 python scripts/test-joint-client-mcp.py
./gradlew :client-desktop:guiTest
```

### Быстрый сценарий для агента (`joint-test`)

1. Вызови `start` (опционально `defaultRole`, `tls`, `serverName`). Передавай возвращённый `session`
   во все остальные инструменты.
2. Для ускорения используй `batch` с `"client": "$client"` — открытие клиента с именованным `profile`,
   подключение, регистрация и выбор `select(id="chatList", value="#general")` выполняются за 1 вызов.
3. Проверь переписку, роли в `peopleSheet` (`roleOf-<username>` доступен прямо в дереве ячеек),
   переключение языка (`select(id="language", value="ru")`), адаптивную вёрстку (`resize_window(420, 520)`,
   `inspect(includeBounds=true, includeItemDetails=true)`, `snapshot`), офлайн (`stop_test_server` /
   `start_test_server`), переоткрытие профиля (`close_client` + `open_client(profile=...)`) и доски
   через `server_action` + `client_state`.
4. При отладке запроси `diagnostics(includeLogs=true)` и ресурс `joint-test://ui-ids`.
   В конце всегда вызывай `stop` (повторный `stop` безопасен).

### Границы управления и безопасности

- **`joint-test`**: один процесс обслуживает один стенд (до 8 JavaFX-клиентов + headless-акторы).
  Сервер слушает только `127.0.0.1`, поиск подменён пустой выдачей, поле `#address` заблокировано.
  Monocle обязателен; `snapshot` рендерит только собственную сцену JavaFX в память (без захвата экрана ОС).
  В дереве и `client_state` пароли и токены скрыты; `serverLogs` очищаются от путей и секретов.
  В `tools/list` опубликованы `inputSchema`, `outputSchema` и `annotations`.
  `select` принимает `index` или `value` (и `activate=true`); `press_key` поддерживает `Enter`,
  `Shift+Enter`, `Tab`, `Shift+Tab`, `Escape`, `Ctrl+A`, `Space`, стрелки, `Home`/`End`,
  `PageUp`/`PageDown`, `BackSpace`, `Delete`. `wait_for` и `assert_state` поддерживают
  `present`, `absent`, `visible`, `hidden`, `enabled`, `disabled`, `focused`, `text`, `contains`,
  `selected`, `item`, `item_contains`, `count`, `window`, `dialog`.
  При ошибке возвращаются `error` и подсказка `hint` (для `mismatch`/`timeout` также `expected`/`actual`).
  Отмена активного запроса через `notifications/cancelled` или потеря `stdin` завершает и очищает стенд.
- **`joint-client`**: использует `ClientStore` (`JOINT_CONFIG_DIR` или каталог конфигурации пользователя)
  и `ClientTransports.create(store)` с сохранением проверки TLS-отпечатков (I8, C6). Никогда не
  возвращает токены и пароли. При `connect` с паролем `remember=false` по умолчанию. Отмена
  `notifications/cancelled` прерывает текущее ожидание (`wait_events`) без закрытия сессии.
- Оба MCP-сервера живут в `client-desktop/src/test` и не попадают в поставляемые клиентские JAR и ветку `master`.

[Результаты приёмки 9.5](reports/cards/CARD9_5_JOINT_MCP_2026-12-26.md).

## Board API (10.1)

Run against disposable databases and loopback servers. No account or running server is needed.

```bash
./gradlew :server:integrationTest --tests '*Board*' --tests '*MigrationTest' --tests '*RestartPersistenceTest'
```

BoardApiTest compares the REST patch with both WebSocket sessions, moves eight cards
concurrently, forces renumbering and reloads the result. BoardPermissionTest checks
membership before role. MigrationTest upgrades V4 and RestartPersistenceTest checks order.

## Board synchronization (10.2)

For a two-client demonstration on one machine, run from the dev checkout with JDK 21.

```bash
./gradlew :server:integrationTest --tests '*MessengerIntegrationTest.boardsCatchUpAfterNetworkLoss'
./gradlew :client-core:test --tests '*BoardStoreTest'
```

The first test starts a disposable server, creates a group and a board, adds a second user
and opens the board in both sessions. It cuts only the second client's transport. While
that client is offline, the first renames the board, edits the description and moves the
card to the done column. The test restores the link, compares both snapshots to GET and
checks that deletion closes the board. The second command covers duplicate and missing
versions, explicit resync, immutable snapshots, access loss and a late response during close.
No changes to system network rules or a running server are needed.

## Board desktop UI (10.3)

```bash
./gradlew :client-texts:test :client-desktop:test :client-desktop:guiTest checkSources
```

`DesktopUiTest.boardsCreateCardsMoveViaMenuReceiveRemoteEditsRespectGuestAndSurviveRestart`
exercises two users (Alice in JavaFX, Bob via `JointApi`): creating a Kanban board with
localized template columns, creating and assigning cards, reordering and moving cards via the
card menu (U6), receiving live remote edits/moves without stale card positions, switching to
dark theme + Russian, responsive 420 px layout, client restart persistence, and guest read-only
restrictions. Screenshots: `10-3-board-light.png`, `10-3-board-dark-ru.png`,
`10-3-board-narrow-ru.png`, and `10-3-board-guest-readonly.png`.

## Server identity (11.1)

```bash
./gradlew :protocol:test --tests '*FingerprintsTest' :protocol:animalsnifferMain
./gradlew :server:test --tests '*ServerTlsTest' :server:integrationTest --tests '*TlsIntegrationTest'
```

The unit tests cover the C9.1 examples, ambiguous input, key properties, missing files and POSIX modes.
The integration tests compare the leaf certificate on two real handshakes with the discovery record,
reject a damaged store and exercise external PKCS12 with CA/SAN checks, HTTPS and WSS.
For the standalone JAR, compare the console output at startup and after a restart with
[the offline command](quickstart-linux.md#server-certificate). Use a temporary directory.

## Client trust (11.2)

```bash
./gradlew :client-jvm:test --tests '*ClientStoreTest' :server:integrationTest --tests '*PinnedTlsIntegrationTest' :client-core:animalsnifferMain :client-okhttp:animalsnifferMain
```

PinnedTlsIntegrationTest uses a temporary server on loopback. It probes without credentials,
confirms the certificate through the store API, registers, exchanges chat messages over WSS,
then repeats the exchange after a restart and under a second host name. A recording HTTPS
endpoint must see zero requests with the wrong pin, including retries. The anonymous probe
must send no Authorization header and must stop on a redirect. Explicit HTTPS never falls
back to HTTP. A separate case covers refused connections.

ClientStoreTest checks implicit ports, stale confirmations, concurrent writers, retention
of pins and unreadable registries. The signature checks cover API 26 compatibility only.
Android runtime and first-use UI tests belong to separate cards.

## Server limits (11.5)

```bash
./gradlew :server:test --tests '*ServerLimitsTest' --tests '*RestErrorHandlerTest' \
  :server:integrationTest --tests '*AuthApiTest'
```

`ServerLimitsTest` advances a test clock to check recovery for both counters at 60 seconds.
It also checks HTTP 429, `rate_limited` and `Retry-After`. `AuthApiTest` uses a temporary
database and a random port. Ten successful logins exhaust one name's allowance. Changing
case must still fail and leave the session count unchanged. A chunked registration with
65,537 bytes must return 413 `too_large`. Retrying the same name with 65,536 bytes must
succeed. Both bodies contain valid JSON followed by spaces.

The [separate JAR run](reports/cards/CARD11_5_HTTP_2026-12-27.md) also checks a real retry after the advertised delay.

## Read marks across sessions (12.7)

```bash
./gradlew :client-core:test --tests '*MessengerTest.anotherSessionAdvancesReadMarkAndReconnectCatchesUp' \
  :server:test --tests '*ReadStatusTest' \
  :server:integrationTest --tests '*MessengerIntegrationTest.twoUsersTalkInADirectChat'
```

Two independent logins for Bob use the same temporary server. Opening Alice's message
in one session clears the unread count in the other over WebSocket. The second socket
then disconnects while Bob reads the next message. Reconnecting must restore the
latest mark through REST. Posting the earlier mark must leave the stored counter at
zero. The next message counts once after Bob leaves the chat.

`MessengerTest` injects an older `chat.updated` into the new connection after the
REST snapshot. `ReadStatusTest` checks that advancing marks reach the reader's
sessions only, with no events for duplicate or older marks. See the
[terminal walkthrough](quickstart-linux.md#4-open-the-terminal-client-as-a-second-user)
and [acceptance report](reports/cards/CARD12_7_SESSIONS_2026-12-27.md).
