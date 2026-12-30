package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.stream.Stream;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.ChatConnection;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.TransportTestSupport;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.UserSummary;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Updating a server keeps its data: a database written by the previous version (schema 1: one
 * room "general") is opened by the current version. Users can still log in, the old messages
 * are the history of the general chat, new chats work, and a copy of the database from before
 * the update exists. The user who registered first becomes the owner of the server.
 */
@Tag("integration")
class MigrationTest extends TransportTestSupport {

    @TempDir
    Path dataDir;

    final Transport transport = newTransport();

    @Test
    void versionFourGetsBoardsAndKeepsRetryIds() throws Exception {
        String url = "jdbc:sqlite:" + dataDir.resolve("joint.db");
        Flyway.configure().dataSource(url, null, null).target("4").load().migrate();
        try (Connection db = DriverManager.getConnection(url); Statement sql = db.createStatement()) {
            sql.execute("INSERT INTO users(id,username,password_hash,created_at,role) VALUES (1,'alice','hash',1000,'owner')");
            sql.execute("INSERT INTO messages(chat_id,author_id,body,created_at,client_id) VALUES(1,1,'old',1,'retry')");
        }
        try (var context = new SpringApplicationBuilder(JointServerApplication.class)
                .run("--server.port=0", "--joint.mdns-enabled=false", "--joint.beacon.enabled=false",
                        "--joint.data-dir=" + dataDir);
             Connection db = DriverManager.getConnection(url)) {
            assertThat(context.isRunning()).isTrue();
            assertThat(queryText(db, "SELECT client_id FROM messages")).isEqualTo("retry");
            assertThat(queryText(db, "SELECT COUNT(*) FROM boards")).isEqualTo("0");
            assertThat(queryText(db, "SELECT COUNT(*) FROM pragma_foreign_key_check")).isEqualTo("0");
        }
        try (var backups = Files.list(dataDir.resolve("backups"))) {
            assertThat(backups.map(p -> p.getFileName().toString())).singleElement().asString()
                    .startsWith("joint-schema-v4-");
        }
    }

    @Test
    void versionFiveGetsSettingsAuditInvitesAndJoinRequests() throws Exception {
        String url = "jdbc:sqlite:" + dataDir.resolve("joint.db");
        Flyway.configure().dataSource(url, null, null).target("5").load().migrate();
        try (Connection db = DriverManager.getConnection(url); Statement sql = db.createStatement()) {
            sql.execute("INSERT INTO users(id,username,password_hash,created_at,role) VALUES (1,'alice','hash',1000,'owner')");
            sql.execute("INSERT INTO boards(id,chat_id,title,template,version,created_by,created_at,updated_at) "
                    + "VALUES (1,1,'Sprint','kanban',1,1,1000,1000)");
        }
        try (var context = new SpringApplicationBuilder(JointServerApplication.class)
                .run("--server.port=0", "--joint.mdns-enabled=false", "--joint.beacon.enabled=false",
                        "--joint.data-dir=" + dataDir);
             Connection db = DriverManager.getConnection(url)) {
            assertThat(context.isRunning()).isTrue();
            assertThat(queryText(db, "SELECT title FROM boards WHERE id = 1")).isEqualTo("Sprint");
            assertThat(queryText(db, "SELECT COUNT(*) FROM server_settings")).isEqualTo("0");
            assertThat(queryText(db, "SELECT COUNT(*) FROM audit_log")).isEqualTo("0");
            assertThat(queryText(db, "SELECT COUNT(*) FROM invites")).isEqualTo("0");
            assertThat(queryText(db, "SELECT COUNT(*) FROM join_requests")).isEqualTo("0");
            assertThat(queryText(db, "SELECT COUNT(*) FROM pragma_foreign_key_check")).isEqualTo("0");
        }
        try (var backups = Files.list(dataDir.resolve("backups"))) {
            assertThat(backups.map(p -> p.getFileName().toString())).singleElement().asString()
                    .startsWith("joint-schema-v5-");
        }
    }


    @Test
    void databaseOfThePreviousVersionIsUpdatedWithoutLosingData() throws Exception {
        createVersion1Database();

        try (ConfigurableApplicationContext context = new SpringApplicationBuilder(JointServerApplication.class)
                .run("--server.port=0", "--joint.mdns-enabled=false", "--joint.beacon.enabled=false", "--joint.data-dir=" + dataDir)) {
            int port = ((WebServerApplicationContext) context).getWebServer().getPort();
            ServerAddress server = new ServerAddress("test", "localhost", port);

            // Old accounts still work, and both users are in the general chat with its old messages.
            JointApi alice = new JointApi(transport, server,
                    new AuthClient(transport, server).login("alice", "old-password").token());
            JointApi bob = new JointApi(transport, server,
                    new AuthClient(transport, server).login("Bob", "old-password").token());
            assertThat(alice.me().role()).as("the oldest account owns the server").isEqualTo(Roles.OWNER);
            assertThat(bob.me().role()).isEqualTo(Roles.MEMBER);
            List<ChatSummary> chats = alice.chats();
            assertThat(chats).hasSize(1);
            ChatSummary general = chats.get(0);
            assertThat(general.kind()).isEqualTo(ChatKinds.GENERAL);
            assertThat(general.title()).isEqualTo("general");
            assertThat(general.memberCount()).isEqualTo(2);
            assertThat(general.unreadCount()).as("old messages are not suddenly unread").isZero();
            assertThat(general.lastMessage().text()).isEqualTo("second, from bob");
            assertThat(alice.messages(general.id(), null, null, 50))
                    .extracting(message -> message.messageId() + " " + message.author() + ": " + message.text())
                    .containsExactly("1 alice: first, from alice", "2 Bob: second, from bob");

            // The updated server works on: new messages continue the old ids, new chats can be created.
            RecordingListener events = new RecordingListener();
            String token = new AuthClient(transport, server).login("alice", "old-password").token();
            try (ChatConnection connection = ChatConnection.open(transport, server, token, events)) {
                connection.sendMessage(general.id(), "written after the update");
                assertThat(events.nextMessage().messageId()).isEqualTo(3L);
            }
            assertThat(bob.chats().get(0).unreadCount()).isEqualTo(1);
            assertThat(bob.openDirect("alice").title()).isEqualTo("alice");
            String newcomer = new AuthClient(transport, server).register("carol", "new-password").token();
            assertThat(new JointApi(transport, server, newcomer).chats()).extracting(ChatSummary::kind)
                    .containsExactly(ChatKinds.GENERAL);
            assertThat(new JointApi(transport, server, newcomer).me().role()).isEqualTo(Roles.MEMBER);
        }

        // The copy made before the update is a complete version-1 database.
        Path backup;
        try (Stream<Path> files = Files.list(dataDir.resolve("backups"))) {
            List<Path> backups = files.toList();
            assertThat(backups).hasSize(1);
            backup = backups.get(0);
        }
        assertThat(backup.getFileName().toString()).startsWith("joint-schema-v1-").endsWith(".db");
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + backup)) {
            assertThat(queryText(connection, "SELECT COUNT(*) FROM messages")).isEqualTo("2");
            assertThat(queryText(connection, "SELECT name FROM rooms")).isEqualTo("general");
        }
    }

    @Test
    void databaseOfTheChatsVersionGetsRolesAndKeepsItsChats() throws Exception {
        // Schema 2 (chats, no roles), as the previous version left it: zed registered before amy.
        String url = "jdbc:sqlite:" + dataDir.resolve("joint.db");
        Flyway.configure().dataSource(url, null, null).locations("classpath:db/migration").target("2").load().migrate();
        String hash = new BCryptPasswordEncoder().encode("old-password");
        try (Connection connection = DriverManager.getConnection(url);
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO users (username, password_hash, created_at) VALUES "
                    + "('zed', '" + hash + "', 1000), ('amy', '" + hash + "', 2000)");
            statement.executeUpdate("INSERT INTO chat_members (chat_id, user_id, joined_at) "
                    + "SELECT c.id, u.id, u.created_at FROM chats c CROSS JOIN users u WHERE c.kind = 'general'");
            statement.executeUpdate("INSERT INTO chats (kind, title, owner_id, created_at) VALUES ('group', 'Old team', 2, 3000)");
            statement.executeUpdate("INSERT INTO chat_members (chat_id, user_id, joined_at) VALUES (2, 1, 3000), (2, 2, 3000)");
            statement.executeUpdate("INSERT INTO messages (chat_id, author_id, body, created_at) VALUES (2, 2, 'from the old version', 4000)");
        }

        try (ConfigurableApplicationContext context = new SpringApplicationBuilder(JointServerApplication.class)
                .run("--server.port=0", "--joint.mdns-enabled=false", "--joint.beacon.enabled=false", "--joint.data-dir=" + dataDir)) {
            int port = ((WebServerApplicationContext) context).getWebServer().getPort();
            ServerAddress server = new ServerAddress("test", "localhost", port);
            JointApi zed = new JointApi(transport, server,
                    new AuthClient(transport, server).login("zed", "old-password").token());
            JointApi amy = new JointApi(transport, server,
                    new AuthClient(transport, server).login("amy", "old-password").token());

            assertThat(zed.me()).as("the oldest account, not the first in the alphabet").isEqualTo(new UserSummary("zed", Roles.OWNER));
            assertThat(amy.me()).isEqualTo(new UserSummary("amy", Roles.MEMBER));
            assertThat(amy.users("")).containsExactly(new UserSummary("zed", Roles.OWNER));
            ChatSummary group = zed.chats().get(0);
            assertThat(group.title()).isEqualTo("Old team");
            assertThat(group.owner()).as("owning a group is not the same as owning the server").isEqualTo("amy");
            assertThat(zed.messages(group.id(), null, null, 50)).extracting(message -> message.text())
                    .containsExactly("from the old version");
        }

        try (Stream<Path> files = Files.list(dataDir.resolve("backups"))) {
            assertThat(files.map(file -> file.getFileName().toString()).toList())
                    .singleElement().asString().startsWith("joint-schema-v2-");
        }
    }

    @Test
    void versionThreeKeepsMessagesAndStartsTrackingRetryIds() throws Exception {
        String url = "jdbc:sqlite:" + dataDir.resolve("joint.db");
        Flyway.configure().dataSource(url, null, null).locations("classpath:db/migration").target("3").load().migrate();
        String hash = new BCryptPasswordEncoder().encode("old-password");
        try (Connection connection = DriverManager.getConnection(url);
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO users (id, username, password_hash, created_at, role) VALUES "
                    + "(1, 'alice', '" + hash + "', 1000, 'owner')");
            statement.executeUpdate("INSERT INTO chat_members (chat_id, user_id, joined_at) VALUES (1, 1, 1000)");
            statement.executeUpdate("INSERT INTO messages (id, chat_id, author_id, body, created_at) "
                    + "VALUES (42, 1, 1, 'from version three', 2000)");
        }

        try (ConfigurableApplicationContext context = new SpringApplicationBuilder(JointServerApplication.class)
                .run("--server.port=0", "--joint.mdns-enabled=false", "--joint.beacon.enabled=false", "--joint.data-dir=" + dataDir)) {
            int port = ((WebServerApplicationContext) context).getWebServer().getPort();
            ServerAddress server = new ServerAddress("test", "localhost", port);
            String token = new AuthClient(transport, server).login("alice", "old-password").token();
            List<ChatMessagePayload> history =
                    new JointApi(transport, server, token).messages(1, null, null, 50);
            assertThat(history).singleElement().satisfies(message -> {
                assertThat(message.messageId()).isEqualTo(42L);
                assertThat(message.text()).isEqualTo("from version three");
            });
            RecordingListener events = new RecordingListener();
            try (ChatConnection chat = ChatConnection.open(transport, server, token, events)) {
                chat.sendMessage(1, "first after migration", "new-client-id");
                assertThat(events.nextMessage().messageId()).isEqualTo(43L);
                assertThat(events.nextAck().ref()).isEqualTo("new-client-id");
            }
        }

        try (Connection connection = DriverManager.getConnection(url)) {
            assertThat(queryText(connection, "SELECT client_id FROM messages WHERE id = 42")).isNull();
            assertThat(queryText(connection, "SELECT client_id FROM messages WHERE id = 43")).isEqualTo("new-client-id");
        }
        try (Stream<Path> files = Files.list(dataDir.resolve("backups"))) {
            List<Path> backups = files.toList();
            assertThat(backups).hasSize(1);
            Path backup = backups.get(0);
            assertThat(backup.getFileName().toString()).startsWith("joint-schema-v3-");
            try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + backup)) {
                assertThat(queryText(connection, "SELECT body FROM messages WHERE id = 42")).isEqualTo("from version three");
                assertThat(queryText(connection, "SELECT COUNT(*) FROM pragma_table_info('messages') WHERE name = 'client_id'"))
                        .isEqualTo("0");
            }
        }
    }

    private static String queryText(Connection connection, String sql) throws Exception {
        try (Statement statement = connection.createStatement(); ResultSet rows = statement.executeQuery(sql)) {
            assertThat(rows.next()).isTrue();
            return rows.getString(1);
        }
    }

    @Test
    void newDatabaseNeedsNoBackupAndStartsAtTheCurrentSchema() throws Exception {
        try (ConfigurableApplicationContext context = new SpringApplicationBuilder(JointServerApplication.class)
                .run("--server.port=0", "--joint.mdns-enabled=false", "--joint.beacon.enabled=false", "--joint.data-dir=" + dataDir)) {
            assertThat(context.isRunning()).isTrue();
        }
        assertThat(dataDir.resolve("joint.db")).exists();
        assertThat(dataDir.resolve("backups")).doesNotExist();
    }

    /** What the previous server version left behind: schema version 1 with two users and two messages. */
    private void createVersion1Database() throws Exception {
        String url = "jdbc:sqlite:" + dataDir.resolve("joint.db");
        Flyway.configure().dataSource(url, null, null).locations("classpath:db/migration").target("1").load().migrate();
        String hash = new BCryptPasswordEncoder().encode("old-password");
        try (Connection connection = DriverManager.getConnection(url);
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO users (username, password_hash, created_at) VALUES "
                    + "('alice', '" + hash + "', 1000), ('Bob', '" + hash + "', 2000)");
            statement.executeUpdate("INSERT INTO messages (room_id, author_id, body, created_at) VALUES "
                    + "(1, 1, 'first, from alice', 3000), (1, 2, 'second, from bob', 4000)");
        }
    }
}
