package org.milk13.joint.server;

import java.util.List;
import org.milk13.joint.protocol.BuildInfo;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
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
        // The first line of the log says which build runs (version, build number, commit).
        LoggerFactory.getLogger(JointServerApplication.class).info("Starting {}", BuildInfo.current());
        SpringApplication.run(JointServerApplication.class, args);
    }
}
