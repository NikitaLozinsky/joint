# Quickstart on Linux: build, install, chat, uninstall

The installation steps were tested in a Linux sandbox (Ubuntu 24.04 container, OpenJDK 21)
with a separate test `HOME` in stage 3; the chat steps of stage 4 and the role steps of stage 5
are covered by the automated tests (`docs/testing.md`), not yet by a manual run of the
installed programs. Written for Arch Linux. Needs **JDK 21** (`sudo pacman -S jdk21-openjdk`
if it is missing; that is the only step that needs root, and you probably have it already).
Joint itself is installed for your user only: no sudo, nothing in `/usr` or `/etc`.

## 1. Build and install

```bash
cd ~/IdeaProjects/joint
./gradlew buildAndInstall
```

This compiles everything, runs all unit and integration tests (about a minute) and then installs:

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
When the new version needs a newer database layout (as stages 4 and 5 do: chats, roles), the
server converts the database at its next start and first saves a copy in
`~/.local/share/joint/server-data/backups/`. A server that is still running keeps using the
old program until you restart it (`joint-server stop`, then `joint-server start`); clients and
server must be of the same version (the client tells you if they are not).

Roles after an update: on a server that has users already, the **oldest account** becomes the
owner and everyone else a member. Log in with that account to give roles (step 5).

## 2. Start the server

In the background:

```bash
joint-server start      # waits until the server is ready (~15 s), then checks mDNS discovery
joint-server status
```

`start` prints whether a client on this computer found the server via mDNS (`mDNS check:
...`) and the addresses clients can always enter by hand, for example:

```
mDNS check: a client on this computer did NOT find the server via mDNS.
  Details per interface, with a multicast self-test: ~/.local/state/joint/discovery-check.txt
Clients can always connect with an address:
  localhost:8080   (on this computer)
  192.0.2.10:8080   (from other devices, interface wlan0)
```

If the check fails, use the address: everything else works the same. (On the developer's
machine mDNS currently fails; see `mdns-docker-check.md`, section 5.)

Alternatively run the server in a terminal window of its own (Ctrl+C stops it):
`joint-server run`, or choose **Joint Server (local)** in the application menu (closing that
window stops the server).

## 3. Open the desktop client

Choose **Joint** in the application menu (or run `joint`).

1. Type `localhost:8080` in the address field and press **Connect** (this always works on the
   server's computer). If mDNS works on your machine, the server also appears in the list; then
   you can select it instead. If nothing is found, the window shows what the search did on each
   network interface. Servers you have used are listed next time ("used before").
2. Enter a user name (e.g. `alice`) and a password (at least 8 characters), press **Register**.
   The first user who registers on a server is its **owner**; the role is shown under your
   name ("· owner").
3. You see your chat list with `#general`, the chat everyone on the server is in. Click it and
   write a message (Enter sends, Shift+Enter starts a new line).

The language follows your system (Russian or English); the button next to your name opens the
settings: language, dark theme, **Log out**. Closing the window keeps the session: the next
start opens your chats without asking for the password.

## 4. Open the terminal client as a second user

The terminal client would continue the session you have just saved (as `alice`). To be a
second user on the same computer, give it its own settings directory:

```bash
JOINT_CONFIG_DIR=$HOME/.config/joint-bob joint-tui localhost:8080
```

(On another computer, or for your own account, plain `joint-tui` is enough: it continues the
saved session, or searches the network and lets you choose a server.)

Type `r` to register a second user (e.g. `bob`), then try:

| Type | What happens |
|------|--------------|
| `Hello from the terminal` | the message appears in `#general` in the desktop client at once |
| `/dm alice` | opens the direct chat with alice; what you type now goes only to her. In the desktop client the chat appears in alice's list with an unread counter |
| `/group "Team A" alice` | creates a group with alice; `/add USER` adds someone later (owner only) |
| `/chats`, then `/open 2` | lists your chats with unread counters; switches to one of them |
| `/users` | the other users of the server, with their role if it is not "member" |
| `/whoami` | your name, your role and the server |
| `/older` | earlier messages of the open chat |
| `/lang ru` | Russian (remembered); `/lang en` switches back |
| `/help` | all commands |

In the desktop client, **New chat** and **New group** do the same; in a group you own, the
**Add member** button is next to its name.

Try a connection loss: `joint-server stop` shows "no connection" in the desktop client and
`[disconnected]` in the terminal; `joint-server start`, and both reconnect by themselves within
half a minute (**Reconnect now** / `/reconnect` do it at once). Messages are not shown twice,
and what was written meanwhile arrives.

Useful: `/quit` leaves and keeps the session, `/logout` ends it here and on the server;
`joint-tui --discover` shows what mDNS finds on each network interface.

## 5. Roles: owner, administrator, member, guest

Every user has one role on the server. The server checks it for every request; the clients
only hide what would be refused.

| Role | May |
|------|-----|
| owner (the first user, exactly one) | everything an administrator may; gives and takes the roles administrator, member, guest |
| administrator | everything a member may; makes members guests and guests members; adds people to the groups they are a member of |
| member (every new user) | reads and writes their chats, sees the users, opens direct chats, creates groups |
| guest | reads `#general` without writing; reads and writes the direct chats and groups others bring them into; sees no user list, starts no chats |

A role opens no chat: the owner cannot read a direct chat or group they are not a member of.

Try it with the two users from above (alice is the owner in the window, bob in the terminal):

1. In the desktop client, press the **People and roles** button next to your name. The list
   shows bob with a choice of roles; choose **guest**.
2. The terminal prints `[role] Your role on this server is now: guest.` at once. A line typed
   in `#general` answers `Not sent: guests can read this chat, but not write to it.`; `/users`
   and `/group` are refused; alice's messages still arrive. In a direct chat that exists
   (`/dm alice`, if you opened it in step 4) bob can still write.
3. Choose **administrator** for bob. Now `/users` in the terminal ends with a hint about
   `/role`, and bob can run `/role USER guest` and `/role USER member` for other members and
   guests, but not `/role alice member` (the owner's role is never changed) and not
   `/role USER admin` (only the owner makes administrators).

The same from a terminal client of the owner: `/role bob guest`, `/role bob admin`,
`/role bob member`.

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

| Symptom | Check |
|---------|-------|
| `joint-tui: command not found` | `~/.local/bin` is not in `PATH` (see step 1), or use `~/.local/bin/joint-tui` |
| "answered, but not as a Joint server of this version" | the server is still the program of an earlier stage (it was started before the update): `joint-server stop`, `joint-server start`, or stop the server you started by hand and start the new one |
| The client logs in as the wrong user | it continued the saved session: **Log out** (desktop) or `/logout` (terminal), or use another settings directory with `JOINT_CONFIG_DIR` |
| "I am not the owner of my own server" | the owner is the first account that was registered there (after an update: the oldest one). `/whoami` shows your role; log in with that account and give yourself `admin`. The ownership itself cannot be passed on yet |
| No **People and roles** button, no **New chat** | your role is guest: the owner or an administrator can make you a member |
| No server in the list | use the manual address. To find the cause: `joint-tui --discover` (the multicast self-test at the end says where packets are lost) and `scripts/mdns-host-check.sh` (read-only report); see `docs/mdns-docker-check.md`, section 5 |
| `Address already in use` in the discovery details | another program holds UDP 5353 without sharing it: `ss -ulpn 'sport = :5353'` |
| Server does not start | `joint-server log`; port 8080 busy? `joint-server start --server.port=9000` and connect to `localhost:9000` |
| Desktop client does not open from the menu | run `joint` in a terminal to see the error; the commands use the JDK recorded at install time (set `JOINT_JAVA_HOME` to override) |
