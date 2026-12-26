package org.milk13.joint.client.jvm;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.milk13.joint.client.okhttp.OkHttpTransport;

/** Owns the transports created by one test, including temporary and failed TLS connections. */
public abstract class TransportTestSupport {
    private final List<OkHttpTransport> transports = new ArrayList<>();

    protected final OkHttpTransport newTransport() {
        var transport = ClientTransports.create();
        transports.add(transport);
        return transport;
    }

    protected final OkHttpTransport newFastHeartbeatTransport() {
        var transport = new OkHttpTransport(Duration.ofMillis(200));
        transports.add(transport);
        return transport;
    }

    @AfterEach
    public final void closeTestTransports() {
        transports.forEach(OkHttpTransport::close);
    }
}
