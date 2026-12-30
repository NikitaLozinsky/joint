package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.TransportTestSupport;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.JsonCodec;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.ApiError;
import org.milk13.joint.protocol.api.AuthRequest;
import org.milk13.joint.protocol.api.AuthResponse;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Registration and login through the real HTTP endpoints, using the client library. */
@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"joint.mdns-enabled=false", "joint.beacon.enabled=false"})
// Close the server after this class, so that the SQLite files can be deleted (needed on Windows).
@DirtiesContext
class AuthApiTest extends TransportTestSupport {

    @TempDir
    static Path dataDir;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("joint.data-dir", dataDir::toString);
    }

    @LocalServerPort
    int port;

    @Autowired
    JdbcClient jdbc;

    final Transport transport = newTransport();

    AuthClient client;

    @BeforeEach
    void createClient() {
        client = new AuthClient(transport, new ServerAddress("test", "localhost", port));
    }

    @Test
    void registerReturnsTokenAndStoresBcryptHash() throws Exception {
        AuthResponse response = client.register("alice", "correct horse");

        assertThat(response.username()).isEqualTo("alice");
        assertThat(response.token()).hasSize(43); // 32 random bytes, Base64url without padding
        assertThat(response.expiresAt()).isAfter(Instant.now().plus(Duration.ofDays(29)));

        String hash = jdbc.sql("SELECT password_hash FROM users WHERE username = 'alice'").query(String.class).single();
        assertThat(hash).startsWith("$2a$10$").doesNotContain("correct horse");
        String tokenHash = jdbc.sql("SELECT token_hash FROM auth_tokens").query(String.class).list().get(0);
        assertThat(tokenHash).isNotEqualTo(response.token()).hasSize(64); // SHA-256 as hex
    }

    @Test
    void loginIgnoresUsernameCaseAndReturnsStoredName() throws Exception {
        client.register("Bob", "password-1");

        AuthResponse response = client.login("bob", "password-1");

        assertThat(response.username()).isEqualTo("Bob");
        assertThat(response.token()).isNotBlank();
    }

    @Test
    void loginLimitCountsSuccessfulLoginsAndIssuesNoExtraToken() throws Exception {
        client.register("limited", TestUser.PASSWORD);
        for (int i = 0; i < 10; i++) {
            client.login("limited", TestUser.PASSWORD);
        }

        assertThatThrownBy(() -> client.login("LIMITED", TestUser.PASSWORD))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.code()).isEqualTo(ErrorCodes.RATE_LIMITED));
        assertThat(jdbc.sql("""
                SELECT count(*) FROM auth_tokens t JOIN users u ON u.id = t.user_id
                WHERE u.username = 'limited'
                """).query(Integer.class).single()).isEqualTo(11); // registration plus ten logins
    }

    @Test
    void chunkedRegistrationChecksBytesAfterJsonBeforeCreatingAccount() throws Exception {
        // Transport always sets the length. A streaming HTTP/1.1 publisher uses chunked encoding.
        try (var http = HttpClient.newBuilder().proxy(HttpClient.Builder.NO_PROXY)
                .version(HttpClient.Version.HTTP_1_1).build()) {
            var refused = registerChunked(http, 65537);
            assertThat(refused.statusCode()).isEqualTo(413);
            assertThat(new JsonCodec().fromJson(refused.body(), ApiError.class).code()).isEqualTo(ErrorCodes.TOO_LARGE);

            // The same name must still be available after the refusal.
            assertThat(registerChunked(http, 65536).statusCode()).isEqualTo(201);
        }
    }

    private HttpResponse<String> registerChunked(HttpClient http, int size) throws Exception {
        String json = new JsonCodec().toJson(new AuthRequest("chunked", TestUser.PASSWORD));
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        byte[] padding = " ".repeat(size - bytes.length).getBytes(StandardCharsets.UTF_8);
        var body = HttpRequest.BodyPublishers.ofByteArrays(List.of(bytes, padding));
        assertThat(body.contentLength()).isEqualTo(-1);
        var server = new ServerAddress("test", "localhost", port);
        var request = HttpRequest.newBuilder(server.httpUri(ProtocolConstants.REGISTER_PATH))
                .timeout(Duration.ofSeconds(10)).header("Content-Type", "application/json").POST(body).build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void rejectsDuplicateUsernameIgnoringCase() throws Exception {
        client.register("carol", "password-1");

        assertThatThrownBy(() -> client.register("CAROL", "password-2"))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.code()).isEqualTo(ErrorCodes.USERNAME_TAKEN));
    }

    @Test
    void rejectsWrongPasswordAndUnknownUserWithTheSameError() throws Exception {
        client.register("dave", "password-1");

        assertThatThrownBy(() -> client.login("dave", "wrong-password"))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.code()).isEqualTo(ErrorCodes.UNAUTHORIZED));
        assertThatThrownBy(() -> client.login("nobody", "password-1"))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.code()).isEqualTo(ErrorCodes.UNAUTHORIZED));
    }

    @Test
    void validatesUsernameAndPassword() {
        assertThatThrownBy(() -> client.register("x", "password-1"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCodes.BAD_REQUEST));
        assertThatThrownBy(() -> client.register("has space", "password-1"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCodes.BAD_REQUEST));
        assertThatThrownBy(() -> client.register("erin", "short"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCodes.BAD_REQUEST));
        assertThatThrownBy(() -> client.register("erin", "ж".repeat(40))) // 80 bytes in UTF-8
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCodes.BAD_REQUEST));
    }
}
