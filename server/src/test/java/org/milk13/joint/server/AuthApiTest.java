package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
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
