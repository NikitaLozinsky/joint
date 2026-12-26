package org.milk13.joint.server.discovery;

import java.io.IOException;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.jmdns.JmDNS;
import javax.jmdns.ServiceInfo;
import javax.jmdns.impl.ServiceInfoImpl;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.server.config.JointProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.boot.web.server.context.WebServerInitializedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

/**
 * Advertises the server in the local network via mDNS (DNS-SD service type {@code _joint._tcp}),
 * so that clients can find it without typing an address.
 *
 * <p>One JmDNS instance is started per local IPv4 address, because a machine can be in several
 * networks at once (for example Ethernet and Wi-Fi). Advertising starts when the web server is
 * running, because only then the real port is known.
 */
@Component
public class MdnsAdvertiser implements ApplicationListener<WebServerInitializedEvent>, DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(MdnsAdvertiser.class);

    private final JointProperties properties;
    private final ServerIdentity identity;
    private final TlsAdvertisement tls;
    /** Guarded by {@code this}. */
    private final List<JmDNS> instances = new ArrayList<>();

    public MdnsAdvertiser(JointProperties properties, ServerIdentity identity, TlsAdvertisement tls) {
        this.properties = properties;
        this.identity = identity;
        this.tls = tls;
    }

    @Override
    public synchronized void onApplicationEvent(WebServerInitializedEvent event) {
        if (!properties.mdnsEnabled()) {
            log.info("mDNS advertising is disabled (joint.mdns-enabled=false)");
            return;
        }
        int port = event.getWebServer().getPort();

        List<InetAddress> addresses;
        try {
            addresses = LanAddresses.find();
        } catch (IOException e) {
            log.warn("Cannot list network interfaces, mDNS advertising is off: {}", e.toString());
            return;
        }
        if (addresses.isEmpty()) {
            log.warn("No network interface with multicast found; clients must enter the address manually");
        }
        for (InetAddress address : addresses) {
            try {
                // Passing a host name avoids a reverse DNS lookup, which can hang in networks without DNS.
                JmDNS jmdns = JmDNS.create(address, hostName());
                ServiceInfo info = serviceInfo(port);
                jmdns.registerService(info);
                instances.add(jmdns);
                log.info("Advertising '{}' via mDNS ({}) on {}:{}", properties.serverName(),
                        ProtocolConstants.MDNS_SERVICE_TYPE, address.getHostAddress(), port);
                logWhenAnnounced(info, address, port);
            } catch (IOException e) {
                log.warn("Cannot advertise via mDNS on {}: {}", address.getHostAddress(), e.toString());
            }
        }
    }

    /**
     * registerService returns at once, but JmDNS first probes the network and only announces
     * the service about 4-5 s later (measured); clients searching earlier find nothing. This logs
     * when the announcement has been sent ("joint-server start" waits for this line). It does
     * not prove that clients receive it: a packet filter on this computer or in the network
     * can still drop it (on one developer machine nothing arrived although this line appeared).
     * The wait method is on JmDNS's implementation class, which ServiceInfo.create returns.
     */
    private void logWhenAnnounced(ServiceInfo info, InetAddress address, int port) {
        if (!(info instanceof ServiceInfoImpl impl)) {
            return;
        }
        long start = System.nanoTime();
        Thread.ofVirtual().name("mdns-announce-wait").start(() -> {
            if (impl.waitForAnnounced(30_000)) {
                log.info("mDNS announcement of '{}' sent on {}:{} (after {} ms); whether clients receive it depends "
                        + "on the network, see 'joint-tui --discover'", properties.serverName(),
                        address.getHostAddress(), port, (System.nanoTime() - start) / 1_000_000);
            } else {
                log.warn("mDNS announcement on {} did not complete within 30 s", address.getHostAddress());
            }
        });
    }

    /** Sends "goodbye" announcements so that clients drop the server from their lists at once. */
    @Override
    public synchronized void destroy() {
        for (JmDNS jmdns : instances) {
            try {
                jmdns.unregisterAllServices();
                jmdns.close();
            } catch (IOException e) {
                log.debug("Error while stopping mDNS", e);
            }
        }
        instances.clear();
    }

    private ServiceInfo serviceInfo(int port) {
        Map<String, String> txt = new java.util.HashMap<>(Map.of(
                ProtocolConstants.TXT_PROTOCOL_VERSION, String.valueOf(ProtocolConstants.PROTOCOL_VERSION),
                ProtocolConstants.TXT_WEBSOCKET_PATH, ProtocolConstants.WEBSOCKET_PATH,
                "id", identity.id(), "tls", tls.enabled() ? "1" : "0", "reg", "open"));
        if (tls.enabled()) txt.put("fp", tls.fingerprint());
        // weight and priority (0, 0) only matter when several servers offer the same service.
        return ServiceInfo.create(ProtocolConstants.MDNS_SERVICE_TYPE, properties.serverName(), port, 0, 0, txt);
    }

    /** mDNS host name derived from the server name, for example "Joint Server" -> "joint-server". */
    private String hostName() {
        String name = properties.serverName().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        return name.isEmpty() ? "joint-server" : name;
    }
}
