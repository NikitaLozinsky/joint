-- Chats: the single room 'general' becomes one chat among several kinds.
--   general  every user is a member (exactly one such chat exists)
--   direct   a personal dialog of two users (at most one per pair)
--   group    a chat with a title; its creator is the owner
-- Existing users and messages are kept; message ids do not change.

CREATE TABLE chats (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    kind       TEXT    NOT NULL CHECK (kind IN ('general', 'direct', 'group')),
    -- general: 'general'; group: the title chosen by its creator; direct: NULL
    -- (a direct chat is shown under the other user's name).
    title      TEXT,
    -- group: the user who created it and may add members; otherwise NULL.
    owner_id   INTEGER REFERENCES users (id),
    -- direct: '<smaller user id>:<larger user id>'; otherwise NULL. UNIQUE allows many NULLs,
    -- so this guarantees one dialog per pair of users, also when both open it at the same time.
    direct_key TEXT    UNIQUE,
    created_at INTEGER NOT NULL
);

-- At most one general chat.
CREATE UNIQUE INDEX idx_chats_single_general ON chats (kind) WHERE kind = 'general';

-- The old room keeps its id, so the messages below still point to it.
INSERT INTO chats (id, kind, title, created_at)
SELECT id, 'general', name, 0 FROM rooms;

-- Who may read and write a chat. last_read_message_id is the newest message the user has seen:
-- newer messages of other users count as unread.
CREATE TABLE chat_members (
    chat_id              INTEGER NOT NULL REFERENCES chats (id) ON DELETE CASCADE,
    user_id              INTEGER NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    joined_at            INTEGER NOT NULL,
    last_read_message_id INTEGER NOT NULL DEFAULT 0,
    PRIMARY KEY (chat_id, user_id)
) WITHOUT ROWID;

CREATE INDEX idx_chat_members_user ON chat_members (user_id);

-- SQLite cannot change a foreign key of an existing table, so the messages move to a new table
-- that refers to chats instead of rooms. The child table is replaced first, then the parent:
-- at no point does a row refer to a missing one (foreign keys stay switched on).
CREATE TABLE messages_new (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    chat_id    INTEGER NOT NULL REFERENCES chats (id),
    author_id  INTEGER NOT NULL REFERENCES users (id),
    body       TEXT    NOT NULL,
    created_at INTEGER NOT NULL
);

INSERT INTO messages_new (id, chat_id, author_id, body, created_at)
SELECT id, room_id, author_id, body, created_at FROM messages;

-- Keep the AUTOINCREMENT counter, so that ids are never reused.
UPDATE sqlite_sequence
SET seq = (SELECT seq FROM sqlite_sequence WHERE name = 'messages')
WHERE name = 'messages_new'
  AND EXISTS (SELECT 1 FROM sqlite_sequence WHERE name = 'messages');

DROP TABLE messages;
DROP TABLE rooms;
ALTER TABLE messages_new RENAME TO messages;

CREATE INDEX idx_messages_chat ON messages (chat_id, id);

-- Every existing user is a member of the general chat and has read what was written so far.
INSERT INTO chat_members (chat_id, user_id, joined_at, last_read_message_id)
SELECT c.id, u.id, u.created_at, COALESCE((SELECT MAX(m.id) FROM messages m WHERE m.chat_id = c.id), 0)
FROM chats c CROSS JOIN users u
WHERE c.kind = 'general';
