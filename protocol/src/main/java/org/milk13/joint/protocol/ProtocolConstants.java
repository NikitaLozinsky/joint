package org.milk13.joint.protocol;

/**
 * Values that the server and every client must agree on.
 * See {@code docs/protocol.md} for the full protocol description.
 */
public final class ProtocolConstants {

    /**
     * Version of the protocol; advertised in the mDNS TXT record and in {@code GET /api/server}.
     * Version 2 introduced chats (general, direct, group) and the authenticated REST API,
     * version 3 the roles of the users ({@link Roles}).
     */
    public static final int PROTOCOL_VERSION = 3;

    /** Capability names advertised by a server that enables them. */
    public static final class Features {
        public static final String GROUP_MANAGEMENT = "group-management";
        public static final String BOARDS = "boards";
        public static final String PROFILES = "profiles";
        public static final String TLS = "tls";
        public static final String ATTACHMENTS = "attachments";
        public static final String GIT = "git";
        public static final String ADMIN = "admin";

        private Features() {
        }
    }

    /** DNS-SD service type the server advertises via mDNS. */
    public static final String MDNS_SERVICE_TYPE = "_joint._tcp.local.";

    /** mDNS TXT record keys. */
    public static final String TXT_PROTOCOL_VERSION = "version";
    public static final String TXT_WEBSOCKET_PATH = "ws";

    /** Port used when a manually entered address has no port. */
    public static final int DEFAULT_PORT = 27346;
    public static final int BEACON_PORT = DEFAULT_PORT;

    public static final String WEBSOCKET_PATH = "/ws";

    /** Public: name and protocol version of the server. */
    public static final String SERVER_INFO_PATH = "/api/server";
    public static final String REGISTER_PATH = "/api/auth/register";
    public static final String LOGIN_PATH = "/api/auth/login";
    /** Revokes the token of the request. */
    public static final String LOGOUT_PATH = "/api/auth/logout";
    /** The user the token belongs to. */
    public static final String ME_PATH = "/api/me";
    /** Other users of this server with their roles ({@code ?q=} filters by a part of the name); not for guests. */
    public static final String USERS_PATH = "/api/users";
    /** {@code GET}: the chats of the user; {@code POST}: open a direct chat or create a group. */
    public static final String CHATS_PATH = "/api/chats";
    /** {@code GET}/{@code PUT}: server settings (C5). */
    public static final String ADMIN_SETTINGS_PATH = "/api/admin/settings";
    /** {@code POST}: create a one-time or limited-use invitation code (C5). */
    public static final String ADMIN_INVITES_PATH = "/api/admin/invites";
    /** {@code GET}: audit log entries, newest first (C5). */
    public static final String ADMIN_AUDIT_PATH = "/api/admin/audit";
    /** {@code PUT}: transfer server ownership to another user (C5). */
    public static final String SERVER_OWNER_PATH = "/api/server/owner";

    /** Registration modes (C5, C9.2, D14). */
    public static final class RegistrationModes {
        public static final String OPEN = "open";
        public static final String APPROVAL = "approval";
        public static final String INVITE = "invite";
        public static final String CLOSED = "closed";

        private RegistrationModes() {
        }
    }

    /** Server setting keys stored in {@code server_settings} and reported in {@code locked} (C5). */
    public static final class SettingKeys {
        public static final String SERVER_NAME = "server-name";
        public static final String REGISTRATION = "registration";
        public static final String DEFAULT_ROLE = "default-role";
        public static final String MAX_UPLOAD_BYTES = "max-upload-bytes";

        private SettingKeys() {
        }
    }

    /** HTTP header that carries the session token: {@code Authorization: Bearer <token>}. */
    public static final String AUTHORIZATION_HEADER = "Authorization";
    public static final String BEARER_PREFIX = "Bearer ";

    /** Maximum length of a chat message text, in Java characters. */
    public static final int MAX_MESSAGE_LENGTH = 2000;

    /** Maximum length of a group title, in Java characters. */
    public static final int MAX_GROUP_TITLE_LENGTH = 64;

    /** How many messages a history request returns when it does not say, and at most. */
    public static final int DEFAULT_HISTORY_PAGE = 50;
    public static final int MAX_HISTORY_PAGE = 200;

    /** How many users a user search returns at most. */
    public static final int MAX_USERS_PAGE = 200;

    /** {@code GET}: messages of a chat, see docs/protocol.md for {@code before}, {@code after}, {@code limit}. */
    public static String chatMessagesPath(long chatId) {
        return CHATS_PATH + "/" + chatId + "/messages";
    }

    /** {@code POST}: marks the messages of a chat up to a message id as read. */
    public static String chatReadPath(long chatId) {
        return CHATS_PATH + "/" + chatId + "/read";
    }

    /** {@code POST}: adds a user to a group (its owner, or an owner or administrator of the server). */
    public static String chatMembersPath(long chatId) {
        return CHATS_PATH + "/" + chatId + "/members";
    }

    /**
     * {@code PUT}: changes the role of a user (the owner or an administrator of the server, see
     * {@link Roles#canAssign}).
     *
     * @param username a registered name (letters, digits, '.', '_', '-'): needs no encoding
     */
    public static String userRolePath(String username) {
        return USERS_PATH + "/" + username + "/role";
    }

    public static final int MAX_BOARD_TITLE_LENGTH = 64;
    public static final int MAX_CARD_TITLE_LENGTH = 200;
    public static final int MAX_CARD_DESCRIPTION_LENGTH = 4000;
    public static final int MAX_BOARDS = 20;
    public static final int MAX_COLUMNS = 20;
    public static final int MAX_CARDS = 1000;
    public static final int MAX_PATCH_CARDS = 200;

    public static final int MAX_SERVER_NAME_LENGTH = 64;
    public static final long DEFAULT_MAX_UPLOAD_BYTES = 10L * 1024L * 1024L;
    public static final long MIN_MAX_UPLOAD_BYTES = 64L * 1024L;
    public static final long MAX_MAX_UPLOAD_BYTES = 512L * 1024L * 1024L;
    public static final int DEFAULT_AUDIT_PAGE = 50;
    public static final int MAX_AUDIT_PAGE = 200;
    public static final int MAX_INVITE_USES = 1000;
    public static final int MAX_INVITE_HOURS = 720;

    private ProtocolConstants() {
    }
}
