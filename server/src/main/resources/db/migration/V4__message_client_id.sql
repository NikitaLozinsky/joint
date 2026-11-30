-- Scope retry identifiers to their authors. Existing messages have no client id.
ALTER TABLE messages ADD COLUMN client_id TEXT;
CREATE UNIQUE INDEX idx_messages_client_id ON messages (author_id, client_id)
    WHERE client_id IS NOT NULL;
