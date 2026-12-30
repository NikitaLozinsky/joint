package org.milk13.joint.client.jvm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.ProbeResult;
import org.milk13.joint.client.core.ProbeResult.Decision;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.ServerTrustCheck.Evaluation;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.ServerInfo;

class ServerTrustCheckTest {

    private static final String PIN_A = "a".repeat(64);
    private static final String PIN_B = "b".repeat(64);
    private static final ServerInfo INFO = new ServerInfo("Team", ProtocolConstants.PROTOCOL_VERSION, "open", List.of());

    @TempDir
    Path configDir;

    @Test
    void evaluationFlagsAndAcceptFollowC6Rules() {
        ClientStore store = new ClientStore(configDir);
        ServerAddress https = new ServerAddress("Team", "localhost", 8443, ServerAddress.HTTPS);
        ServerAddress http = new ServerAddress("Team", "localhost", 8443, ServerAddress.HTTP);

        // First TLS connection requires prompt and saves pin on accept.
        ProbeResult firstTls = new ProbeResult(true, ServerAddress.HTTPS, PIN_A,
                Instant.now().plusSeconds(3600), INFO, null);
        Evaluation confirm = new Evaluation(https, firstTls, Decision.CONFIRM_CERTIFICATE, null, false, false);
        assertThat(confirm.requiresPrompt()).isTrue();
        assertThat(confirm.blocked()).isFalse();
        ServerTrustCheck.accept(store, confirm);
        assertThat(store.fingerprintFor(https.httpUri("/"))).isEqualTo(PIN_A);
        // Bare host:port (parsed as http) must still find the saved HTTPS pin by authority.
        assertThat(ServerTrustCheck.savedFingerprint(store, ServerAddress.parse("localhost:8443"))).isEqualTo(PIN_A);

        // Trusted non-expired cert needs no prompt; expired trusted cert still requires prompt with UTC date.
        Evaluation trusted = new Evaluation(https, firstTls, Decision.TRUSTED, PIN_A, false, false);
        assertThat(trusted.requiresPrompt()).isFalse();

        ProbeResult expiredProbe = new ProbeResult(true, ServerAddress.HTTPS, PIN_A,
                Instant.parse("2025-01-15T12:00:00Z"), INFO, null);
        Evaluation expiredTrusted = new Evaluation(https, expiredProbe, Decision.TRUSTED, PIN_A, true, false);
        assertThat(expiredTrusted.requiresPrompt()).isTrue();
        assertThat(expiredTrusted.expiredDateUtc()).isEqualTo("2025-01-15");

        // Certificate change updates pin only when explicitly accepted.
        ProbeResult changedProbe = new ProbeResult(true, ServerAddress.HTTPS, PIN_B,
                Instant.now().plusSeconds(3600), INFO, null);
        Evaluation changed = new Evaluation(https, changedProbe, Decision.CERTIFICATE_CHANGED, PIN_A, false, false);
        assertThat(changed.requiresPrompt()).isTrue();
        assertThat(changed.blocked()).isFalse();
        ServerTrustCheck.accept(store, changed);
        assertThat(store.fingerprintFor(https.httpUri("/"))).isEqualTo(PIN_B);

        // TLS downgrade is blocked and cannot be accepted.
        ProbeResult httpProbe = new ProbeResult(true, ServerAddress.HTTP, null, null, INFO, null);
        Evaluation downgrade = new Evaluation(http, httpProbe, Decision.DOWNGRADE, PIN_B, false, false);
        assertThat(downgrade.requiresPrompt()).isTrue();
        assertThat(downgrade.blocked()).isTrue();
        assertThatThrownBy(() -> ServerTrustCheck.accept(store, downgrade))
                .isInstanceOf(IllegalStateException.class);
        assertThat(store.fingerprintFor(https.httpUri("/"))).isEqualTo(PIN_B);

        // Fresh HTTP server requires explicit confirmation and stores no TLS pin.
        ServerAddress freshHttp = new ServerAddress("Dev", "127.0.0.1", 8080, ServerAddress.HTTP);
        Evaluation confirmHttp = new Evaluation(freshHttp, httpProbe, Decision.CONFIRM_HTTP, null, false, false);
        assertThat(confirmHttp.requiresPrompt()).isTrue();
        ServerTrustCheck.accept(store, confirmHttp);
        assertThat(store.fingerprintFor(freshHttp.httpUri("/"))).isNull();
        assertThat(ServerTrustCheck.findSaved(store, freshHttp)).isPresent();
    }
}
