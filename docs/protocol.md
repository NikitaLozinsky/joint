# Joint protocol (version 1)

This document describes how clients talk to a Joint server. The Java implementation is in the
`protocol` module (`org.milk13.joint.protocol`); the server and all clients use the same classes
and the same `JsonCodec`, so they always agree on the format.

A client uses two channels:

| Channel   | Used for                                   | Address                          |
|-----------|--------------------------------------------|----------------------------------|
| REST/HTTP | registration and login (returns a token)   | `http://<host>:<port>/api/...`   |
| WebSocket | real-time chat (authenticated by token)    | `ws://<host>:<port>/ws`          |

TLS is not used yet (planned: self-signed certificate with fingerprint check on first
connection, like SSH). Until then, run the server only in trusted networks.

## 1. Finding the server (mDNS / DNS-SD)

The server advertises itself in the local network with multicast DNS:

| Field        | Value                                             |
|--------------|---------------------------------------------------|
| Service type | `_joint._tcp.local.`                              |
| Instance     | the server name (`joint.server-name`, default `Joint Server`) |
| Port         | the HTTP/WebSocket port (`server.port`, default `8080`)       |
| TXT `version`| protocol version, currently `1`                   |
| TXT `ws`     | WebSocket path, currently `/ws`                   |

If discovery finds nothing (for example multicast is blocked, see `mdns-docker-check.md`),
the user enters the address manually as `host` or `host:port`; the default port is `8080`.

## 2. REST: registration and login

Both endpoints take the same JSON body and return the same response.

```
POST /api/auth/register
POST /api/auth/login
Content-Type: application/json

{ "username": "alice", "password": "correct horse" }
```

Success (`201 Created` for register, `200 OK` for login):

```json
{ "token": "q3Vh...43 characters...", "username": "alice", "expiresAt": "2026-12-14T10:15:30Z" }
```

Errors return a JSON body `{ "code": "...", "message": "..." }`:

| HTTP status | `code`            | When                                                        |
|-------------|-------------------|-------------------------------------------------------------|
| 400         | `bad_request`     | missing body or fields, username or password breaks the rules |
| 401         | `unauthorized`    | login with unknown username or wrong password               |
| 409         | `username_taken`  | register with a username that already exists                |

Rules:

* username: 3 to 32 characters, letters `A-Z a-z`, digits, `.`, `_`, `-`; unique ignoring case;
* password: at least 8 characters and at most 72 bytes in UTF-8 (the BCrypt limit).

The server stores passwords as BCrypt hashes (Spring Security `BCryptPasswordEncoder`).
The token is 32 random bytes from `SecureRandom`, Base64url-encoded. The server stores only
the SHA-256 hash of the token, so a copy of the database does not contain usable tokens.
A token is valid for 30 days. Login and register always issue a new token.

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
| `id`        | string | unique id chosen by the sender (a UUID); replies refer to it as `ref`|
| `timestamp` | string | when the sender created the message, ISO-8601 in UTC                 |
| `payload`   | object | type-specific content                                                |

Conventions:

* Fields whose value is `null` are left out.
* Unknown fields are ignored, so a newer peer may add fields without breaking older ones.
* A message with a missing field, an unknown `type` or a payload that does not fit the type
  is rejected with an `error` message (`bad_request`).

### 3.2 Message types

| `type`         | Direction        | Payload fields                                         |
|----------------|------------------|--------------------------------------------------------|
| `auth`         | client → server  | `token`                                                |
| `chat.message` | both             | `room`, `text` (client); plus `messageId`, `author`, `sentAt` (server) |
| `ack`          | server → client  | `ref`                                                  |
| `error`        | server → client  | `ref` (may be missing), `code`, `message`              |

#### `auth`

```json
{ "type": "auth", "id": "a1", "timestamp": "2026-11-14T10:15:30Z",
  "payload": { "token": "q3Vh..." } }
```

Must be the first message on a connection. The server answers with `ack` (`ref` = id of the
`auth` message) or with `error` (`unauthorized`) and closes the connection with status
1008 (policy violation).

#### `chat.message`

Client to server (only `room` and `text`):

```json
{ "type": "chat.message", "id": "c1", "timestamp": "2026-11-14T10:15:30Z",
  "payload": { "room": "general", "text": "Hello" } }
```

Server to client (all fields, assigned by the server when the message is stored):

```json
{"type":"chat.message","id":"id-1","timestamp":"2026-11-14T10:15:30Z","payload":{"messageId":42,"room":"general","author":"alice","text":"Hello","sentAt":"2026-11-14T10:15:30Z"}}
```

* `text`: 1 to 2000 characters, not only whitespace.
* `room`: in this version only `general` exists.
* `messageId` grows with every stored message, so it also gives the order of messages.
* `author`, `messageId` and `sentAt` sent by a client are ignored: the server sets them.

#### `ack`

```json
{ "type": "ack", "id": "s1", "timestamp": "2026-11-14T10:15:30Z", "payload": { "ref": "c1" } }
```

For `auth`: the connection is authenticated. For `chat.message`: the message was stored and
delivered to everyone in the room.

#### `error`

```json
{ "type": "error", "id": "s2", "timestamp": "2026-11-14T10:15:30Z",
  "payload": { "ref": "c1", "code": "bad_request", "message": "Message text must not be empty" } }
```

| `code`           | Meaning                                                       |
|------------------|---------------------------------------------------------------|
| `bad_request`    | malformed JSON, unknown type, invalid fields                  |
| `unauthorized`   | invalid or expired token, or a message sent before `auth`     |
| `unknown_room`   | `room` does not exist                                         |
| `internal_error` | unexpected server failure                                     |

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
  |  ack {ref=a1}                          |
  |<---------------------------------------|
  |  chat.message ... (history, oldest first, up to 100) |
  |<---------------------------------------|
  |  chat.message {room,text}    (id=c1)   |
  |--------------------------------------->|  stored in SQLite
  |  chat.message {messageId,...}          |  sent to every client in the room,
  |<---------------------------------------|  including the sender
  |  ack {ref=c1}                          |
  |<---------------------------------------|
```

Joining the room (sending the history) and posting a message are done under the same lock on
the server, so a client never misses a message and never receives one twice, even when other
users write while it connects.

### 3.4 Connection health and closing

* **Heartbeat:** clients send a WebSocket ping (control frame, not a JSON message) every
  15 s; the server answers with a pong automatically. If no pong arrives within 10 s, the
  client treats the connection as dead and reports it. This detects connections that die
  without any packet (pulled cable, Wi-Fi gone), which TCP alone notices only after minutes.
* **Slow clients:** the server queues messages per connection. A client that does not read
  is disconnected with status 1011 when 500 messages are waiting, or when one write blocks for
  20 s. Other clients are not delayed by it.
* **Close status codes** a client may see: 1000 normal close, 1001 server shutting down,
  1006 connection lost (no close frame; currently also when the server process stops),
  1008 rejected (`auth` failed), 1011 server error or client too slow.
* **Reconnect:** a client may open a new connection with the same token at any time. The
  server sends the history again; clients skip messages whose `messageId` they have already
  shown.

## 4. Versioning

The protocol version is advertised in the mDNS TXT record (`version`). Additive changes (new
optional fields, new message types) keep the version; incompatible changes increase it.
