package org.milk13.joint.server;

import java.util.List;
import org.milk13.joint.protocol.BuildInfo;
import org.milk13.joint.server.config.ServerTls;
import org.milk13.joint.server.discovery.TlsAdvertisement;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.ssl.SslAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

/**
 * Entry point of the Joint server.
 *
 * <p>{@code UserDetailsServiceAutoConfiguration} is excluded because users live in our own
 * {@code users} table; without the exclusion Spring Boot would create an unused in-memory
 * user with a generated password.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class JointServerApplication {

    public static void main(String[] args) {
        if (List.of(args).contains("--version")) {
            System.out.println(BuildInfo.current());
            return;
        }
        if (List.of(args).contains("--print-fingerprint")) {
            try (var context = new SpringApplicationBuilder(ServerTls.class, SslAutoConfiguration.class,
                    TlsAdvertisement.class).web(WebApplicationType.NONE).logStartupInfo(false).run(args)) {
                System.out.println(context.getBean(TlsAdvertisement.class).description());
            }
            return;
        }
        SpringApplication.run(JointServerApplication.class, args);
    }
}
