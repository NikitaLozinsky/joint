# Quickstart on Linux: build, install, chat, uninstall

Tested in a Linux sandbox (Ubuntu 24.04 container, OpenJDK 21) with a separate test `HOME`;
written for Arch Linux. Needs **JDK 21** (`sudo pacman -S jdk21-openjdk` if it is missing;
that is the only step that needs root, and you probably have it already). Joint itself is
installed for your user only: no sudo, nothing in `/usr` or `/etc`.

## 1. Build and install

```bash
cd ~/IdeaProjects/joint
./gradlew buildAndInstall
```

This compiles everything, runs all unit and integration tests (about 30 s) and then installs:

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
  192.168.0.40:8080   (from other devices, interface wlan0)
```

If the check fails, use the address: everything else works the same. (On the developer's
machine mDNS currently fails; see `mdns-docker-check.md`, section 5.)

Alternatively run the server in a terminal window of its own (Ctrl+C stops it):
`joint-server run`, or choose **Joint Server (local)** in the application menu (closing that
window stops the server).

## 3. Open the desktop client

Choose **Joint** in the application menu (or run `joint`).

1. Type `localhost:8080` in the address field and press **Connect** (this always works on the
   server's computer). If mDNS works on your machine, the server also appears in the list
   (`Joint Server (<your IP>:8080)`); then you can select it instead. If the list is empty,
   the window shows the reason per network interface.
2. Enter a username (e.g. `alice`) and a password (at least 8 characters), press **Register**.
3. You are in `#general`; the status at the top says `Connected as alice ...`.

## 4. Open the terminal client and send a message

In a terminal:

```bash
joint-tui
```

Choose `m` and enter `localhost:8080` (or `1` if the server is listed; or start it directly with
`joint-tui localhost:8080`), then `r` to register a second user
(e.g. `bob`). Type `Hello from the terminal` and press Enter: the message appears in the
desktop client at once. Type an answer in the desktop client: it appears in the terminal.

Useful in the terminal client: `/reconnect` after a lost connection, `/quit` to leave,
`joint-tui --discover` to see what mDNS finds on each network interface.

Try a connection loss: `joint-server stop` shows `Disconnected: ...` in both clients;
`joint-server start`, then **Reconnect** (desktop) or `/reconnect` (terminal). Messages are
not shown twice.

## 5. Stop and uninstall

```bash
joint-server stop
./gradlew uninstallJoint                       # or: ~/.local/share/joint/uninstall.sh
```

Uninstalling stops a running background server and removes programs, commands, menu entries
and icon. The server data (users and messages) is kept in `~/.local/share/joint/server-data`.
To remove everything including the data, run this **instead of** the normal uninstall:

```bash
~/.local/share/joint/uninstall.sh --purge
```

(After a normal uninstall the data can be removed with `rm -r ~/.local/share/joint ~/.local/state/joint`.)

## Troubleshooting

| Symptom | Check |
|---------|-------|
| `joint-tui: command not found` | `~/.local/bin` is not in `PATH` (see step 1), or use `~/.local/bin/joint-tui` |
| No server in the list | use the manual address. To find the cause: `joint-tui --discover` (the multicast self-test at the end says where packets are lost) and `scripts/mdns-host-check.sh` (read-only report); see `docs/mdns-docker-check.md`, section 5 |
| `Address already in use` in the discovery details | another program holds UDP 5353 without sharing it: `ss -ulpn 'sport = :5353'` |
| Server does not start | `joint-server log`; port 8080 busy? `joint-server start --server.port=9000` and connect to `localhost:9000` |
| Desktop client does not open from the menu | run `joint` in a terminal to see the error; the commands use the JDK recorded at install time (set `JOINT_JAVA_HOME` to override) |
