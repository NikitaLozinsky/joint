-- Roles of the users on this server: owner, admin, member, guest (see docs/protocol.md).
-- A role belongs to the whole server, not to a chat.

ALTER TABLE users ADD COLUMN role TEXT NOT NULL DEFAULT 'member'
    CHECK (role IN ('owner', 'admin', 'member', 'guest'));

-- A server that already has users: the one who registered first becomes its owner, the others
-- stay members. On an empty database the first user to register becomes the owner.
UPDATE users SET role = 'owner' WHERE id = (SELECT MIN(id) FROM users);

-- At most one owner, also when two users register at the same moment.
CREATE UNIQUE INDEX idx_users_single_owner ON users (role) WHERE role = 'owner';
