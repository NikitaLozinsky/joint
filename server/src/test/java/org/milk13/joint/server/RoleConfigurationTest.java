package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.milk13.joint.server.ChatApiTest.assertCode;

import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.TransportTestSupport;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.UserSummary;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * The setting {@code joint.default-role}: a server where new users are guests until someone
 * lets them in, and roles that are still there after a restart.
 */
@Tag("integration")
class RoleConfigurationTest extends TransportTestSupport {

    @TempDir
    Path dataDir;

    final Transport transport = newTransport();

    @Test
    void newUsersAreGuestsWhenTheServerIsConfiguredSoAndRolesSurviveARestart() throws Exception {
        try (ConfigurableApplicationContext first = startServer("--joint.default-role=guest")) {
            ServerAddress server = addressOf(first);
            TestUser owner = TestUser.register(transport, server, "first");
            TestUser second = TestUser.register(transport, server, "second");
            TestUser third = TestUser.register(transport, server, "third");

            assertThat(owner.api().me().role()).as("the first user owns the server whatever the setting").isEqualTo(Roles.OWNER);
            assertThat(second.api().me().role()).isEqualTo(Roles.GUEST);
            assertCode(ErrorCodes.FORBIDDEN, () -> second.api().users(""));
            assertCode(ErrorCodes.FORBIDDEN, () -> second.api().openDirect("first"));

            // The owner lets one of them in.
            owner.api().setRole("second", Roles.MEMBER);
            assertThat(second.api().users("")).contains(new UserSummary("third", Roles.GUEST));
            assertThat(third.api().me().role()).isEqualTo(Roles.GUEST);
        }

        // Started again with the default setting: stored roles stay, new users are members.
        try (ConfigurableApplicationContext second = startServer()) {
            ServerAddress server = addressOf(second);
            assertThat(login(server, "first").me().role()).isEqualTo(Roles.OWNER);
            assertThat(login(server, "second").me().role()).isEqualTo(Roles.MEMBER);
            assertThat(login(server, "third").me().role()).isEqualTo(Roles.GUEST);
            assertThat(TestUser.register(transport, server, "fourth").api().me().role()).isEqualTo(Roles.MEMBER);
        }
    }

    @Test
    void serverDoesNotStartWithADefaultRoleThatWouldGiveAwayRights() {
        for (String role : new String[] {"admin", "owner", "nobody"}) {
            assertThatThrownBy(() -> startServer("--joint.default-role=" + role).close())
                    .as("joint.default-role=" + role)
                    .rootCause().hasMessageContaining("joint.default-role").hasMessageContaining(role);
        }
    }

    private JointApi login(ServerAddress server, String name) throws Exception {
        return new JointApi(transport, server, new AuthClient(transport, server).login(name, TestUser.PASSWORD).token());
    }

    private ConfigurableApplicationContext startServer(String... more) {
        String[] arguments = new String[3 + more.length];
        arguments[0] = "--server.port=0";
        arguments[1] = "--joint.mdns-enabled=false";
        arguments[2] = "--joint.data-dir=" + dataDir;
        System.arraycopy(more, 0, arguments, 3, more.length);
        return new SpringApplicationBuilder(JointServerApplication.class).run(arguments);
    }

    private static ServerAddress addressOf(ConfigurableApplicationContext context) {
        int port = ((WebServerApplicationContext) context).getWebServer().getPort();
        return new ServerAddress("test", "localhost", port);
    }
}
