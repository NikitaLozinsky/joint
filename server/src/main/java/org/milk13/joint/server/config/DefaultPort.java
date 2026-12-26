package org.milk13.joint.server.config;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import org.milk13.joint.protocol.ProtocolConstants;
import org.slf4j.LoggerFactory;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

/** Only the default service port may move; the UDP beacon keeps its well-known port (D20). */
@Component
public final class DefaultPort implements WebServerFactoryCustomizer<TomcatServletWebServerFactory>, Ordered {
    @Override public int getOrder() { return Ordered.LOWEST_PRECEDENCE; }

    @Override public void customize(TomcatServletWebServerFactory factory) {
        if (factory.getPort() != ProtocolConstants.DEFAULT_PORT) return;
        int port = available(factory.getPort(), factory.getAddress());
        if (port != factory.getPort()) {
            LoggerFactory.getLogger(DefaultPort.class).warn("Default HTTP port is busy; using {} (UDP beacon unchanged)", port);
            factory.setPort(port);
        }
    }

    static int available(int first, java.net.InetAddress address) {
        for (int port = first; port < first + 10; port++) {
            try (ServerSocket socket = new ServerSocket()) {
                socket.setReuseAddress(true);
                socket.bind(new InetSocketAddress(address, port));
                // shortcut: another process can bind before Tomcat; startup then fails safely. Retry at launch if needed.
                return port;
            } catch (IOException e) { /* Try the next default port. */ }
        }
        throw new IllegalStateException("All ten default HTTP ports are busy; set --server.port explicitly");
    }
}
