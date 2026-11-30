# Testing Joint

Joint is tested without extra physical devices and without installing Joint anywhere else.
Several "devices" are simulated by separate processes, and on Linux also by separate network
namespaces (virtual machines on one computer, sharing a virtual switch).

## Levels and commands

| Level | Command | What it covers | Needs | Time |
|-------|---------|----------------|-------|------|
| 1. Unit | `./gradlew test` | JSON format of every message and REST body, the rules of the roles (`RolesTest`), addresses, `ChatConnection` against a fake server that misbehaves or is newer, saved settings and session (`ClientStoreTest`), English/Russian texts (`client-texts`, `MessagesTest`); terminal client: cell widths, word wrap and cleaning of hostile texts (`CellsTest`, `TerminalTest`), the input field (`LineEditorTest`), the message layout (`BubblesTest`), the key hints (`HintsTest`) | JDK 21 | ~10 s |
| 2. Static | (part of `check`) | `protocol`, `client-core` and `client-texts` use only Android API 26 (animal-sniffer); `checkSources` (root project): no invisible characters (Unicode Cf, Co) or U+FFFD in any non-binary file under `src/` of a module, no Cyrillic in string literals of `src/main/java` (texts belong in the `.properties` files; allowed files are listed in `build.gradle.kts` with the exact number of such literals and the reason); **sample JSON** of every DTO (`Name.json`, variants `Name.<variant>.json`) and of one envelope per message type, every record component with `@JsonProperty` (`GoldenFilesTest`, samples in `protocol/src/test/resources/golden/`) | - | ~2 s |
| 3. Integration | `./gradlew integrationTest` | real server (temporary DB, random port) with several clients: accounts, chats, groups, history, unread counters (`ChatApiTest`); **what the server refuses** (`ChatPermissionTest`, `RolePermissionTest`); the server setting for the role of new users (`RoleConfigurationTest`); the client state with reconnect and catching up (`MessengerIntegrationTest`); update of an old database (`MigrationTest`); the table "Method and path" of `docs/protocol.md` lists exactly the REST paths of the server (`ProtocolDocTest`); persistence, slow client, heartbeat and shutdown (`ConnectionLifecycleTest` waits for the real 10/30/60 s deadlines and checks the close frames); **multi-process**: server JAR + terminal clients in line mode as separate processes (`TuiProcessTest`); the **full-screen terminal client** on a virtual terminal against the server JAR (`ScreenClientTest`) | JDK 21 | several minutes |
| — | `./gradlew build` | 1 + 2 + 3; what CI runs on Linux and Windows | | several minutes |
| 4. Network: mDNS | `./gradlew :client-core:mdnsTest` | advertise and discover via real multicast on this machine's interfaces; on failure prints what happened per interface and a multicast self-test (where packets are lost). **Currently fails on the developer's machine** (host problem under investigation, see `status.md`) | multicast on a real interface | ~15 s |
| 5. Network: simulated LAN | `./gradlew lanSimulation` | 3 machines (server, alice, bob) in network namespaces on a virtual switch: mDNS discovery, general and direct chat, server shutdown reported by both clients and automatic reconnect after restart, pulled cable (heartbeat) | Linux, user namespaces, `ip`, `unshare`, `nsenter`; **no root** | ~85 s |
| 6. UI | `./gradlew :client-desktop:guiTest` | real JavaFX views against the server JAR: server choice, register, general chat with a second user, direct chat with unread counter, new group, Russian and dark theme, server stop/restart, narrow window, saved session, log out; second scenario: own role, a guest's window, **People and roles**, an administrator changes a role; third scenario: the conversation opens at its end and follows new messages, reading the history is not interrupted; fourth scenario: two saved accounts, switching without the password, log out removes only one, a revoked account leads to the login with its name, the account and server screens at 420 px; screenshots in `client-desktop/build/reports/gui-screenshots/` | nothing: JavaFX runs without a display ("Monocle"). Real windows: add `-Pjoint.gui.display`. The transitions are off in the test (setting "less animation", U9); `-Pjoint.gui.motion` runs it with them | ~25 s |
| 7. Installation | `./gradlew buildAndInstall`, then the steps of `quickstart-linux.md` | installed commands and menu entries, update, uninstall | Linux | manual |
| 8. Platforms | see below | Windows build, Android emulator | VM / CI / emulator | later |

Success criterion for every command: exit code 0 (`BUILD SUCCESSFUL`, or `All 12 checks
passed.` for the LAN simulation). Test reports: `<module>/build/reports/tests/<task>/index.html`.

Levels 4-6 are not part of `build`: they need multicast or Linux namespaces, or take longer.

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
* **Android**: there is no Android module yet (see `platforms.md`). Until then, level 2 checks
  the shared code, including the new `JointApi` and `Messenger`, against the Android API.

## What is not covered (honestly)

* Two **physical** machines in a real Wi-Fi/Ethernet network (level 5 simulates it).
* Windows and Android: nothing has been run there yet.
* The desktop client in a real window after the stage 4 rewrite: the UI test passed without
  a display; run it with `-Pjoint.gui.display`, or simply start `joint`, to see real windows.
* The full-screen terminal client in terminal emulators other than tmux (Ghostty, Alacritty,
  kitty, GNOME Terminal, Windows Terminal with WSL), and with a real keyboard.
* The installed programs of stages 4 and 5 (`buildAndInstall`, then the quickstart by hand),
  including the update of a real server database from stage 3 or 4: the migration is covered
  by `MigrationTest` with databases made by the test, not with a user's own.
* mDNS on the developer's machine fails (`mdnsTest`, `--discover`); the cause is on that
  computer and not yet determined. The test and `scripts/mdns-host-check.sh` collect the
  evidence (multicast self-test); see `mdns-docker-check.md`, section 5.
* VPN and proxy routes, TLS: not implemented, so not tested.
* Load and latency measurements for the thesis (number of clients, delivery latency) are not
  automated yet.
