-- Server settings, audit log, invitation codes, and join requests table (contracts C5 and C9.2, card 14.1).

CREATE TABLE server_settings (
    key        TEXT    PRIMARY KEY,
    value      TEXT    NOT NULL,
    updated_at INTEGER NOT NULL,
    updated_by INTEGER REFERENCES users (id) ON DELETE SET NULL
);

CREATE TABLE audit_log (
    id       INTEGER PRIMARY KEY AUTOINCREMENT,
    at       INTEGER NOT NULL,
    actor_id INTEGER REFERENCES users (id) ON DELETE SET NULL,
    action   TEXT    NOT NULL,
    target   TEXT,
    detail   TEXT
);
CREATE INDEX idx_audit_log_id ON audit_log (id DESC);

CREATE TABLE invites (
    code_hash  TEXT    PRIMARY KEY,
    created_by INTEGER NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    created_at INTEGER NOT NULL,
    expires_at INTEGER NOT NULL,
    max_uses   INTEGER NOT NULL CHECK (max_uses >= 1),
    uses       INTEGER NOT NULL DEFAULT 0 CHECK (uses >= 0 AND uses <= max_uses),
    role       TEXT    NOT NULL CHECK (role IN ('member', 'guest'))
);

-- Created here per C9.2; approval mode itself is implemented in card 17.4.
CREATE TABLE join_requests (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    username      TEXT    NOT NULL COLLATE NOCASE,
    password_hash TEXT    NOT NULL,
    device        TEXT    NOT NULL DEFAULT '',
    code          TEXT    NOT NULL,
    poll_hash     TEXT    NOT NULL,
    status        TEXT    NOT NULL CHECK (status IN ('pending', 'approved', 'rejected', 'expired')),
    created_at    INTEGER NOT NULL,
    decided_at    INTEGER,
    decided_by    INTEGER REFERENCES users (id) ON DELETE SET NULL
);
CREATE UNIQUE INDEX idx_join_requests_pending ON join_requests (username) WHERE status = 'pending';
