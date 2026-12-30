# Joint protocol (version 3)

This document describes how clients talk to a Joint server. The Java implementation is in the
`protocol` module (`org.milk13.joint.protocol`); the server and all clients use the same classes
and the same `JsonCodec`, so they always agree on the format.

Version 2 added chats (the general chat, direct chats, groups) and the REST API that needs a
session token. Version 1 had a single room and sent its history over the WebSocket; a version 1
client cannot talk to a version 2 server (and the other way round), which is why the number
changed. Version 3 added the roles of the users (owner, administrator, member, guest; see 2.4)
and the `user.updated` message. Clients check the version before logging in (`GET /api/server`).

A client uses two channels:

| Channel   | Used for                                                        | Address                        |
|-----------|-----------------------------------------------------------------|--------------------------------|
| REST/HTTP | accounts and sessions, chat list, message history, users, roles | `http://<host>:<port>/api/...` |
| WebSocket | new messages, chat and role changes as they happen; sending messages | `ws://<host>:<port>/ws`   |

HTTP/WS is the default unencrypted test mode. External `server.ssl.*` configuration enables
HTTPS/WSS with JVM CA and SAN verification; see the external TLS section below. With `joint.tls.enabled=true` the server can [issue its own certificate](quickstart-linux.md#server-certificate). The discovery value is a hint. Only the full SHA-256 digest of the DER leaf certificate identifies a pinned server.

**Identity.** Users, their names and their tokens belong to one server. The same name on another
Joint server is a different account; there are no contacts across servers.

## 1. Finding the server (mDNS and UDP beacon)

The server advertises itself in the local network with multicast DNS:

| Field        | Value                                             |
|--------------|---------------------------------------------------|
| Service type | `_joint._tcp.local.`                              |
| Instance     | the server name (`joint.server-name`, default `Joint Server`) |
| Port         | the HTTP/WebSocket port (`server.port`, default `27346`)       |
| TXT `version`| protocol version, currently `3`                   |
| TXT `ws`     | WebSocket path, currently `/ws`                   |

TXT also carries `id` (persistent UUID), `tls` (`1` for TLS, `0` for HTTP; legacy `true` is
also accepted), `fp` (20-character C9.1 fingerprint for TLS), and `reg` (`open`).
The same UUID is stored in `<joint.data-dir>/server-id` and returned by
`GET /api/server` as optional `serverId`; older responses without it remain valid.

The UDP beacon listens on `ProtocolConstants.BEACON_PORT` (27346), independently of the actual
HTTP port. `joint.beacon.enabled=false` disables it; `joint.beacon.port` overrides it for tests.
It only replies, on its own worker, to senders in interface subnets or loopback. A bind failure
logs a warning and leaves HTTP running. Limits: five replies per source IP per sliding second,
100 replies per sliding second overall, bounded source tracking. Malformed packets are silent.

Datagrams are ASCII `JOINT1 ` followed by UTF-8 JSON, at most 512 bytes for requests and 1024
for replies. Example (each request gets a random 16-hex-digit nonce):

```text
JOINT1 {"t":"probe","n":"0123456789abcdef"}
JOINT1 {"t":"here","n":"0123456789abcdef","id":"05b1bfb8-1e99-43ba-84d3-38222b5e0ca1","name":"Lab","port":27346,"tls":false,"proto":3,"version":"0.17.1","reg":"open"}
```

A request can include `id`; another server does not answer it. Clients require a matching nonce,
use the packet sender as the address, validate the advertised port, and remove controls and
invisible characters from names before display (at most 64 code points). These are **untrusted
hints**, with no automatic change of a saved address or certificate trust.

mDNS and broadcast probes start concurrently. Each interface uses an ephemeral UDP socket,
three broadcasts at 300 ms intervals, to its broadcast address and 255.255.255.255. If nothing
was found after 1.5 s, a unicast sweep starts: only 10/8, 172.16/12, 192.168/16, 169.254/16;
/23 and narrower are searched in full, larger networks only in the local /24. Own, network,
and broadcast addresses are excluded. At most 512 targets per interface, batches of 32 every
50 ms, two passes separated by 700 ms. Replies to unicast must come from the contacted address.
Results merge by server UUID, otherwise by address and port, retaining methods `mdns`, `probe`,
`sweep`. `discover(Duration)` still returns addresses. UDP sockets accept a caller-supplied
network binder for Android; shared code remains compatible with API 26.

The default HTTP port is 27346; if occupied, the server chooses from the next nine. An explicit
non-default port is preserved. The beacon stays on 27346 and reports the actual HTTP port.

If discovery finds nothing (for example multicast is blocked, see `mdns-docker-check.md`),
the user enters the address manually as `host` or `host:port`; the default port is `27346`.
Clients remember the servers they have used.

## 2. REST

Request and response bodies are JSON (`Content-Type: application/json`, UTF-8). Fields whose
value is `null` are left out; unknown fields are ignored. Times are ISO-8601 in UTC.

JSON request bodies are limited to 65,536 bytes even without `Content-Length`.
Login attempts, successful or not, share a fixed 60-second window starting at the first
attempt. The server checks the remote address first (60 attempts), then the case-insensitive
username (10 attempts across addresses). Each counter table holds up to 8,192 keys.
New keys beyond that cap must wait until the next window. Restarting clears the counters.

Every endpoint except the first three needs the session token:

```
Authorization: Bearer q3Vh...43 characters...
```

| Method and path                   | Token | Purpose                                             |
|-----------------------------------|-------|-----------------------------------------------------|
| `GET /api/server`                 | no    | name and protocol version of the server             |
| `POST /api/auth/register`         | no    | create an account, returns a token                  |
| `POST /api/auth/login`            | no    | returns a token                                     |
| `POST /api/auth/logout`           | yes   | revokes the token of the request                    |
| `GET /api/me`                     | yes   | the user the token belongs to, with their role      |
| `GET /api/users?q=part`           | yes   | the other users of the server with their roles (not for guests) |
| `PUT /api/users/{name}/role`      | yes   | change the role of a user (owner and administrators) |
| `GET /api/chats`                  | yes   | the chats of the user                               |
| `POST /api/chats`                 | yes   | open a direct chat or create a group (not for guests) |
| `GET /api/chats/{id}/messages`    | yes   | messages of a chat (members only)                   |
| `POST /api/chats/{id}/read`       | yes   | mark messages as read (members only)                |
| `PATCH /api/chats/{id}` | yes | rename a group using `{"title":"Planning"}` |
| `PUT /api/chats/{id}/owner` | yes | transfer ownership using `{"username":"carol"}` |
| `DELETE /api/chats/{id}/members/{username}` | yes | leave a group or remove a member |
| `POST /api/chats/{id}/members`    | yes   | add a user to a group (its owner, or a member of it who is owner or administrator of the server) |
| `GET /api/boards?chatId=7` | yes | summaries of accessible boards, optional chat filter |
| `GET /api/boards/{id}` | yes | board snapshot |
| `POST /api/boards` | yes | create a board in a chat |
| `PATCH /api/boards/{id}` | yes | rename a board |
| `DELETE /api/boards/{id}` | yes | remove a board and its contents |
| `POST /api/boards/{id}/columns` | yes | append a column |
| `PATCH /api/columns/{id}` | yes | change title or done flag |
| `POST /api/columns/{id}/move` | yes | position before another column or at the end |
| `DELETE /api/columns/{id}` | yes | remove an empty column |
| `POST /api/boards/{id}/cards` | yes | append a card |
| `PATCH /api/cards/{id}` | yes | edit or assign a card |
| `POST /api/cards/{id}/move` | yes | move a card within this board |
| `DELETE /api/cards/{id}` | yes | remove a card |
| `GET /api/cards?assignee=me` | yes | accessible assignments, unfinished first |
| `GET /api/admin/settings` | yes | effective server settings and config-locked keys (owner and administrators) |
| `PUT /api/admin/settings` | yes | update unlocked server settings, writes audit log (owner only) |
| `POST /api/admin/invites` | yes | create a one-time or limited-use invitation code (owner and administrators) |
| `GET /api/admin/audit?before=&limit=` | yes | audit log entries, newest first (owner only) |
| `PUT /api/server/owner` | yes | transfer server ownership with current password confirmation (owner only) |

### 2.1 Errors

Errors return a JSON body `{ "code": "...", "message": "..." }`. Clients branch on `code` and
show their own text in the user's language; `message` is English, for logs and as a fallback.

| HTTP status | `code`            | When                                                              |
|-------------|-------------------|-------------------------------------------------------------------|
| 400         | `bad_request`     | missing or malformed body or parameter, a value breaks the rules  |
| 401         | `unauthorized`    | no token, invalid, expired or revoked token; wrong name or password at login |
| 403         | `forbidden`       | not a member of the chat; the user's role does not allow it (see 2.4); a path outside the API |
| 403         | `registration_closed` | registration is closed or requires an active invitation code (C5, C9.2) |
| 404         | `not_found`       | the chat or user does not exist                                   |
| 405         | `bad_request`     | wrong HTTP method                                                 |
| 409 | `limit_reached` | board, column or card count exceeded |
| 409 | `conflict` | deleting a column that contains cards |
| 409         | `username_taken`  | register with a name that already exists                          |
| 413         | `too_large`       | JSON request body exceeds 64 KiB                                  |
| 429         | `rate_limited`    | login limit reached, see `Retry-After` in seconds                  |
| 500         | `internal_error`  | unexpected failure on the server                                  |

A chat that exists but is not the user's answers `forbidden`; an id that does not exist
answers `not_found`.

### 2.2 Server information

```
GET /api/server

{ "name": "Lab 3", "protocolVersion": 3, "version": "0.7.1+61.47357e5", "features": ["boards"] }
```

`version` (of the server program: version, build number, commit, `.dirty` for a build with
uncommitted changes) is missing when unknown (built without git). A client that needs another
`protocolVersion` tells the user to update instead of trying to log in.

`features` lists optional capabilities the server enables, such as `boards`, `profiles`,
`tls`, `attachments`, `git` and `admin`. The current server advertises `boards`. Clients
treat an omitted field or JSON `null` as an empty list and accept unfamiliar names.
`Messenger` refreshes the list on every successful connection. The endpoint is public.

### 2.3 Accounts and sessions

Registration and login take the same body and return the same response:

```
POST /api/auth/register          (201 Created)
POST /api/auth/login             (200 OK)

{ "username": "alice", "password": "correct horse" }

{ "token": "q3Vh...43 characters...", "username": "alice", "expiresAt": "2026-12-14T10:15:30Z" }
```

* username: 3 to 32 characters, letters `A-Z a-z`, digits, `.`, `_`, `-`; unique ignoring case;
* password: at least 8 characters and at most 72 bytes in UTF-8 (the BCrypt limit).

The server stores passwords as BCrypt hashes (Spring Security `BCryptPasswordEncoder`).
The token is 32 random bytes from `SecureRandom`, Base64url-encoded. The server stores only
the SHA-256 hash of the token, so a copy of the database does not contain usable tokens.
A token is valid for 30 days. Login and register always issue a new token. A new user is a
member of the general chat at once. The first user to register on a server becomes its owner;
every later one gets the role `member`, or `guest` if the server is started with
`joint.default-role=guest` (see 2.4).

`POST /api/auth/logout` (no body, `204 No Content`) revokes the token of the request: it stops
working for REST and for new WebSocket connections, and WebSocket connections that were
authenticated with it are closed with status 1008. Other sessions of the same user stay valid.

`GET /api/me` returns the user of the token with the role they have now:
`{ "username": "alice", "role": "owner" }`. Clients ask it on every (re)connect: it tells
whether a saved session is still valid (`unauthorized` if not) and which role to show.

### 2.4 Users and roles

```
GET /api/users?q=ali

[ { "username": "alice2", "role": "member" }, { "username": "malice", "role": "guest" } ]
```

The other users of the server whose name contains `q` (ignoring case; without `q`: all), in
alphabetical order, at most 200. The user who asks is not in the list. A guest gets `forbidden`.

Every user has exactly one role. It belongs to the whole server, not to a chat:

| `role`   | Who                                                        | May                                                          |
|----------|------------------------------------------------------------|--------------------------------------------------------------|
| `owner`  | the first user who registered; exactly one                 | everything an administrator may; give and take the roles `admin`, `member`, `guest` |
| `admin`  | made one by the owner                                      | everything a member may; make members guests and guests members; add users to the groups they are a member of |
| `member` | every new user (unless the server makes new users guests)  | read and write their chats, see the users, open direct chats, create groups, add users to the groups they own |
| `guest`  | made one by the owner or an administrator, or every new user of a server started with `joint.default-role=guest` | read the general chat (not write to it); read and write the direct chats and groups others bring them into |

Who may do what; "no" is answered with `forbidden` and changes nothing:

| Request                                    | owner | admin | member | guest |
|--------------------------------------------|:-----:|:-----:|:------:|:-----:|
| read, write or change a chat they are **not a member of** | no | no | no | no |
| `chat.message` to the general chat         | yes   | yes   | yes    | no    |
| `chat.message` to a direct chat or group they are in | yes | yes | yes | yes   |
| `GET /api/users`                           | yes   | yes   | yes    | no    |
| `POST /api/chats` for a new direct chat or a group | yes | yes | yes | no  |
| `POST /api/chats` for a direct chat that exists already (returns it) | yes | yes | yes | yes |
| `POST /api/chats/{id}/members` in a group they own | yes | yes | yes | no |
| `POST /api/chats/{id}/members` in a group they are only a member of | yes | yes | no | no |
| `PUT /api/users/{name}/role`               | see below | see below | no | no |

A role opens no chat: the owner and the administrators cannot read, write or change a chat
they are not a member of, like everyone else. A guest who asks for a direct chat with a name
that does not exist gets `forbidden` too, not `not_found`: the names of the users cannot be
found out that way.

```
PUT /api/users/bob/role

{"role":"guest"}

{"username":"bob","role":"guest"}
```

Changes the role of another user and returns that user. Who may change what:

* the **owner** gives any other user the role `admin`, `member` or `guest`;
* an **administrator** changes `member` to `guest` and `guest` to `member`, nothing else (not
  the role of the owner or of another administrator, and nobody becomes an administrator);
* nobody changes their own role, and the role `owner` is neither given nor taken away.

Everything else is `forbidden`; a role that does not exist is `bad_request`; a user that does
not exist is `not_found` for the owner and the administrators and `forbidden` for everyone else.

The server checks every request with the role stored at that moment, so a new role applies at
once, also to connections and tokens that existed before. The user whose role has changed is
told on their WebSocket connections (`user.updated`, see 3.2).

### 2.5 Chats

There are three kinds of chats:

| `kind`    | Members                                                       | Created by                 |
|-----------|---------------------------------------------------------------|----------------------------|
| `general` | every user of the server; exactly one such chat exists        | the server                 |
| `direct`  | exactly two users; at most one direct chat per pair           | `POST /api/chats`          |
| `group`   | the current owner and the other group members          | `POST /api/chats`          |

A chat as one of its members sees it (`ChatSummary`):

```json
{"id":5,"kind":"group","title":"Команда","owner":"alice","members":["alice","bob"],"memberCount":2,"lastMessage":{"messageId":9,"chatId":5,"author":"bob","text":"Готово","sentAt":"2026-11-14T10:15:30Z"},"unreadCount":3,"lastReadMessageId":6}
```

| Field               | Meaning                                                                         |
|---------------------|---------------------------------------------------------------------------------|
| `id`                | unique id of the chat on this server                                            |
| `kind`              | `general`, `direct` or `group`                                                  |
| `title`             | name to show: `general`, the group title, or for a direct chat the other user   |
| `peer`              | direct chats only: the other user                                               |
| `owner`             | groups only: the current group owner (independent of server role) |
| `members`           | user names in alphabetical order; empty for the general chat                    |
| `memberCount`       | number of members                                                               |
| `lastMessage`       | the newest message (see 3.2), missing if the chat is empty                      |
| `unreadCount`       | messages of other users that are newer than `lastReadMessageId`                 |
| `lastReadMessageId` | the newest message this user has marked as read (0 = none)                      |

`title`, `peer`, `unreadCount` and `lastReadMessageId` depend on who asks.

`GET /api/chats` returns the user's chats as an array, the most recently active chat first.

`POST /api/chats` opens a direct chat or creates a group and returns its `ChatSummary` (200):

```json
{ "kind": "direct", "username": "bob" }
{ "kind": "group", "title": "Команда", "members": ["bob", "carol"] }
```

* `direct`: if the two users have a direct chat already, that one is returned (also when both
  ask at the same moment). A chat with oneself is `bad_request`, an unknown user `not_found`.
  A guest cannot start a direct chat (`forbidden`), but gets the one someone started with them.
* `group`: the title has 1 to 64 characters (surrounding spaces are removed) and need not be
  unique. `members` may be empty or missing; the creator is initially a member and the owner. If
  one of the names does not exist, the answer is `not_found` and no group is created. A guest
  cannot create a group (`forbidden`).

`POST /api/chats/{id}/members` with `{ "username": "carol" }` adds a user to a group and
returns the new `ChatSummary`. The owner of the group may do that, and a member of the group
who is the owner or an administrator of the server (`forbidden` otherwise, see 2.4); the general
chat and direct chats cannot get members this way (`bad_request`). Adding a member twice changes
nothing. Messages written before a user joined do not count as unread for that user, but the
user may read them.

### 2.6 Messages of a chat

```
GET /api/chats/5/messages?limit=50
GET /api/chats/5/messages?before=120&limit=50
GET /api/chats/5/messages?after=120&limit=200
```

Returns an array of messages (the payload of `chat.message`, see 3.2), oldest first.

| Parameter | Meaning                                                                             |
|-----------|-------------------------------------------------------------------------------------|
| `limit`   | 1 to 200, default 50                                                                |
| `before`  | only messages with a smaller id; with it or without any bound: the **newest** `limit` messages (scrolling back) |
| `after`   | only messages with a larger id: the **first** `limit` messages after that id (catching up without gaps) |

`POST /api/chats/{id}/read` with `{ "messageId": 120 }` (`204 No Content`) tells the server
that the user has seen the chat up to that message. The read mark never moves back and never
past the newest message of the chat. When the mark advances, the server sends a
`chat.updated` snapshot to every connected session of this account only. Duplicate and
older marks cause no event. After reconnect, the chat list includes the latest stored mark.

## 3. WebSocket messages

### 3.1 Envelope

Every WebSocket message is one text frame containing one JSON object with four fields:

```json
{
  "type": "chat.message",
  "id": "5f0c6c9e-7f3b-4c55-9d0e-2b4f0b1a7c11",
  "timestamp": "2026-11-14T10:15:30Z",
  "payload": { }
}
```

| Field       | Type   | Meaning                                                              |
|-------------|--------|----------------------------------------------------------------------|
| `type`      | string | message type, decides the structure of `payload` (see 3.2)           |
| `id`        | string | sender-chosen id (usually a UUID). Replies refer to it as `ref`|
| `timestamp` | string | when the sender created the message, ISO-8601 in UTC                 |
| `payload`   | object | type-specific content                                                |

A message with a missing field, an unknown `type` or a payload that does not fit the type
is rejected with an `error` message (`bad_request`).

### 3.2 Message types

| `type`         | Direction        | Payload fields                                         |
|----------------|------------------|--------------------------------------------------------|
| `auth`         | client → server  | `token`                                                |
| `chat.message` | both             | `chatId`, `text` (client); plus `messageId`, `author`, `sentAt` (server) |
| `chat.removed` | server → client | `chatId` of a group this user has left or been removed from |
| `chat.updated` | server → client  | `chat` (a `ChatSummary`, see 2.5)                      |
| `board.changed` | server → client | `patch` (see Task boards below) |
| `user.updated` | server → client  | `user` (the user of the connection with their role, see 2.4) |
| `ack`          | server → client  | `ref`                                                  |
| `error`        | server → client  | `ref` (may be missing), `code`, `message`              |

#### `auth`

```json
{ "type": "auth", "id": "a1", "timestamp": "2026-11-14T10:15:30Z",
  "payload": { "token": "q3Vh..." } }
```

The first message must authenticate the connection within 10 seconds. Otherwise the server closes it with status 1008. The server answers with `ack` (`ref` = id of the
`auth` message) or with `error` (`unauthorized`) and closes the connection with status
1008 (policy violation). After the `ack` the server sends the user's new messages and chat
changes on this connection; it does not send old messages (see 3.3).

#### `chat.message`

Client to server (only `chatId` and `text`):

```json
{ "type": "chat.message", "id": "c1", "timestamp": "2026-11-14T10:15:30Z",
  "payload": { "chatId": 1, "text": "Hello" } }
```

Server to client (all fields, assigned by the server when the message is stored):

```json
{"type":"chat.message","id":"id-1","timestamp":"2026-11-14T10:15:30Z","payload":{"messageId":42,"chatId":1,"author":"alice","text":"Hello","sentAt":"2026-11-14T10:15:30Z"}}
```

* `text`: 1 to 2000 characters, not only whitespace.
* `chatId`: a chat the sender is a member of; otherwise the answer is `error` with `forbidden`
  (or `not_found`), nothing is stored, and the connection stays open. The same happens when a
  guest writes to the general chat.
* `messageId` grows with every stored message in every chat, so it also gives the order.
* `author`, `messageId` and `sentAt` sent by a client are ignored: the server sets them.
* The stored message goes to every connection of every member of the chat, including the
  sender's own connections (other devices of the same user see it too).

#### Group management and `chat.removed`

The server advertises `group-management`. All actions require current group membership.
The owner below is the current group owner. Server staff means a server owner or administrator.

| Action | Group owner (non-guest) | Other staff | Other member | Guest |
|---|---|---|---|---|
| Rename, add or remove another member except the owner | yes | yes | no | no |
| Transfer to another existing non-guest member | yes | no | no | no |
| Leave | transfer first | yes | yes | yes |

A demoted group owner needs a non-guest role again before transferring. No one can remove
the current owner. Rename uses the creation title limits. Remaining members receive
`chat.updated`. The caller receives their updated ChatSummary, except on leaving.
On leaving, the response and the `chat.removed` payload sent to all departing sessions
are `{"chatId":7}`. Clients discard cached conversations, pending messages and boards.
Rejoining requires a new invitation by a manager. Board assignments stay on the cards
but are excluded from the departing user's assigned cards while access is revoked.

#### `chat.updated`

```json
{ "type": "chat.updated", "id": "s3", "timestamp": "2026-11-14T10:15:30Z",
  "payload": { "chat": { "id": 6, "kind": "direct", "title": "alice", "peer": "alice",
                         "members": ["alice", "bob"], "memberCount": 2,
                         "unreadCount": 0, "lastReadMessageId": 0 } } }
```

A chat the user is a member of is new or has changed: a direct chat was opened with the user,
the user was added to a group, a group got another member, or someone registered (the general
chat has one more member). The payload is the chat as this user sees it; the client adds it to
its chat list or replaces the entry. A read on another device also updates this account’s
entry. For the same last message, only a higher `lastReadMessageId` replaces the unread
count. An older last message cannot replace a newer one.

#### `user.updated`

```json
{"type":"user.updated","id":"id-3","timestamp":"2026-11-14T10:15:30Z","payload":{"user":{"username":"bob","role":"guest"}}}
```

The role of the user of this connection has changed. It is sent to every connection of that
user and to nobody else. The client adjusts what it offers; what is allowed is decided by the
server, which already uses the new role.

#### `ack`

```json
{ "type": "ack", "id": "s1", "timestamp": "2026-11-14T10:15:30Z", "payload": { "ref": "c1" } }
```

For `auth`, the connection is authenticated. For `chat.message`, the server accepted the
message and sent the stored payload to the requesting connection before the `ack`. A new
message also goes to every other connection of the chat's members.

#### `error`

```json
{ "type": "error", "id": "s2", "timestamp": "2026-11-14T10:15:30Z",
  "payload": { "ref": "c1", "code": "bad_request", "message": "Message text must not be empty" } }
```

The codes are the ones of 2.1: `bad_request` (malformed JSON, unknown type, invalid fields),
`unauthorized` (invalid token, or a message sent before `auth`), `forbidden`, `not_found`,
`internal_error`.

### 3.3 Conversation

```
client                                   server
  |  POST /api/auth/login                  |
  |--------------------------------------->|
  |  200 {token}                           |
  |<---------------------------------------|
  |  WebSocket upgrade GET /ws             |
  |--------------------------------------->|
  |  auth {token}                (id=a1)   |
  |--------------------------------------->|
  |  ack {ref=a1}                          |   from now on: new messages and chat changes
  |<---------------------------------------|
  |  GET /api/chats                        |
  |--------------------------------------->|
  |  200 [chats with unread counters]      |
  |<---------------------------------------|
  |  GET /api/chats/1/messages?limit=50    |   when the user opens a chat
  |--------------------------------------->|
  |  200 [messages]                        |
  |<---------------------------------------|
  |  chat.message {chatId,text}  (id=c1)   |
  |--------------------------------------->|  stored in SQLite
  |  chat.message {messageId,...}          |  sent to every connection of the chat's
  |<---------------------------------------|  members, including the sender's
  |  ack {ref=c1}                          |
  |<---------------------------------------|
```

**Nothing lost, nothing twice.** A client connects the WebSocket *first* and reads the chat
list and the history over REST *afterwards*. A message that is stored while it does so
arrives over the WebSocket; a message that was stored before is in the REST answers. A message
that arrives both ways has the same `messageId`, so the client keeps it once. On the server,
storing a message and handing it to the connections happen under one lock, so every connection
receives the messages of a chat in the order of their ids.

**Reconnecting.** A client opens a new connection with the same token, reads the chat list
again and, for the chats it has loaded, asks for `messages?after=<newest id it has>` until a
page is not full. The shared client library (`Messenger` in `client-core`) does all of this and
reconnects automatically after 1, 2, 5, 10, then every 30 seconds, always to the same address.

**Delivery.** A client shows its own message as "sending" until the `ack` arrives. If the
server answers `error`, or the connection ends before the `ack`, the message is "not sent" and
after a successful connection `Messenger` automatically retries failures caused by lost or
absent connectivity (`offline`) that are younger than ten minutes. It sends them in creation
order within each chat, using the same envelope `id`. Messages rejected by the server and
messages at least ten minutes old remain failed until the user retries or removes them.
The pending messages live only in the current client session; closing the client discards them.

For each author, the server records `chat.message` envelope ids of 1–64 Java characters.
Retrying an id in the same chat returns the original stored message and `ack` to the
requesting connection. The history keeps one row and other connections receive one copy.
Reusing the id in another chat returns `bad_request` if the sender is allowed to post there.
An empty string or an id longer than 64 characters is accepted without retry protection.
Servers prior to this change can still store a retry twice.

### 3.4 Connection health and closing

* **Heartbeat:** clients send a WebSocket ping (control frame, not a JSON message) every
  15 s. The server answers with a pong automatically. If the previous ping is still
  unanswered at the next interval, OkHttp reports a heartbeat timeout. A silent loss
  typically takes 15–30 s to detect. This detects connections that die
  without any packet (pulled cable, Wi-Fi gone), which TCP alone notices only after minutes.
* The server also pings each authenticated client every 30 s. After sending the first
  unanswered ping it allows 60 s for a pong, then closes with status 1011. Text messages,
  ping frames and close frames all use the connection's sender thread.
* **Slow clients:** the server queues messages per connection. A client that does not read
  is disconnected when its 500-frame outbox overflows (Spring status 4500). A failed socket
  write also ends the connection. Other clients continue receiving messages.
* During orderly shutdown, status 1001 takes priority over queued chat frames. All senders
  share a five-second deadline. A connection already blocked on a socket write can end before
  its peer receives the close frame.
* **Close status codes** a client may see: 1000 normal close, 1001 server shutting down,
  1006 connection lost (no close frame, e.g. after an abrupt process exit),
  1008 rejected (authentication timeout, invalid token or logout), 1011 server error or
  missing pong, 4500 unreliable session.

## 4. Versioning

The protocol version is advertised in the mDNS TXT record (`version`) and in `GET /api/server`.
Additive changes (new optional fields, new message types, new endpoints) keep the version;
incompatible changes increase it.

For that to work, a client ignores fields it does not know and, from version 3 on, skips a
WebSocket message whose `type` it does not know. (A version 2 client reported such a message as
an error, which is one reason why the roles came with a new version number.) The server stays
strict: a client that sends an unknown type gets `bad_request`.

## External TLS configuration

With `server.ssl.*` configured, REST and WebSocket use HTTPS/WSS on the configured server
port. Discovery publishes `tls=true` with a 20-character C9.1 certificate fingerprint in UDP
replies and `tls=1` plus `fp` in mDNS TXT. The mDNS client accepts legacy `tls=true` too.
Without a saved pin, JVM clients require a trusted CA and matching SAN. Discovery metadata never grants trust.
A confirmed pin applies to the host and port for both REST and WebSocket. The TLS peer must
present the same leaf certificate before any login or session data can be sent. A changed
certificate or cleartext connection at that address is rejected. The anonymous probe sends
only GET /api/server, follows no redirects and cannot persist trust. See [C6](plan/contracts.md#c6-tls-и-доверие-этап-11).
Default HTTP/WS and existing endpoints remain unchanged. Stage 11 fingerprint policies and
downgrade protection are not implemented by this external-CA configuration. See
[the stand instructions](network/lan-tls-stand.md).

## Task boards

The `boards` capability enables boards in general and group chats. Membership is mandatory
even for staff. Guests read, other members edit cards. Staff and non-guest group owners
manage boards and columns. Direct chats return `bad_request`.

Create with `{"chatId":7,"title":"Sprint","template":"kanban"}`. Templates are `kanban`,
`scrum`, `waterfall` and `empty`. Optional `columns` supplies localized names in template
order (custom columns for empty). Kanban and Scrum mark their final column done.
A chat holds 20 boards. A board holds 20 columns and 1000 cards. Board and column titles
take 1–64 Java characters, card titles 1–200 and descriptions 0–4000.
Use `title` and `done` for columns. Card creation takes `columnId`, `title`, optional
`description` and `assignee` (chat member name). PATCH leaves absent or null fields
unchanged. An empty string clears the description or assignment. Move a card with
`columnId` and optional `beforeCardId`, a column with optional `beforeColumnId`.
An absent or missing anchor appends. See the [JSON examples](../protocol/src/test/resources/golden/).

The board list sorts by latest update. A snapshot contains `summary`, `columns` and `cards`.
Each successful write returns the same BoardPatch delivered after commit in
`board.changed` to every member session including the author. Versions start at 1 and
advance once per write. Ignore older or equal versions. On deletion remove the board.
On a gap or `resync` (over 200 changed cards), reload the open board. Otherwise replace
the summary, upsert columns and cards by id and remove listed ids. Sort columns by position,
cards by position then id. After WebSocket authentication reload the list and open boards.
