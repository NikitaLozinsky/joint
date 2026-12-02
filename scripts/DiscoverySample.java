package org.milk13.joint.client.core;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.milk13.joint.protocol.JsonCodec;

/** Records first appearance per method using the real streaming discovery API, without logging in. */
public final class DiscoverySample {
    public static void main(String[] args) throws Exception {
        if (args.length < 4 || args.length > 5) throw new IllegalArgumentException("serverId host beaconPort timeoutSeconds [url]");
        String id = args[0], host = args[1];
        int port = Integer.parseInt(args[2]);
        long start = System.nanoTime();
        Map<String, Long> first = new LinkedHashMap<>();
        var result = new ServerDiscovery(new BeaconSearch(port, socket -> { })).search(
                Duration.ofSeconds(Long.parseLong(args[3])), true, true, progress -> {
                    synchronized (first) {
                        for (var server : progress.servers()) {
                            if (id.equals(server.serverId()) && host.equals(server.address().host())) {
                                for (String method : server.foundBy()) {
                                    first.putIfAbsent(method, (System.nanoTime() - start) / 1_000_000);
                                }
                            }
                        }
                    }
                });
        Map<String, Object> output = new LinkedHashMap<>();
        output.put("serverId", id);
        output.put("expectedHost", host);
        output.put("first_ms", first);
        output.put("elapsed_ms", (System.nanoTime() - start) / 1_000_000);
        output.put("stages", result.stages());
        output.put("interfaces", result.interfaces());
        // An explicit address is tested separately from invitations, which are not implemented yet.
        try (var client = HttpClient.newBuilder().proxy(new java.net.ProxySelector() {
            public java.util.List<java.net.Proxy> select(URI uri) { return java.util.List.of(java.net.Proxy.NO_PROXY); }
            public void connectFailed(URI uri, java.net.SocketAddress address, java.io.IOException error) { }
        }).connectTimeout(Duration.ofSeconds(2)).build()) {
            var response = client.send(HttpRequest.newBuilder(URI.create((args.length == 5 ? args[4] : "http://" + host + ":27346") + "/api/server"))
                    .timeout(Duration.ofSeconds(3)).build(), HttpResponse.BodyHandlers.ofString());
            var info = new JsonCodec().fromJson(response.body(), org.milk13.joint.protocol.api.ServerInfo.class);
            output.put("manual_address", response.statusCode() == 200 && id.equals(info.serverId()) ? "PASS" : "FAIL");
        } catch (Exception e) { output.put("manual_address", "FAIL: " + e.getClass().getSimpleName()); }
        output.put("invitation", "SKIP: card 17.4 is not implemented");
        System.out.println(new JsonCodec().toJson(output));
    }
}
