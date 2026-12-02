package org.milk13.joint.client.jvm;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.milk13.joint.client.core.DiscoveredServer;
import org.milk13.joint.client.core.DiscoverySearch;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.ServerDiscovery;
import org.milk13.joint.protocol.ProtocolConstants;

/** Both real UI implementations use this fixture to prove streaming, options and cancellation. */
public final class ControlledDiscovery implements DiscoverySearch {
    public record Call(boolean subnetScan, boolean thorough, Consumer<ServerDiscovery.Result> progress,
                       CompletableFuture<ServerDiscovery.Result> finished, CountDownLatch cancelled) {
        public void publish(DiscoveredServer... servers) { progress.accept(report(servers)); }
        public void finish(DiscoveredServer... servers) { finished.complete(report(servers)); }
    }
    private final BlockingQueue<Call> calls = new LinkedBlockingQueue<>();

    @Override public ServerDiscovery.Result search(Duration timeout, boolean subnetScan, boolean thorough,
                                                   Consumer<ServerDiscovery.Result> progress)
            throws IOException, InterruptedException {
        Call call = new Call(subnetScan, thorough, progress, new CompletableFuture<>(), new CountDownLatch(1));
        calls.add(call);
        try { return call.finished().get(); }
        catch (InterruptedException e) { call.cancelled().countDown(); throw e; }
        catch (ExecutionException e) { throw new IOException(e.getCause()); }
    }

    public Call next() throws InterruptedException {
        Call call = calls.poll(10, TimeUnit.SECONDS);
        if (call == null) throw new IllegalStateException("UI did not start discovery");
        return call;
    }

    public static DiscoveredServer server(String name, String host, boolean tls, String registration) {
        return new DiscoveredServer(new ServerAddress(name, host, ProtocolConstants.DEFAULT_PORT, tls ? "https" : "http"),
                UUID.nameUUIDFromBytes(host.getBytes(StandardCharsets.UTF_8)).toString(), name, tls,
                null, registration, Set.of("probe"));
    }

    public static ServerDiscovery.Result report(DiscoveredServer... servers) {
        return new ServerDiscovery.Result(List.of(servers), List.of(new ServerDiscovery.InterfaceReport(
                "test", "10.77.0.99", List.of(), List.of(), null)), List.of(), List.of());
    }
}
