package org.milk13.joint.server;

import java.io.IOException;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.ChatConnection;
import org.milk13.joint.client.core.ChatListener;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.Roles;

/** A user registered for a test, with the session token and the REST client that uses it. */
record TestUser(String name, String token, JointApi api, Transport transport, ServerAddress server) {

    static final String PASSWORD = "password-1";
    static final String OWNER_NAME = "root";

    static TestUser register(Transport transport, ServerAddress server, String name)
            throws ApiException, IOException, InterruptedException {
        String token = new AuthClient(transport, server).register(name, PASSWORD).token();
        return new TestUser(name, token, new JointApi(transport, server, token), transport, server);
    }

    /**
     * The owner of the test server: the first user to register. A test class whose users must
     * be plain members (or that needs the owner) calls this before it registers anyone else;
     * on later calls the owner logs in again.
     */
    static TestUser owner(Transport transport, ServerAddress server)
            throws ApiException, IOException, InterruptedException {
        AuthClient auth = new AuthClient(transport, server);
        String token;
        try {
            token = auth.register(OWNER_NAME, PASSWORD).token();
        } catch (ApiException e) {
            if (!ErrorCodes.USERNAME_TAKEN.equals(e.code())) {
                throw e;
            }
            token = auth.login(OWNER_NAME, PASSWORD).token();
        }
        TestUser owner = new TestUser(OWNER_NAME, token, new JointApi(transport, server, token), transport, server);
        if (!Roles.OWNER.equals(owner.api().me().role())) {
            throw new IllegalStateException("Another user registered on this test server before " + OWNER_NAME);
        }
        return owner;
    }

    /** The id of the chat that every user is a member of. */
    long generalChat() throws ApiException, IOException, InterruptedException {
        return api.chats().stream().filter(chat -> ChatKinds.GENERAL.equals(chat.kind())).findFirst().orElseThrow().id();
    }

    /** Opens the WebSocket connection of this user. */
    ChatConnection connect(ChatListener listener) throws ApiException, IOException, InterruptedException {
        return ChatConnection.open(transport, server, token, listener);
    }
}
