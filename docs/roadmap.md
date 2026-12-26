# Roadmap: next stages towards the thesis

For the verified snapshot and unfinished card dependencies (8.2 / stage 11 → 17.3; D8 passed in 8.1),
see [the agent handoff](agent-state.md). The physical LAN/TLS stand does not close them.

External CA/keystore configuration now supports opt-in HTTPS/WSS and discovery metadata;
[physical acceptance](windows-arch-lan-tls.md). Stage 11 still includes automatic certificate
generation, fingerprint policies, downgrade protection and trust UI; it is not closed by this stand.

The thesis plan (`План_ВКР_v2_...md`) lists the mandatory part (P0). This file says what of it
exists, and orders the rest. Each stage ends with a **verifiable result**: an automated test
or a measurement, not a description.

## Where P0 stands (foundation and discovery)

| P0 item of the plan | State |
|---------------------|-------|
| Server on Spring Boot, SQLite | done |
| Users, login, safe password storage | done |
| Finding the server (mDNS + UDP beacon + private-subnet sweep) with manual address as fallback | cards 17.1–17.2: default port 27346, streaming search screens in JavaFX/TUI, help and saved sweep toggle; packet-filter checks in isolated LAN; real networks remain subject to firewall/client isolation |
| Direct chats, group chats, history | **done in stage 4** (general chat, direct chats, groups; unread counters; history in pages) |
| Desktop client on JavaFX (Linux and Windows) | done for chats; visible Windows LAN/TLS checks passed; board editor and Git missing |
| Shared client library `client-core` | done (`Messenger`, `JointApi`); ready for Android |
| TUI, minimal | **done in stage 6 as a full-screen client** (chat list, chat, input field, dialogs, key hints); line mode kept for scripts and Windows |
| Roles and permissions: owner, administrator, member, guest | **done in stage 5** for chats and groups: roles of the server, checked on the server with negative tests, shown and changed in both clients. Boards use the same roles. Not done: closed registration, passing on ownership, leaving a group and removing members |
| Executable JAR and first-run wizard; Docker image | JAR: done. Wizard and image: missing |
| TLS | external CA/keystore HTTPS/WSS supported; automatic setup, fingerprint trust and downgrade protection missing |
| Task board: columns, cards, moving, scrum and waterfall templates | API and shared client implemented, editor pending |
| Android client: chat, groups, board, notifications | General-chat spike integrated and physical API 30 USB-tested (8.4–8.5); other chats/groups, boards, notifications and saved sessions remain |
| Git on the desktop: send a branch to a chat, fetch it into a folder | missing |

## Next stages, in order

The detailed plan is `docs/plan/` (stages 7-17). Done from it: card 7.1, automatic checks (sample JSON of the protocol, `checkSources`, `ProtocolDocTest`); card 7.2, the shared connection registry, authentication deadline, server heartbeat and orderly WebSocket shutdown; card 7.3, the advertised server capability list and common service error mapping; card 7.4, retrying a message without duplicates; card 7.5, shared English/Russian texts in `client-texts`; card 7.6, saved servers and accounts with switching without the password (done before 7.2-7.5 at the owner's request). Card 9.1, the desktop look of the owner's jrnl web app: Obsidian Lavender / Alabaster Violet colours, JetBrains Mono, lavender-pink gradient buttons (`docs/design.md`). Card 9.3, transitions of screens, sheets and toasts, a pulsing dot while reconnecting, the drifting "aurora" of jrnl, and the setting "less animation".

The discovery implementation (17.1) and live search screens (17.2) are complete. Card 17.6
now has 60 namespace measurements for the available discovery methods and physical two-host
WFP/CRL evidence ([report](network-scenarios.md)); invitations remain SKIP until 17.4. The board route needs
screen states (9.4) before 10.3; navigation 9.2 is implemented. Address following (17.3) waits for TLS (11.2).

Card 9.2 splits the desktop into `shell`, `chat`, `people` and `settings`; navigation stays
on the left in a wide window and moves below the content in a narrow one. See the
[card register](card-status.md) and [9.2 report](../CARD9_2_DESKTOP_NAVIGATION_2026-12-03.md).

### 1. Task boards (server, desktop, terminal)

* **Model:** board → columns → cards (title, description, assignee, position); a board belongs
  to a group or to the general chat, and its members are the chat's members, so the membership
  check exists already. Scrum and waterfall templates create the columns.
* **Permissions**, with the roles of stage 5 and the same rule that a role opens nothing:
  only members of the chat see its board; a guest reads it; a member creates, edits and moves
  cards; whoever may manage the group (`Roles.canManageGroup`: its owner, or a member of it who
  is owner or administrator of the server) creates and deletes boards and columns.
* **Protocol:** REST for reading and changing a board; `board.changed` over the WebSocket, the
  same versioned patch as the REST response. See [the protocol](protocol.md#task-boards).
* **Storage:** migration with `boards`, `board_columns`, `cards`; card order as a gap-based
  position, so that a move updates one row.
* **Verifiable result:** two clients (multi-process test) open the same board; a card moved by
  one appears at the same place for the other; the order survives a restart; a non-member is
  refused, a guest cannot change anything, and a refused request changes nothing (a table of
  request × role like `RolePermissionTest`).

### 2. Android client in this repository

Cards 8.4–8.5 now provide `client-android` in the root build when an SDK exists:
Kotlin/Compose, shared Messenger/AuthClient/JointApi, OkHttp and UTF-8 client-texts; minSdk 26.
The unchanged original template remains separate. Physical A50/API 30 passed two
instrumentation tests covering all 24 golden JSON samples and RU/EN, and two-way general chat
with a real PC TUI over explicit USB forwarding. Five unit tests and a clean no-SDK JVM build
passed. Rotation retains the session; language changes live and persists.

Next Android work: encrypted saved token (current token is memory-only), other chats/groups,
boards, discovery, notifications, TLS and explicit network selection. Direct Wi-Fi returned
No route to host; USB does not demonstrate LAN or operation without internet. API 26 emulator
and Android TLS remain untested. [8.4–8.5 evidence](../CARD8_4_8_5_ANDROID_SPIKE_2026-12-05.md),
[platform limits](platforms.md). Stage 8 still requires JVM transition 8.2.

### 3. TLS (transport encryption)

Protects passwords, tokens and messages between client and server. It is **not** end-to-end
encryption: the server still reads everything.

* Self-signed certificate generated by the server on first start (PKCS12 in the data
  directory) with **trust on first use**: the client shows the fingerprint (SHA-256) on the
  first connection, stores it with the saved server, and refuses another certificate later,
  like SSH; the fingerprint is also printed on the server console.
* Spring Boot already serves HTTPS/WSS with `server.ssl.*` and `ServerAddress` stores the
  scheme. Next, `JdkTransport` (and the Android transport) get an `X509TrustManager` that
  checks the pinned fingerprint; plain HTTP remains a clearly marked test mode.
* **Verifiable result:** integration test: client connects over `wss://`, pins the
  fingerprint; a second server with another certificate on the same address is rejected
  (the thesis experiment "certificate substitution").

### 4. Running your own server: wizard, Docker/Podman, VPN and proxy

* **First-run wizard** in the server JAR (terminal, English and Russian): server name, port,
  data directory, who may register, limits; prints the LAN addresses and checks that the port
  can be reached; writes a configuration file next to the data.
* **Who may register:** today everyone who reaches the server, as a member or (with
  `joint.default-role=guest`) as a guest. To add: registration closed or by invitation,
  switched by the owner; the account of the owner created by the wizard instead of "whoever
  registers first".
* **Docker/Podman:** an image and a compose file with a named volume for the data and a health
  check (`GET /api/server` exists for that). Multicast does not leave a bridge network, and
  Docker Desktop on Windows has no host network: discovery works only with `--network host`
  on Linux, otherwise clients use the address (see `mdns-docker-check.md`).
* **Connection profiles:** a saved server gets a route: direct, or through an HTTP or SOCKS
  proxy, chosen by the user and shown in the client, never switched silently and never taken
  from global Java proxy properties by accident. The JDK HTTP client accepts a proxy through a
  `ProxySelector`; whether REST *and* WebSocket work through an HTTP proxy, and whether SOCKS
  works at all, has not been tried yet and must be shown by a test before it is offered (if a
  mode does not work, the client says so instead of pretending). A VPN needs nothing but the
  server's address inside the VPN; mDNS does not cross it. Diagnostics: which route, which
  address, why it failed.
* **Verifiable result:** image builds and serves the API with data in a volume across an
  update; proxy test with a local HTTP proxy (REST and WebSocket), reconnect after the proxy
  restarts; the documented manual scenarios for VPN and for a LAN without internet.

### 5. Git integration (desktop only)

* JGit creates a bundle of a branch, the client uploads it (REST, size limit, members of the
  chat only), a chat message links it; another desktop client downloads it and fetches the
  branch into a chosen local repository.
* **Verifiable result:** test with two temporary Git repositories: a branch sent from one
  arrives with the same commits (same SHA-1) in the other; a bundle that is too large or
  damaged is refused with a clear message.

### 6. Thesis measurements

Automate the experiments from the plan: deployment time from scratch, clients per server
(the multi-process test harness can start N clients), delivery latency (time from `send` to
`ack`), memory (reference only), permission checks, certificate substitution.

### Small items left over from the roles (any stage)

* Groups: leave, remove a member, rename, pass on the ownership of a group.
* Server: pass on the ownership to another user (today the owner is fixed; a lost owner
  account needs a manual change in the database); a list of role changes the owner can read.
* Tell the open clients of the staff when someone else's role changes (today only the user
  concerned is told).

## After P0 (P1 and P2 of the plan)

* Contacts and profiles: display name and avatar, a contact list per user (all users of a
  server can be found already; identities stay per server).
* Presence, typing indicator, desktop notifications; read marks pushed to other devices.
* Terminal client: task boards (with the boards of stage 1 above), mouse support, profiles of
  several accounts to choose from on the login screen.
* Files in chats; search in the history; comments on cards.
* Card 7.4b is implemented: after connecting, offline failures younger than ten minutes are retried in creation order per chat with the original ids. Pending messages are kept in memory for the current session; a persistent offline queue is still future work.
* End-to-end encryption of direct chats (X25519 + AES-GCM, fingerprints shown to the users);
  threat model first. Not to be confused with TLS.
* CRDT for the task board when clients may edit without the server (card order and fields).
* Installers with a bundled runtime (`jpackage`) for Linux and Windows; PostgreSQL only if a
  measured need appears.

## Card 8.1 transport prerequisite: D8 PASS

The shared client-okhttp module and dual transport contract are implemented. D8 JVM
acceptance passed; independent review accepted the fixes for empty close and close/start race.
The final broad regression after those fixes is recorded separately. Production
desktop/TUI still use JDK by default; card 8.2 is the next transport change. Android 8.4/8.5
was integrated after this JVM result; its acceptance is documented separately. Stage 11 remains open.
[8.1 matrix and boundaries](../CARD8_1_OKHTTP_TRANSPORT_2026-12-05.md).
