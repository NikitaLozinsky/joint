-- Initial schema. Times are stored as Unix time in milliseconds (UTC).

-- Users who can log in. Usernames are unique ignoring case ('Alice' and 'alice' are the same user).
CREATE TABLE users (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    username      TEXT    NOT NULL COLLATE NOCASE UNIQUE,
    password_hash TEXT    NOT NULL,
    created_at    INTEGER NOT NULL
);

-- Session tokens. Only the SHA-256 hash of a token is stored, never the token itself.
CREATE TABLE auth_tokens (
    token_hash TEXT    PRIMARY KEY,
    user_id    INTEGER NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    created_at INTEGER NOT NULL,
    expires_at INTEGER NOT NULL
);

CREATE INDEX idx_auth_tokens_user ON auth_tokens (user_id);

-- Chat rooms. This version has exactly one room, 'general'.
CREATE TABLE rooms (
    id   INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT    NOT NULL UNIQUE
);

-- Chat messages. AUTOINCREMENT guarantees that ids are never reused, so the id also gives the order.
CREATE TABLE messages (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    room_id    INTEGER NOT NULL REFERENCES rooms (id),
    author_id  INTEGER NOT NULL REFERENCES users (id),
    body       TEXT    NOT NULL,
    created_at INTEGER NOT NULL
);

CREATE INDEX idx_messages_room ON messages (room_id, id);

INSERT INTO rooms (name) VALUES ('general');
