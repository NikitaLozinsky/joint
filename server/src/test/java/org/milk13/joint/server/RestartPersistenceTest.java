package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.ChatConnection;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.TransportTestSupport;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.protocol.api.*;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

/** Users and messages are still there after the server is stopped and started again. */
@Tag("integration")
class RestartPersistenceTest extends TransportTestSupport {

    @TempDir
    Path dataDir;

    final Transport transport = newTransport();

    @Test
    void boardOrderSurvivesRestart() throws Exception {
        Board snapshot;
        try (var first = startServer()) {
            var user = TestUser.owner(transport, addressOf(first));
            var board = BoardApiTest.post(user, "boards", new CreateBoardRequest(user.generalChat(), "Plan", "kanban", null));
            String path = "boards/" + board.boardId() + "/cards";
            long column = board.columns().getFirst().id();
            long a = BoardApiTest.post(user, path, new CreateCardRequest(column, "A", "", null)).cards().getFirst().id();
            long b = BoardApiTest.post(user, path, new CreateCardRequest(column, "B", "", null)).cards().getFirst().id();
            BoardApiTest.post(user, "cards/" + b + "/move", new MoveCardRequest(column, a));
            snapshot = BoardApiTest.get(user, board.boardId());
            assertThat(snapshot.cards()).extracting(Card::title).containsExactly("B", "A");
        }
        try (var second = startServer()) {
            var user = TestUser.owner(transport, addressOf(second));
            assertThat(BoardApiTest.get(user, snapshot.summary().id())).isEqualTo(snapshot);
        }
    }

    @Test
    void messagesAndUsersSurviveRestart() throws Exception {
        try (ConfigurableApplicationContext first = startServer()) {
            ServerAddress server = addressOf(first);
            TestUser alice = TestUser.register(transport, server, "alice");
            RecordingListener events = new RecordingListener();
            try (ChatConnection chat = alice.connect(events)) {
                chat.sendMessage(alice.generalChat(), "Written before the restart");
                events.nextAck();
            }
        }

        try (ConfigurableApplicationContext second = startServer()) {
            ServerAddress server = addressOf(second);
            // The user still exists ...
            String token = new AuthClient(transport, server).login("alice", TestUser.PASSWORD).token();
            JointApi api = new JointApi(transport, server, token);
            // ... is still in the general chat, and the message is in its history.
            long general = api.chats().get(0).id();
            assertThat(api.messages(general, null, null, 50)).extracting(ChatMessagePayload::text)
                    .containsExactly("Written before the restart");
        }
    }

    private ConfigurableApplicationContext startServer() {
        return new SpringApplicationBuilder(JointServerApplication.class)
                .run("--server.port=0", "--joint.mdns-enabled=false", "--joint.beacon.enabled=false", "--joint.data-dir=" + dataDir);
    }

    private static ServerAddress addressOf(ConfigurableApplicationContext context) {
        int port = ((WebServerApplicationContext) context).getWebServer().getPort();
        return new ServerAddress("test", "localhost", port);
    }
}
