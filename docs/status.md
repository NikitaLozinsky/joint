# Status (December 2026, shared transport, Android preview and board synchronization)

Agent handoff, snapshot boundaries and open dependencies:
[current agent state](agent-state.md).

External TLS configuration is supported: `server.ssl.*`, HTTPS/WSS in JVM clients with a
dedicated truststore, and TLS/fingerprint discovery metadata. The server can [issue a certificate](quickstart-linux.md#server-certificate) when explicitly enabled. JVM clients [enforce saved pins](quickstart-linux.md#certificate-checks-in-clients). The first-trust prompt is pending. Physical Arch/Windows acceptance is
recorded separately in [the earlier LAN/TLS report](network/windows-arch-lan-tls.md) and
[the two-host experiment and 60-sample discovery matrix](network/network-scenarios.md).

Historical publication check on December 2: separate product-only master and full dev trees, portable README,
privacy guard, sanitized documentation/Graphify and dependency audit. On Arch, dev passed
259 cases (0 failures/errors, 7 skips), including headless JavaFX; master built the server
and both client distributions. Runtime versions remain 0.17.6; no library upgrade was needed
by the current audit. [Publication boundaries and history](publication.md),
[checks and scope](testing.md), [dependency evidence](plan/dependencies.md).

What exists, how it was verified, which defects were found and fixed, and what is technical
debt. The thesis features that do not exist yet are listed in `roadmap.md`.

## Works and is verified

| Feature | Verified by |
|---------|-------------|
| Registration, login (BCrypt, hashed session tokens) | `AuthApiTest` |
| [Login limits and JSON size](testing.md#server-limits-115) | `ServerLimitsTest`, `AuthApiTest` and [HTTP recovery after Retry-After](reports/cards/CARD11_5_HTTP_2026-12-27.md) |
| Logout: the token is revoked, its WebSocket connections are closed | `ChatPermissionTest`, `MessengerIntegrationTest`, `DesktopUiTest`, `TuiProcessTest` |
| General chat, direct chats (one per pair), [group management](protocol.md#group-management-and-chatremoved) | `ChatApiTest`, `ChatIntegrationTest`, `TuiProcessTest`, `DesktopUiTest`, LAN simulation S2 |
| Chat list ordered by activity, last message, unread counters, read marks | `ChatApiTest`, `MessengerIntegrationTest`, `DesktopUiTest` |
| [Read marks across sessions](testing.md#read-marks-across-sessions-127) | `ReadStatusTest`, `MessengerTest`, `MessengerIntegrationTest` and [three terminal clients](reports/cards/CARD12_7_SESSIONS_2026-12-27.md) |
| History in pages (older on request, catching up forward) | `ChatApiTest`, `MessengerIntegrationTest` |
| **Permissions checked on the server**: no token, not a member, not the owner: refused, and nothing is changed | `ChatPermissionTest` (also run with the check removed: it fails, as it must) |
| **Roles** owner / administrator / member / guest for every user of a server; the first user is the owner; new users are members, or guests with `joint.default-role=guest` | `RolePermissionTest`, `RoleConfigurationTest`, `MigrationTest` |
| **Who may give which role**: every combination of the role of the one who asks, the present role and the new role (64) through the API, with the stored role checked afterwards | `RolePermissionTest.whoMayGiveWhichRole`, `RolesTest` |
| **Guests** read the general chat without writing, do not see the users, start no chats, but take part in the chats others bring them into | `RolePermissionTest`, `TuiProcessTest`, `DesktopUiTest` |
| A role opens no chat: the owner and the administrators cannot read or change a chat they are not a member of | `RolePermissionTest` |
| A new role applies at once, also on open connections and for existing tokens; the user is told (`user.updated`), also after having been offline | `RolePermissionTest`, `MessengerIntegrationTest` |
| Each of the seven role checks of the server, switched off one at a time, makes at least one test fail | mutation run, see `testing.md` |
| Messages and chat changes reach members only | `ChatPermissionTest` |
| A client that connects while others write misses nothing (history + live) | `ChatIntegrationTest` |
| Messages, users and chats survive a server restart | `RestartPersistenceTest`, `TuiProcessTest`, `DesktopUiTest` |
| **Update keeps the data**: a database of an earlier version (schema 1 through 3) is migrated. The server saves a copy in `<data-dir>/backups` first. When upgrading a schema without roles, the oldest account becomes the owner | `MigrationTest` |
| A client that stops reading does not slow down the others | `SlowReceiverTest` |
| A manual retry after a lost ack returns the original message with the same id and preserves one row in the history | `ChatIntegrationTest`, `MessengerIntegrationTest`, `MigrationTest` |
| Server capabilities are advertised by `GET /api/server` and refreshed after reconnect. Older responses without the field are accepted. Service errors use a common code-to-HTTP-status mapping | `ChatApiTest`, `MessengerIntegrationTest`, `RestErrorHandlerTest` |
| WebSocket connections have a 10 s authentication deadline and a server heartbeat (30 s ping, 60 s reply deadline). On orderly server shutdown clients receive status 1001 | `ConnectionLifecycleTest`, `ClientConnectionTest`, LAN simulation S3 |
| Lost connection is noticed (also a silent one); **automatic reconnect** with catching up, nothing shown twice | `ChatConnectionTest`, `MessengerIntegrationTest`, `TuiProcessTest`, `DesktopUiTest`, LAN simulation S3/S4 |
| Delivery states: sending, delivered, not sent (with the reason, retry, delete); card 7.4b automatically retries offline failures younger than ten minutes after connecting, in creation order per chat; server refusals stay failed | `MessengerIntegrationTest`, `MessengerTest` |
| **Saved accounts** (card 7.6, D10): several accounts on one or more servers; with one the start needs no password, with several the start lists them ("server · user") to continue without the password, remove, log in with another account or choose another server; switching from the running client (desktop: Settings → Switch account; full screen: F3 or `/accounts`; line mode: `/accounts`, `/switch N`); logging out removes only that account; an expired or revoked account leads to the login with server and name filled in; the accounts file is readable by its owner only; several clients (desktop and terminal, also as separate processes) may use the same directory at once: every change is made under a lock between processes (`.lock`) and written through a temporary file of its own, nothing is lost; the files of version 1 (`settings.json` with servers, `session.json`) are taken over; profile lists tolerate damaged files, while an unreadable server registry blocks connections | `ClientStoreTest`, `DesktopUiTest`, `ScreenClientTest`, `TuiProcessTest` |
| Servers are remembered with an id, scheme (`http`/`https`), and fields for the certificate fingerprint and route (the saved pin applies to REST and WebSocket, route selection is pending); an address is checked (`GET /api/server`) before the login; an address may start with `http://` or `https://` | `ClientStoreTest`, `PinnedTlsIntegrationTest`, `ServerAddressTest`, `TuiProcessTest`, `DesktopUiTest` |
| **English and Russian** in the desktop and terminal clients: both use the UTF-8 dictionaries in `client-texts`. The user can follow the system language or save a choice. Errors use the same dictionary | `MessagesTest` (same keys and placeholders in both files), `TuiProcessTest`, `DesktopUiTest` |
| mDNS discovery between machines on one link | LAN simulation S1 and 60-sample matrix; physical Arch/Windows PASS with temporary narrow Windows WFP exceptions, baseline FAIL diagnosed (see below) |
| UDP beacon with nonce validation, persistent server UUID, broadcast and bounded private-subnet unicast sweep; merged mDNS results with method diagnostics, default port 27346 | `BeaconCodecTest`, `BeaconSearchTest`, `BeaconResponderTest`, `BeaconIntegrationTest`, LAN simulation S1b/S1c |
| Manual address when discovery fails | all integration tests, quickstart |
| Windows 11 x64: native JavaFX/TUI distributions build; earlier snapshot unit tests (160 executed, 9 expected skips) and 10 headless JavaFX scenarios passed. Direct Arch/Windows LAN HTTP and HTTPS/WSS, general/direct/group chats, UTF-8, restored history and automatic reconnect pass. Visible Windows JavaFX finds the HTTPS stand and exchanges messages | [Two-host experiment, 2026-12-02](network/network-scenarios.md); mDNS restored with narrow WFP exceptions, both probes and sweeps pass; reverse broadcast needed a separate narrow Defender permit; initial full Windows build found a test-file-release race, fixed in 2d036a8 |
| **Moving a pinned server** in JavaFX and both TUI modes. After two failed connections, discover the saved ID and verify the full certificate and HTTPS server ID before moving the profile. Requires a saved pin. | [Loopback test](testing.md#server-relocation), [17.3 report](reports/cards/CARD17_3_SERVER_MOVE_2026-12-30.md) |
| **Find a space** in JavaFX and full-screen TUI: results arrive during the search, rows show encryption/entry mode/previous use, an empty search offers help and a thorough retry after 3 s; manual entry and diagnostics remain available. Saved subnet-sweep toggle keeps mDNS and broadcast enabled; cancelled searches cannot replace the new results | `DesktopUiTest`, `ScreenClientTest`, `ClientStoreTest`, `BeaconSearchTest`, `MessagesTest`; see the card 17.2 report |
| Desktop client (JavaFX): card 9.2 navigation on the left (at the bottom below 640 px), Chats/People/Settings; boards available when advertised; separate shell/chat/people/settings packages; server choice, login, chat list, conversation, new chat / new group / add member, settings (language, dark theme, less animation), transitions and a pulsing dot while reconnecting (card 9.3), offline banner, narrow window; own role next to the name, **People and roles** (list, change a role), what a guest may not do is not offered | `DesktopUiTest` (headless JavaFX, 3 scenarios, 18 screenshots) |
| Conversation scrolls like a messenger: opens at the newest message, an own message and a message arriving while at the end scroll down, reading the history, a click on the open chat or loading earlier messages does not move the view; a message taller than the window shows its end in every frame; a history replaced after a long time offline keeps a user at the end there | `DesktopUiTest.conversationOpensAtTheEndAndFollowsNewMessages`, `EarlierMessagesTest` |
| Terminal client, **full screen**: chat list with unread counters, open chat with header, history (own messages right, others left, wrapped at spaces), input field; only the open chat is drawn; dialogs for new chat, group, member, people and roles, log out, help; start screens; Russian and English; narrow terminals | `ScreenClientTest` (2 scenarios, virtual terminal, server JAR), unit tests; by hand in tmux |
| Terminal client, **line mode** (`--plain`, pipes, Windows): commands for chats, direct chats, groups, users, history; quiet retries; `/whoami`, `/role USER ROLE`, roles in `/users`, a note when the own role changes | `TuiProcessTest` (5 scenarios, separate processes), LAN simulation |
| Texts of other users cannot control the terminal (escape sequences, bidi overrides) | `CellsTest`, `TerminalTest` |
| A client skips WebSocket messages of a type it does not know (a newer server), instead of reporting an error | `JsonCodecTest`, `ChatConnectionTest` |
| Per-user installation, update, uninstall, no files outside `$HOME` | stage 3 (sandbox run with a test `HOME`); the scripts did not change in stages 4 and 5 |
| Shared modules use only Android API 26 | animal-sniffer check in `build` |
| Every DTO and message type has a sample JSON that reads and writes back unchanged (variants such as a direct chat as extra samples); every record component has an explicit `@JsonProperty` name (decision D7), and each such name is in a sample | `GoldenFilesTest` |
| The table of REST paths in `docs/protocol.md` lists exactly the paths of the server (none missing, none left over; a handler without an HTTP method fails) | `ProtocolDocTest` |
| No invisible characters in the sources (every source set, every text file), no Cyrillic string literals outside the listed files, and there exactly the listed number | `checkSources` in `build` |
| **Which build runs** is visible: version, build number and commit on the start screens (not over the card on a small terminal), in the desktop settings and title, in the terminal chat list, by `--version`, and in `GET /api/server` (missing when built without git) | `BuildInfoTest`, `ChatApiTest`, `DesktopUiTest`, `ScreenClientTest`, `TuiProcessTest` |
| Terminal client: Shift+Enter starts a new line (kitty keyboard protocol or xterm modifyOtherKeys; Alt+Enter in other terminals), Enter sends; Ctrl, Esc and keypad keys keep working with the protocol on | `ModifiedKeysTest`, `ScreenClientTest`; tmux 3.8 with `extended-keys always`, `extended-keys-format csi-u` (manual) |

Not verified yet: Android API 26 emulator and Android TLS,
VPN-off and disconnected-internet physical scenarios. Visible Windows JavaFX and direct
Arch/Windows LAN with Amnezia enabled passed; other physical networks need their own checks.

## Does not exist yet

Client confirmation UI for certificate trust (external CA TLS is supported), assigned task summary, Git functions, the full Android client beyond the general-chat spike,
the first-run wizard and the Docker/Podman image, VPN/proxy profiles, contacts and
profiles (display name, avatar), a persistent offline queue, E2EE, CRDT. Of the permissions: closed
registration (anyone who reaches the server can register; `joint.default-role=guest` is the
only limit) and passing on the ownership of the server.
See `roadmap.md`.

## Defects found and fixed in stage 6

| Defect | Evidence before the fix | Fix |
|--------|-------------------------|-----|
| The line mode printed messages, names and titles as they came: a message could send escape sequences to the terminal (clear it, set the title) | reading `PlainClient` while writing the full-screen mode | `Terminal.safe()` for everything printed; `TerminalTest` |
| Emoji were shown as `??` in a real terminal | tmux run: `Привет, alice! ?? Как дела?` | Lanterna writes strings one `char` at a time and breaks surrogate pairs; the client's terminal writes whole strings in UTF-8 |
| The tool that wrote the source files turned some `\uXXXX` escapes into the characters themselves (an invisible U+202E in a test) | scan of the sources for invisible characters | escapes restored; the scan is part of the stage 6 checks |

## Defects found and fixed in stage 5

| Defect | Evidence before the fix | Fix |
|--------|-------------------------|-----|
| A client treated a WebSocket message of an unknown type as a broken message, although `protocol.md` promised that new message types keep the protocol version | reading `ChatConnection` while adding `user.updated`; new tests `JsonCodecTest.unknownTypeIsToldApartFromAMalformedMessage`, `ChatConnectionTest.skipsMessageTypesOfANewerServer` | `JsonCodec` reports an unknown type as `UnknownMessageTypeException`; clients skip such a message. Roles still raised the version to 3, because stage 4 clients do not skip |
| First draft of the role rules let a user who had created a group go on adding members after becoming a guest | review of `Roles.canManageGroup` before the tests were written | a guest manages no group; covered by `RolesTest` and, through the API, by the last part of `RolePermissionTest.aRoleOnTheServerOpensNoChatAndStaffManagesAGroupOnlyAsItsMember` |
| Defect of a test, not of the program: the new UI scenario failed on its first run although the window was right, because a button inside a hidden container still reports itself as visible | `DesktopUiTest`: "[nothing a guest may not do is offered] Expecting value to be false but was true" | the test checks the node and all its parents |

## Defects found and fixed in stage 4

| Defect | Evidence before the fix | Fix |
|--------|-------------------------|-----|
| Member count of the general chat was stale in connected clients after someone registered | UI test: "1 member" with two users | the server announces the general chat (`chat.updated`) after a registration |
| A style class named `sheet` put a shadow under every row of every list | screenshots of the UI test | renamed (JavaFX uses `.sheet` inside list views) |
| The logo (JPEG, white background) was a white square on the cream and dark backgrounds | screenshot | `branding/joint-logo-512.png` with a transparent background; light tile behind it in the dark theme |
| Terminal client announced a chat the user had just created as "New chat" | manual run | announced only for chats created by others |
| Test processes had no heap limit (default: a quarter of the RAM each) | one of three repeated runs failed while the machine had 65 MB free | `-Xmx96m` for test clients, `-Xmx256m` for the test server; longer wait for the reconnect |

Defects of the earlier stages are in the Git history of this file.

## Physical mDNS diagnosis (2026-12-02) and historical host self-test

The coordinated experiment identified Windows WFP filter `Block Internet` in
`Amnezia-SplitTunnel-Sublayer` dropping physical-interface multicast before Ethernet.
Four temporary app/interface/peer/group/UDP5353 permits restored real mDNS discovery in
both directions without disabling VPN or KillSwitch. Packet traces confirm Windows replies
on the physical Arch interface. [Exact evidence, scope and rollback](network/network-scenarios.md).
The old same-host multicast self-test below is a separate historical result; it was not
re-run on all interfaces and is not established as the same failure.

### Historical stages 3–5 host self-test

Unchanged from stage 3, and not examined in stage 5: `mdnsTest` and `joint-tui --discover` see
`0 seen` on `veth_host` and
`wlan0`; the multicast self-test does not receive its own packets on any interface; the LAN
simulation passes on the same machine. The cause is on that computer and is not proven
(`mdns-docker-check.md`, section 5). Manual address works, and the clients now remember it.

One new observation, not a diagnosis: the interface `veth_host` of the host report is the host
end of the network namespace in which the coding agent's commands run on that machine. The
report lists it as interface 9 with peer 2 and address 198.51.100.1/24; inside the namespace the
only interface is number 2 with peer 9 (`enp3s0@if9`), address 198.51.100.2/24, default route via
198.51.100.1. It is not part of Joint, and it says nothing about why multicast is lost there.

A second observation: `./gradlew :client-core:mdnsTest` **passes when it runs inside that
namespace** (advertise and discover on its single interface, same kernel, same JDK, same
JmDNS), while it failed in the host's own network namespace in stage 3. So the loss is specific
to the host's network namespace (its interfaces, routes or packet filter rules), not to the
kernel, Java or JmDNS in general. Which rule or route it is remains unproven; the host itself
was not examined again in stages 4 and 5.

## Technical debt

* TLS by default remains open.
* The saved session tokens are a plain file (`accounts.json`, `rw-------`, in a directory created
  `rwx------`), not in an operating system keyring.
* No presence (who is online), no typing indicator, no desktop notifications.
* Roles: the ownership of the server cannot be passed on (if the owner's account is lost, only
  editing the database helps); registration cannot be closed; a role change is written to the
  server log only, there is no journal the owner can read in a client.
* A role change is announced only to the user it concerns: an open **People and roles** list of
  someone else shows it after being opened again.
* Full-screen terminal client: no mouse (Lanterna 3.1.5 knows only the old mouse encoding,
  which breaks beyond 94 columns); the touchpad scrolls because terminals send arrow keys in
  the full screen. A pasted text is recognized by its speed (Enter in the middle of a burst of
  keys is a line break), not by bracketed paste. Emoji that a terminal draws with another width
  than Lanterna counts shift the rest of their line; `Cells.clean` fixes the common case of
  emoji in the Basic Multilingual Plane. Lanterna 3.1.5 broke emoji when writing them (one
  Java char at a time); the client writes whole strings instead. Windows: line mode only.
* The line mode prints an incoming message in the middle of the line being typed.
* "System" theme means light: JavaFX 21 cannot ask the system for its dark mode.
* mDNS: IPv4 only; virtual interfaces (Docker, Hyper-V) are advertised too.
* `LanAddresses` exists twice (server and client-core) to keep the server independent of
  client code.
* `MdnsAdvertiser` uses `javax.jmdns.impl.ServiceInfoImpl.waitForAnnounced` (public method of
  JmDNS's implementation class) to log when the announcement was sent.
* The installed commands need JDK 21 on the machine; a bundled runtime (`jlink`/`jpackage`)
  would remove that dependency.
* JavaFX runs from the class path ("Unsupported JavaFX configuration" warning in the
  terminal); harmless, would disappear with a module path launch.
* No load/latency measurements yet (needed for the thesis experiments).

## Card 8.1: shared OkHttp transport

`client-okhttp` (OkHttp 5.5.1, Java 17) passed API 26 and the D8 JVM acceptance matrix:
contract JDK 11/11 and OkHttp 12/12, ChatConnection 7+7, client-jvm 49/49; on OkHttp,
server integration 65/65 (including trusted TLS and rejected CA/SAN), TUI 11/11, GUI 10/10,
LAN simulation 14/14. JDK was the production default during card 8.1.
Default-JDK iteration build+GUI passed in 7m7s and installation in 2s, version
`Joint 0.17.6+130.bceb985 (2026-12-05)`. Independent review accepted the corrected transport; final broad regression of those
corrections is recorded separately; subsequent Android integration and acceptance are documented separately. [Evidence and limitations](reports/cards/CARD8_1_OKHTTP_TRANSPORT_2026-12-05.md).

## Card 8.2 — OkHttp on all clients

JavaFX, both TUI modes and the server integration suite now use the same transport as Android.
The clients close it on exit, including failed startup. [Acceptance report](reports/cards/CARD8_2_OKHTTP_CLIENTS_2026-12-21.md).

## Cards 8.4–8.5: physical Android general-chat spike

The integrated Kotlin/Compose client uses the shared core, texts and OkHttp modules.
Five unit tests, two physical A50/API 30 instrumentation tests (24 golden JSON samples and
RU/EN), and a clean no-SDK JVM build (6m23s) passed. Registration/login, history and two-way
Android↔real PC TUI chat passed through an explicit USB tunnel, with one SQLite row per
message. Rotation and live/saved language choice passed. Token storage is process-memory
only; HTTP/WS is a marked unencrypted test mode. Direct Wi-Fi failed with No route to host;
Android TLS, API 26 emulator, no-internet LAN, other chats and boards are not claimed.
[Android evidence and demo](reports/cards/CARD8_4_8_5_ANDROID_SPIKE_2026-12-05.md).

## Card 9.5 — isolated desktop MCP

The development build provides a local stdio driver for JavaFX Monocle with a private
loopback server, test profiles and temporary SQLite. The Linux acceptance run covered
two registrations, bidirectional chat, language change, reconnect, cancellation, EOF
and forced exit. Windows verification remains in 16.4. The desktop distribution contains
no MCP entry point. [Setup](testing.md#joint-mcp) · [Evidence](reports/cards/CARD9_5_JOINT_MCP_2026-12-26.md).

## Task boards (10.1)

The server advertises [boards](protocol.md#task-boards) for general and group chats.
V5 stores ordered columns and cards. REST and WebSocket use the same versioned patch.

## Board synchronization (10.2)

After WebSocket authentication, Messenger loads the board list and refreshes open boards
on servers advertising `boards`. BoardStore exposes immutable snapshots, asynchronous
commands and change notifications. See the [two-client check](testing.md#board-synchronization-102).
The JavaFX editor is available in 10.3.

## Group management (12.3)

[Group management](quickstart-linux.md#manage-a-group)
in JavaFX and both TUI modes supports renaming, ownership transfer, leaving and removal.
The server enforces membership for messages, boards and assigned cards.
[Tests](testing.md#group-management) cover live removal and a late board response.
