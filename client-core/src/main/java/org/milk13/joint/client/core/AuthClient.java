package org.milk13.joint.client.core;

import java.io.IOException;
import java.time.Duration;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.protocol.JsonCodec;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.ProtocolException;
import org.milk13.joint.protocol.api.ApiError;
import org.milk13.joint.protocol.api.AuthRequest;
import org.milk13.joint.protocol.api.AuthResponse;

/** Registration and login over REST. Returns the session token needed for {@link ChatConnection}. */
public final class AuthClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final Transport transport;
    private final ServerAddress server;
    private final JsonCodec codec = new JsonCodec();

    public AuthClient(Transport transport, ServerAddress server) {
        this.transport = transport;
        this.server = server;
    }

    /** Creates an account and logs in. */
    public AuthResponse register(String username, String password)
            throws ApiException, IOException, InterruptedException {
        return register(username, password, null);
    }

    /** Creates an account (optionally with an invitation code) and logs in. */
    public AuthResponse register(String username, String password, String invite)
            throws ApiException, IOException, InterruptedException {
        String code = invite == null || invite.trim().isEmpty() ? null : invite.trim();
        return post(ProtocolConstants.REGISTER_PATH, new AuthRequest(username, password, code));
    }

    public AuthResponse login(String username, String password)
            throws ApiException, IOException, InterruptedException {
        return post(ProtocolConstants.LOGIN_PATH, new AuthRequest(username, password));
    }

    private AuthResponse post(String path, AuthRequest body) throws ApiException, IOException, InterruptedException {
        Transport.HttpResult response = transport.postJson(server.httpUri(path), codec.toJson(body), TIMEOUT);
        try {
            if (response.statusCode() / 100 == 2) {
                return codec.fromJson(response.body(), AuthResponse.class);
            }
            ApiError error = codec.fromJson(response.body(), ApiError.class);
            throw new ApiException(error.code(), error.message());
        } catch (ProtocolException e) {
            // Not a Joint server, or an unexpected error page.
            throw new ApiException("http_" + response.statusCode(),
                    "Unexpected response from " + server + " (HTTP " + response.statusCode() + ")");
        }
    }
}
