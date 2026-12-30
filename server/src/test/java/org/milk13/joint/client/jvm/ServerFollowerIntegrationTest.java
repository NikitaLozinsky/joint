package org.milk13.joint.client.jvm;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.BeaconSearch;
import org.milk13.joint.client.core.Disconnect;
import org.milk13.joint.client.core.DiscoveredServer;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.core.Messenger.State;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.okhttp.OkHttpTransport;
import org.milk13.joint.protocol.Fingerprints;
import org.milk13.joint.server.JointServerApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;

@Tag("integration")
class ServerFollowerIntegrationTest {
    @TempDir Path directory;
    private int port;

    static class Journal {
        final List<String> requests = new CopyOnWriteArrayList<>();

        @Bean Filter recordRequests() {
            return (request, response, chain) -> {
                var http = (HttpServletRequest) request;
                requests.add(http.getRequestURI() + " auth=" + (http.getHeader("Authorization") != null));
                chain.doFilter(request, response);
            };
        }
    }

    private ConfigurableApplicationContext start(Path data, boolean tls) throws Exception {
        try (var socket = new DatagramSocket(0)) { port = socket.getLocalPort(); }
        return new SpringApplicationBuilder(JointServerApplication.class, Journal.class).run("--server.port=0",
                "--server.address=127.0.0.1", "--joint.data-dir=" + data, "--joint.tls.enabled=" + tls,
                "--joint.mdns-enabled=false", "--joint.beacon.port=" + port);
    }

    private DiscoveredServer beacon(String id) throws Exception {
        var list = new BeaconSearch(port, socket -> { }).probe(InetAddress.getByName("127.0.0.1"),
                Duration.ofMillis(400), id);
        assertThat(list).hasSize(1);
        return list.getFirst();
    }

    @Test void ignoresImpostorAndCleartextThenRestoresTheSameSession() throws Exception {
        Path data = directory.resolve("team");
        var store = new ClientStore(directory.resolve("profiles"));
        var offers = new LinkedBlockingQueue<List<DiscoveredServer>>();
        var searches = new LinkedBlockingQueue<Integer>();
        var attempts = new AtomicInteger();
        var online = new LinkedBlockingQueue<State>();
        var problems = new CopyOnWriteArrayList<String>();
        try (var transport = ClientTransports.create(store)) {
            Messenger messenger;
            String id;
            String fp;
            ServerAddress old;
            try (var app = start(data, true)) {
                assertThat(app.isActive()).isTrue();
                var first = beacon(null);
                old = first.address();
                id = first.serverId();
                var pin = OkHttpTransport.probe(old.typed()).certSha256();
                fp = Fingerprints.compact(pin);
                assertThat(first.shortFingerprint()).isEqualTo(fp);
                store.confirmFingerprint(old, null, pin);
                var auth = new AuthClient(transport, old).register("traveller", "test-only-password");
                var profile = store.saveAccount(old, auth.username(), auth.token(), auth.expiresAt());
                store.saveSettings(store.settings().withSubnetScan(false));
                messenger = ServerFollower.messenger(store, transport, profile, new Messenger.Listener() {
                    @Override public void onStateChanged(State state, Disconnect problem) {
                        if (state == State.CONNECTING) attempts.incrementAndGet();
                        if (state == State.ONLINE) online.add(state);
                    }
                    @Override public void onProblem(String code, String message) { problems.add(code); }
                }, (expected, compact, sweep) -> {
                    searches.add(id.equals(expected) && fp.equals(compact) && !sweep ? attempts.get() : -1);
                    return offers.take();
                });
                messenger.setRetryDelaysMillis(100, 150, 500);
                messenger.start();
                assertThat(online.poll(10, TimeUnit.SECONDS)).isEqualTo(State.ONLINE);
                assertThat(store.lastAccount().orElseThrow().server().serverId()).isEqualTo(id);
            }
            try (messenger) {
                assertThat(searches.poll(10, TimeUnit.SECONDS)).isEqualTo(3);
                var before = store.lastAccount().orElseThrow();
                Path other = Files.createDirectory(directory.resolve("other"));
                Files.copy(data.resolve("server-id"), other.resolve("server-id"));
                try (var fake = start(other, true)) {
                    var wrong = beacon(id);
                    assertThat(wrong.shortFingerprint()).isNotEqualTo(fp);
                    var journal = fake.getBean(Journal.class);
                    OkHttpTransport.probe(wrong.address().typed());
                    assertThat(journal.requests).contains("/api/server auth=false");
                    journal.requests.clear();
                    var forged = new DiscoveredServer(wrong.address(), id, wrong.name(), true, fp, "open", wrong.foundBy());
                    offers.add(List.of(wrong, forged));
                    assertThat(searches.poll(10, TimeUnit.SECONDS)).isNotNull();
                    assertThat(journal.requests).isEmpty();
                    assertThat(store.lastAccount()).contains(before);
                    assertThat(messenger.server()).isEqualTo(old);
                }
                try (var plain = start(other, false)) {
                    var http = beacon(id);
                    assertThat(http.tls()).isFalse();
                    offers.add(List.of(http));
                    assertThat(searches.poll(10, TimeUnit.SECONDS)).isNotNull();
                    assertThat(plain.getBean(Journal.class).requests).isEmpty();
                    assertThat(store.lastAccount()).contains(before);
                }
                try (var moved = start(data, true)) {
                    var next = beacon(id);
                    assertThat(next.address().port()).isNotEqualTo(old.port());
                    offers.add(List.of(next));
                    assertThat(online.poll(10, TimeUnit.SECONDS)).isEqualTo(State.ONLINE);
                    assertThat(messenger.server().sameServer(next.address())).isTrue();
                    assertThat(messenger.chats()).isNotEmpty();
                    assertThat(moved.getBean(Journal.class).requests).anyMatch(line -> line.endsWith("auth=true"));
                    var after = new ClientStore(store.directory()).lastAccount().orElseThrow();
                    assertThat(after.address().sameServer(next.address())).isTrue();
                    assertThat(after.account()).isEqualTo(before.account());
                    assertThat(after.server().certSha256()).isEqualTo(before.server().certSha256());
                    assertThat(problems).isEmpty();
                    messenger.closeAndWait(3000);
                }
            }
        }
    }
}
