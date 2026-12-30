# Quickstart on Linux: build, install, chat, uninstall

The installation steps were tested in a Linux sandbox (Ubuntu 24.04 container, OpenJDK 21)
with a separate test `HOME` in stage 3; the chat steps of stage 4 and the role steps of stage 5
are covered by the automated tests (`docs/testing.md`), not yet by a manual run of the
installed programs. The full-screen terminal client of stage 6 was also run by hand in a real
terminal (tmux, two users, a test server), from the build directory, not installed. Written for Arch Linux. Needs **JDK 21** (`sudo pacman -S jdk21-openjdk`
if it is missing; that is the only step that needs root, and you probably have it already).
Joint itself is installed for your user only: no sudo, nothing in `/usr` or `/etc`.

## 1. Build and install

```bash
cd ~/IdeaProjects/joint
./gradlew buildAndInstall
```

This compiles everything, runs all unit and integration tests (several minutes) and then installs:

| What | Where |
|------|-------|
| desktop client, terminal client, server | `~/.local/share/joint/app/` |
| commands `joint`, `joint-tui`, `joint-server` | `~/.local/bin/` |
| menu entries **Joint** and **Joint Server (local)** | `~/.local/share/applications/` |
| icon | `~/.local/share/icons/hicolor/256x256/apps/joint.png` |
| server data (SQLite) | `~/.local/share/joint/server-data/` |
| server log (background mode) | `~/.local/state/joint/server.log` |

(`$XDG_DATA_HOME`, `$XDG_STATE_HOME` and `$XDG_BIN_HOME` are respected if you set them.)

If the output says `~/.local/bin is not in your PATH`, add it once to your shell's startup
file, for example `~/.bashrc`:

```bash
export PATH="$HOME/.local/bin:$PATH"
```

(fish: `fish_add_path ~/.local/bin`). Open a new terminal afterwards. The menu entries work
without this.

Running `./gradlew buildAndInstall` again **updates** the installation; the server data stays.
`scripts/iteration-build.sh` does the same after a full build and then prints the installed
build. **Which build runs** is shown at the bottom right of the start screens (desktop and
terminal), in the desktop settings and window title, in the chat list header of the terminal
client, and by `joint --version`, `joint-tui --version`, `joint-server version`; for example
`Joint 0.7.1+61.47357e5 (2026-11-19)`: version 0.7.1 (card 7.1 of the plan), build 61 (the
number of commits), commit 47357e5 and its date. `.dirty` (on the screens: `+` after the
commit) means the build had uncommitted changes of sources, build scripts or installed scripts.
Built without git (a source archive), only the version is shown.
When the new version needs a newer database layout (as stages 4 and 5 do: chats, roles), the
server converts the database at its next start and first saves a copy in
`~/.local/share/joint/server-data/backups/`. A server that is still running keeps using the
old program until you restart it (`joint-server stop`, then `joint-server start`); clients and
server must be of the same version (the client tells you if they are not).

Roles after an update: on a server that has users already, the **oldest account** becomes the
owner and everyone else a member. Log in with that account to give roles (step 5).

JavaFX and both terminal modes now use the same HTTP and WebSocket client as Android.
No transport option or profile migration is needed. If Wi-Fi drops silently, allow
about 15–30 seconds for the missing reply to be detected. Leave the client open
to reconnect automatically. Closing the client stops retries and discards unsent
messages held only in memory.

## 2. Start the server

The desktop **Create space** workflow is [planned](plan/local-host.md). Today use the
separate launcher below. On a new database the first registration becomes owner.
Use an isolated test network and disposable accounts for the default HTTP setup.
For a separate HTTPS test see [Server certificate](#server-certificate) and [Certificate checks](#certificate-checks-in-clients). For boards, Android and connection profiles see the [roadmap](roadmap.md).

In the background:

```bash
joint-server start      # waits until the server is ready (~15 s), then checks local discovery
joint-server status
```

`start` prints whether a client on this computer found local spaces (`Discovery check:
...`) and the addresses clients can always enter by hand, for example:

```
Discovery check: no local space found.
  Details per method and interface, with a multicast self-test: ~/.local/state/joint/discovery-check.txt
Clients can always connect with an address:
  localhost:27346   (on this computer)
  192.0.2.10:27346   (from other devices, interface wlan0)
```

If the check fails, use the address: everything else works the same. (On the developer's
machine mDNS currently fails; see `mdns-docker-check.md`, section 5.)

Alternatively run the server in a terminal window of its own (Ctrl+C stops it):
`joint-server run`, or choose **Joint Server (local)** in the application menu (closing that
window stops the server).

You can inspect the connected server's protocol version and optional capabilities from the same
machine:

```bash
curl --fail --silent --show-error http://localhost:27346/api/server
```

The current server reports `"features":[]`. The capability list is used by clients when optional
sections become available.

## 3. Open the desktop client

If login is temporarily limited, wait up to one minute before trying again.
The server allows 10 attempts per name and 60 per source address in a one-minute window.
Successful logins count too. Clients sharing an address also share its allowance.
API clients should wait for the number of seconds in `Retry-After` after HTTP 429.
For HTTP 413, reduce the JSON body to at most 65,536 UTF-8 bytes before retrying.
See [server limit checks](testing.md#server-limits-115).

Choose **Joint** in the application menu (or run `joint`).

1. Type `localhost:27346` in the address field and press **Connect** (this always works on the
   server's computer). If discovery works on your machine, the space also appears in the list; then
   you can select it instead. If nothing is found, the window shows what the search did on each
   network interface. Servers you have used are listed next time ("used before").
2. Enter a user name (e.g. `alice`) and a password (at least 8 characters), press **Register**.
   The first user who registers on a server is its **owner**; the role is shown under your
   name ("· owner").
3. You see your chat list with `#general`, the chat everyone on the server is in. Click it and
   write a message (Enter sends, Shift+Enter starts a new line).

The desktop navigation rail contains **Chats**, **People and roles**, and **Settings**.
Below 640 px it moves to the bottom. **Chats** returns to the list in a narrow window;
selecting the same chat keeps its draft. A guest has no **People and roles** button.
When the server advertises `boards`, select **Boards** to create a board for a group or
the general chat. Select a template, add a card and assign it to a chat member.

Desktop and TUI use one Russian/English dictionary. The default follows your system; the button next to your name opens the
settings: language, dark theme, **Switch account**, **Log out**. Closing the window keeps the
session: the next start opens your chats without asking for the password.

### Automatic retry after a connection loss (card 7.4b)

Keep the client running. After a successful reconnect, messages marked as failed because of
lost connectivity are sent again automatically if they are younger than ten minutes, in
creation order within each chat. Messages rejected by the server and older messages remain
failed: use **Retry** in JavaFX or **Ctrl+R** in full-screen TUI, or remove them. Closing the
client discards pending messages; this is not a persistent offline queue. Text left in the
input field without sending is still a draft and is not sent automatically.

The deterministic local test below simulates sending during an outage and a lost ack,
checks the creation order and excludes automatic retries of server refusals:

```bash
./gradlew :client-core:test --tests '*MessengerTest' :server:integrationTest --tests '*MessengerIntegrationTest'
```

### Several accounts and switching between them

Every login is saved as an account. Log in a second time (for example **Settings → Switch
account → Other account**, then register `carol`) and the next start shows both:
"Joint Server · alice" and "Joint Server · carol". Choose one and press **Log in**: no
password is asked. **Remove** forgets an account on this computer; **Other server** adds an
account on another server. **Log out** removes only the account you are in; the others stay.
In the terminal client the same list appears at the start; in the chats F3 (or `/accounts` in
the input field) opens it: ↑/↓ choose, Enter logs in, Del removes, Tab reaches **Other account**
and **Other server**. In the line mode (`joint-tui --plain`), `/accounts` prints the numbered
list and `/switch 2` changes to the second account.

## 4. Open the terminal client as a second user

To check [read marks across devices](testing.md#read-marks-across-sessions-127), sign in as
`alice` in two clients and keep the general chat open in both. Have `bob` send a direct
message. Run `/chats` in the terminal to see one unread message next to `@bob`.
Open the direct chat on the other client and run `/chats` again. The badge disappears.
Close the terminal with `/quit`, read another message on the other client, then restart
the terminal. The new list includes the latest read mark. Only Alice's sessions receive it.

The terminal client would continue the account you have just saved (as `alice`). To be a
second user at the same time on the same computer, give it its own settings directory:

```bash
JOINT_CONFIG_DIR=$HOME/.config/joint-bob joint-tui localhost:27346
```

(On another computer, or for your own account, plain `joint-tui` is enough: it continues the
saved session, or searches the network and lets you choose a server.)

The terminal client uses the whole terminal window: the chat list on the left, the open chat
on the right, the input field at the bottom, and a line with the keys at the very bottom.
(Line by line instead: `joint-tui --plain`; that is also what happens automatically in a pipe,
in a script, with `TERM=dumb` and on Windows.) A real screen, alice with the chat list in focus
(Russian interface, a terminal of 120 columns; empty rows of the history left out):

```
┌─ Joint ───────────────────────┐┌─────────────────────────────────────────────────────────────────────────────────────┐
│ ● alice                       ││ # general  2 участника                                                              │
│   владелец · в сети           │├─────────────────────────────────────────────────────────────────────────────────────┤
│   Lab 3 (localhost:18081)     ││                                                                                     │
├─ Чаты ────────────────────────┤│                                                                                     │
│▌# general                     ││                                                                                     │
│   Вы: Ссылку пришлю по… 20:50 ││                                                                                     │
│ ◆ Бэкенд                      ││                                                                                     │
│   Вы: Повестка: 1) рол… 20:50 ││                                                                                     │
│ @ bob                         ││                                                                                     │
│   bob: Скинь, пожалуйс… 20:50 ││                                                                                     │
│                               ││                                                                                     │
│                               ││                                     Начало чата                                     │
│                               ││                                    ── Сегодня ──                                    │
│                               ││                      ┌────────────────────────────────────────────────────────────┐ │
│                               ││                      │ Всем привет! Сегодня в 15:00 созвон по спринту, повестка в │ │
│                               ││                      │ группе «Бэкенд».                                           │ │
│                               ││                      └────────────────────────────────────────────────── 20:50 ✓ ─┘ │
│                               ││ ┌─ bob ───────────┐                                                                 │
│                               ││ │ Привет! Буду 👍 │                                                                 │
│                               ││ └───────── 20:50 ─┘                                                                 │
│                               ││                     ┌─────────────────────────────────────────────────────────────┐ │
│                               ││                     │ Ссылку пришлю после созвона. Длинное сообщение, чтобы       │ │
│                               ││                     │ показать перенос строк по словам внутри рамки в общем чате. │ │
│                               ││                     └─────────────────────────────────────────────────── 20:50 ✓ ─┘ │
│                               │└─────────────────────────────────────────────────────────────────────────────────────┘
│                               │┌─ Сообщение ─────────────────────────────────────────────────────────────────────────┐
│                               ││ Напишите сообщение. Enter отправляет, Shift+Enter переносит строку.                 │
└───────────────────────────────┘└─────────────────────────────────────────────────────────────────────────────────────┘
 Tab панель  ↑/↓ выбор  Enter открыть  Ctrl+N новый чат  Ctrl+L выйти из аккаунта  Ctrl+G группа  F1 справка  Esc выход
```

Register a second user: type `bob`, Tab, a password, Tab Tab (to **Register**), Enter. Then try:

| Keys | What happens |
|------|--------------|
| type `Hello from the terminal`, Enter | the message appears in `#general` in the desktop client at once; in the terminal your own messages stand at the right, the others' at the left with the sender's name |
| Ctrl+N, choose `alice`, Enter | opens the direct chat with alice. What she writes in another chat does not appear here: the list shows `[+1]` next to that chat |
| Tab, ↑/↓, Enter | Tab moves between the chat list, the history and the input field; in the list ↑/↓ choose and Enter opens a chat. Ctrl+↑/↓ (or Alt+↑/↓) switch chats from anywhere |
| PgUp / PgDn (↑/↓ in the input field, or the touchpad) | scroll the history; at its top earlier messages are loaded |
| Ctrl+G | new group: a name, Tab to the list, Space marks members, Enter creates it. Ctrl+A adds a member to the open group (its owner, or an administrator in it) |
| Ctrl+P | the people of the server and their roles; the owner and administrators change a role with Enter |
| F2 | English / Russian at once (remembered) |
| F1 | all keys and commands |
| F3 | the saved accounts: change to another one without the password |
| Ctrl+L | log out (asks first), here and on the server; only this account is removed |
| Esc | leave; the next `joint-tui` continues the session without a password |

The commands of the line mode also work in the input field: `/dm alice`,
`/group "Team A" alice`, `/add USER`, `/role USER guest`, `/whoami`, `/lang ru`, `/reconnect`.

In the desktop client, **New chat** and **New group** do the same; in a group you own, the
**Add member** button is next to its name.

### Manage a group

Open the group and use **Group settings** next to its title. You can rename it, select a
member to remove or transfer ownership to, or leave. Check the name in the confirmation
before accepting. To leave as owner, first transfer ownership to a non-guest member.

For a two-account demo on one computer, run the desktop and terminal in separate shells.
Sign in or register as `alice` in the desktop and `bob` in the terminal. The terminal uses
a separate profile so it will not automatically sign in as Alice.

```bash
joint-server start
joint
```

```bash
JOINT_CONFIG_DIR="$HOME/.config/joint-bob" joint-tui --plain localhost:27346
```

Create a group with Bob and a board in the desktop. In **Group settings**, rename it to
**Planning** and transfer it to Bob. In either terminal mode Bob can now type these commands
one at a time. Skip the first line in full-screen mode and select Planning with the keyboard.

```text
/open Planning
/rename Planning team
/remove alice
```

The group and its board disappear for Alice. Bob can invite Alice back with `/add alice`.
Use `/owner alice` to transfer ownership back and `/leave` to leave. Type `/help` for the
commands. Removing someone revokes access on the server. It cannot erase copies they
already saved or text already printed in a terminal.

Try a connection loss: `joint-server stop` shows "no connection" in the desktop client and a
red line "no connection · next attempt in N s · Ctrl+R now" in the terminal; a message typed
meanwhile stays in the input field. `joint-server start`, and both reconnect by themselves
within half a minute (**Reconnect now** / Ctrl+R do it at once). Messages are not shown twice,
and what was written meanwhile arrives. To resend a failed message, use **Retry** on its
desktop message or Ctrl+R in the open chat in the full-screen TUI. If the server already
stored it before the connection dropped, a retry keeps the original message in history.

To try an orderly shutdown separately from your running server, start a test JAR in one terminal:

```bash
java -jar server/build/libs/joint-server.jar --server.port=18082 --joint.mdns-enabled=false --joint.data-dir="$(mktemp -d)"
```

In another terminal, start the line client and register a test account:

```bash
JOINT_CONFIG_DIR="$(mktemp -d)" joint-tui --plain --lang en localhost:18082
```

Send a message to the general chat. Press Ctrl+C in the test server's terminal. The client
prints “The server is shutting down” and WebSocket status 1001. Quit the client with `/quit`.

Useful: `joint-tui --discover` shows all discovery methods and the interfaces they searched.

## 5. Roles: owner, administrator, member, guest

Every user has one role on the server. The server checks it for every request; the clients
only hide what would be refused.

| Role | May |
|------|-----|
| owner (the first user, exactly one) | everything an administrator may; gives and takes the roles administrator, member, guest |
| administrator | everything a member may; makes members guests and guests members; renames groups they belong to and manages their members |
| member (every new user) | reads and writes their chats, sees the users, opens direct chats, creates groups |
| guest | reads `#general` without writing; reads and writes the direct chats and groups others bring them into; sees no user list, starts no chats |

Even the server owner needs membership to read a direct chat or group. See the
[group permissions](protocol.md#group-management-and-chatremoved) for transfers and removal.

Try it with the two users from above (alice is the owner in the window, bob in the terminal):

1. In the desktop client, press the **People and roles** button next to your name. The list
   shows bob with a choice of roles; choose **guest**.
2. The terminal shows `Your role on this server is now: guest` at once and the role under
   bob's name changes. In `#general` the input field becomes **Read only**; Ctrl+N and Ctrl+G
   are refused with an explanation; alice's messages still arrive. In a direct chat that exists
   (the one with alice from step 4) bob can still write.
3. Choose **administrator** for bob. Now Ctrl+P in the terminal lets bob change roles too:
   members to guests and back, but not alice's role (the owner's role is never changed) and
   nobody to administrator (only the owner makes administrators).

The same from a terminal client of the owner: Ctrl+P, or the commands `/role bob guest`,
`/role bob admin`, `/role bob member`. (In the line mode, `joint-tui --plain`, `/users` lists
the roles and the role change is printed as `[role] ...`.)

To make **new users guests** until someone lets them in, start the server with
`joint-server start --joint.default-role=guest` (only `member` and `guest` are accepted; the
option applies to this start, the first user is the owner in any case).

## 6. Stop and uninstall

```bash
joint-server stop
./gradlew uninstallJoint                       # or: ~/.local/share/joint/uninstall.sh
```

Uninstalling stops a running background server and removes programs, commands, menu entries
and icon. The server data (users and messages) is kept in `~/.local/share/joint/server-data`;
the clients' settings and saved session stay in `~/.config/joint` (`rm -r ~/.config/joint`
removes them).
To remove everything including the data, run this **instead of** the normal uninstall:

```bash
~/.local/share/joint/uninstall.sh --purge
```

(After a normal uninstall the data can be removed with `rm -r ~/.local/share/joint ~/.local/state/joint`.)

## Troubleshooting

### Connected Android phone

USB debugging must be enabled and authorized on an unlocked phone. The tested Arch setup
uses `android-tools` and `scrcpy`; a separate Android MCP is unnecessary:

```bash
adb devices -l
scrcpy --no-audio
```

On 2026-12-05 these controls passed on a Samsung A50/Android 11. Joint now has an integrated
Android general-chat client (minSdk 26); the original `Hello Android` template remains
unchanged. With SDK platform 37 installed, from the project root:

```bash
ANDROID_HOME="$HOME/Android/Sdk" scripts/android-check.sh
```

The helper builds/installs Joint, starts its own isolated loopback server and prints both
phone and PC addresses. Open Joint manually on the unlocked phone, enter the printed USB
address, register a test account and open the general chat. Run the printed TUI command with
its separate profile, register another user and exchange messages. TUI `/lang ru` and
`/lang en` switch language; Android SYS/RU/EN switches live and saves the choice. Rotation
keeps the session; a killed process needs login again because tokens stay in memory.
Enter in the helper terminal cleans up only its server and newly-created USB mapping.

This USB scenario passed bidirectionally on API 30, with one SQLite row per message. Direct
Wi-Fi returned No route to host; no network rules were changed. USB is not LAN acceptance,
and HTTP/WS remains an explicitly marked unencrypted test mode. Other Android chats/groups,
boards, TLS trust, notifications and saved sessions remain future work.
[Android checks and limits](reports/cards/CARD8_4_8_5_ANDROID_SPIKE_2026-12-05.md).

### Desktop troubleshooting

| Symptom | Check |
|---------|-------|
| `joint-tui: command not found` | `~/.local/bin` is not in `PATH` (see step 1), or use `~/.local/bin/joint-tui` |
| "answered, but not as a Joint server of this version" | the server is still the program of an earlier stage (it was started before the update): `joint-server stop`, `joint-server start`, or stop the server you started by hand and start the new one |
| The client logs in as the wrong user | it continued the saved account: **Settings → Switch account** (desktop) or F3 (terminal) and choose another one, or use another settings directory with `JOINT_CONFIG_DIR` |
| The terminal client looks broken (lines out of place, boxes as other characters) | the terminal must use UTF-8 and a font with box-drawing characters; `joint-tui --plain` works everywhere. Some emoji are drawn one cell wide by some terminals and shift the rest of their line until the next redraw |
| Ctrl+N and the other Ctrl keys do nothing with the Russian layout | most terminals send the Latin key anyway; if yours does not, switch the layout or use the commands (`/dm`, `/group`, ...), F1 lists them |
| "I am not the owner of my own server" | the owner is the first account that was registered there (after an update: the oldest one). `/whoami` shows your role; log in with that account and give yourself `admin`. The ownership itself cannot be passed on yet |
| No **People and roles** button, no **New chat** | your role is guest: the owner or an administrator can make you a member |
| No server in the list | use the manual address. To find the cause: `joint-tui --discover` (the multicast self-test at the end says where packets are lost) and `scripts/mdns-host-check.sh` (read-only report); see `docs/network/mdns-docker-check.md`, section 5 |
| `Address already in use` in the discovery details | another program holds UDP 5353 without sharing it: `ss -ulpn 'sport = :5353'` |
| Server does not start | `joint-server log`; port 27346 busy? `joint-server start --server.port=9000` and connect to `localhost:9000` |
| Desktop client does not open from the menu | run `joint` in a terminal to see the error; the commands use the JDK recorded at install time (set `JOINT_JAVA_HOME` to override) |

## When a trusted server moves

Keep the desktop or TUI open. If the server restarts on another LAN address or port with
the same data directory and TLS certificate, the client retries twice, then looks for its
saved server ID. It checks the full certificate fingerprint and the ID over HTTPS before
saving the new address. The chat reconnects with the existing session. In plain TUI,
use `/whoami` to see the current address. The subnet scan preference still applies.

This requires a saved certificate pin and a previous successful connection with this build.
The first-trust dialog is pending in 11.3. For HTTP, missing pins or disabled discovery,
enter the new address manually and verify it independently. A mismatched discovery reply
is ignored. For a reproducible local demonstration see [the relocation test](testing.md#server-relocation).

## Discovery after cards 17.1–17.3

The new default is TCP **27346**, with the UDP beacon on the same number. Saved addresses with
an explicit old port remain valid; when updating an existing server, either keep its port with
`--server.port=8080` or enter its new address. If the default TCP port is busy, the server tries
the next nine; the beacon reports the actual port. A running server keeps its current build
and port until you restart it yourself.

```bash
joint-server start
joint-tui --discover
joint-tui --probe 127.0.0.1
joint-tui 127.0.0.1:27346
joint
```

The discovery result lists `mdns`, `probe` (broadcast) or `sweep` (private-subnet unicast).
The sweep can pass a client's stateful incoming filter; it cannot make a server reachable
through a firewall that rejects the server port. Manual address entry remains available.
Physical Arch/Windows with AmneziaVPN enabled passed direct LAN and broadcast discovery;
see the LAN/TLS report. Phones, other networks and application proxy profiles need separate tests.

With no saved account, both clients show **Find a space** (**Найти пространство** in Russian).
Spaces appear as replies arrive; choose a row and connect. Rows indicate encryption and entry
mode, and mark previously used addresses. After 3 s without results, use **Search more
thoroughly** or **Why is nothing found?**. The explanation includes the actual search report.
You can always enter an address manually or open diagnostics. To return to this screen from
an existing account, use **Switch account → Other server** (TUI: F3, then **Other server**).

Full-screen TUI: arrows select a space, Enter connects, Tab returns to the address field;
F5 repeats the search, F6 retries thoroughly after an empty search, F7 opens diagnostics
(arrows scroll, Esc closes), F8 toggles **Do not query individual network addresses**.
The setting is shared with JavaFX and saved across restarts. It leaves mDNS and broadcast
enabled, and disables the thorough retry until address queries are enabled again.

Board UI, invitation links and the first certificate prompt remain future cards; default HTTP/WS is
unencrypted, while an external CA enables HTTPS/WSS (see below). To demonstrate chats, connect two clients, register separate users and exchange
a general and a direct message; switch the interface language through the start screen or F2
in the TUI. A board or a VPN route cannot be demonstrated yet.

## Optional external TLS stand

For opt-in HTTPS/WSS with an administrator-provided certificate and a separate Java truststore,
see [LAN/TLS stand](network/lan-tls-stand.md). Default startup remains HTTP.

## Server certificate

For a local test with a separate data directory, run from the project root.

```bash
./gradlew :server:bootJar
java -jar server/build/libs/joint-server.jar --joint.tls.enabled=true --joint.data-dir=data/tls-demo --server.address=127.0.0.1 --server.port=27446 --joint.mdns-enabled=false --joint.beacon.enabled=false
```

In another terminal, read the stored identity without opening a port or starting SQLite.

```bash
java -jar server/build/libs/joint-server.jar --joint.data-dir=data/tls-demo --print-fingerprint
```

Compare the grouped code and the full SHA-256 with the startup log. Stop the demo with Ctrl+C.
Pass the TLS option on every server start. The display command reads an existing identity and
fails if it is missing. It never generates one. For external TLS, supply the same configuration
file to both commands. The external server.ssl settings take precedence.

Protect the whole data directory. Back up `tls/joint.p12` and `tls/joint.pass` together
while the server is stopped. On Linux use mode 0700 for the TLS directory and 0600 for both files. Anyone who can read
both can impersonate the server. Restore the original pair if either file is missing or damaged.
Deleting the entire TLS directory generates a different identity on the next TLS startup.

## Certificate checks in clients

The generated certificate is self-signed. The JavaFX and TUI screens cannot yet confirm a new
certificate. For an interactive HTTPS login use the [external TLS setup](network/lan-tls-stand.md)
with a trusted chain and a matching SAN. Keep certificate checks enabled.

With an explicitly confirmed fingerprint in ClientStore, both clients check the full SHA-256
for REST and WebSocket at the saved host and port. If the certificate changes or the server
switches to HTTP, check the server identity with the command above before reconnecting.
Discovery alone cannot change a saved address or grant trust.

A damaged server registry blocks connections even if the profile list opens empty.
Close all clients and back up the configuration directory. Restore the last known good
`servers.json` and move `servers.json.broken` to the backup. Keep the backup private.
If the directory is inaccessible, restore the owner's access and retry.

The [integration test](testing.md#client-trust-112) demonstrates first trust, a restart,
a second address and rejection of a different certificate with temporary accounts.
