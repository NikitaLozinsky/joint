package org.milk13.joint.server.discovery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManagerFactory;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.protocol.Fingerprints;
import org.milk13.joint.server.JointServerApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

@Tag("integration")
class AutomaticTlsIntegrationTest {
    @TempDir Path data;

    @Test void presentsAndAdvertisesTheSameIdentityAcrossRestarts() throws Exception {
        String[] args = {"--joint.data-dir=" + data, "--server.port=0", "--server.address=127.0.0.1",
                "--joint.tls.enabled=true", "--joint.mdns-enabled=false", "--joint.beacon.enabled=false"};
        var file = data.resolve("tls/joint.p12");
        String first = null;
        for (int i = 0; i < 2; i++) {
            try (var app = new SpringApplicationBuilder(JointServerApplication.class).run(args)) {
                int port = ((WebServerApplicationContext) app).getWebServer().getPort();
                var keys = KeyStore.getInstance(file.toFile(), Files.readString(data.resolve("tls/joint.pass")).toCharArray());
                var trust = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
                trust.init(keys);
                SSLContext tls = SSLContext.getInstance("TLS");
                tls.init(null, trust.getTrustManagers(), null);
                try (var socket = (SSLSocket) tls.getSocketFactory().createSocket("127.0.0.1", port)) {
                    socket.setSoTimeout(5000);
                    socket.startHandshake();
                    var full = Fingerprints.sha256(socket.getSession().getPeerCertificates()[0]);
                    if (first == null) first = full;
                    assertThat(full).isEqualTo(first);
                    javax.jmdns.ServiceInfo mdns = ReflectionTestUtils.invokeMethod(
                            app.getBean(MdnsAdvertiser.class), "serviceInfo", port);
                    assertThat(mdns.getPropertyString("tls")).isEqualTo("1");
                    assertThat(mdns.getPropertyString("fp")).isEqualTo(Fingerprints.compact(first));
                    assertThat(app.getBean(TlsAdvertisement.class).description())
                            .contains(first, Fingerprints.display(first));
                }
            }
        }
        Files.writeString(file, "broken");
        assertThatThrownBy(() -> new SpringApplicationBuilder(JointServerApplication.class).run(args).close())
                .isInstanceOf(RuntimeException.class);
        assertThat(Files.readString(file)).isEqualTo("broken");
    }
}
