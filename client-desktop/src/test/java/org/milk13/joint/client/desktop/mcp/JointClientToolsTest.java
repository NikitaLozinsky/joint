package org.milk13.joint.client.desktop.mcp;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

class JointClientToolsTest {

    @Test
    void directClientToolsHaveSchemasAndAnnotationsAndValidateConnect() {
        assertThat(JointClientTools.TOOLS).hasSize(22);
        for (ObjectNode tool : JointClientTools.TOOLS.values()) {
            assertThat(tool.path("name").asText()).isNotBlank();
            assertThat(tool.path("description").asText()).isNotBlank();
            assertThat(tool.has("inputSchema")).isTrue();
            assertThat(tool.has("outputSchema")).isTrue();
            JsonNode ann = tool.get("annotations");
            assertThat(ann).isNotNull();
            assertThat(ann.has("readOnlyHint")).isTrue();
            assertThat(ann.has("destructiveHint")).isTrue();
        }
        assertThat(JointClientTools.RESOURCES).hasSize(4);
        assertThat(JointClientTools.PROMPTS).hasSize(3);

        // connect: profile mode works with empty object or username only
        assertThat(JointClientTools.valid("connect", McpServer.JSON.createObjectNode())).isTrue();
        assertThat(JointClientTools.valid("connect", McpServer.JSON.createObjectNode().put("username", "alice"))).isTrue();
        // password mode requires address and username
        assertThat(JointClientTools.valid("connect", McpServer.JSON.createObjectNode().put("password", "secret123"))).isFalse();
        assertThat(JointClientTools.valid("connect", McpServer.JSON.createObjectNode()
                .put("address", "127.0.0.1:27346").put("username", "alice").put("password", "secret123"))).isTrue();
        // register without password is invalid
        assertThat(JointClientTools.valid("connect", McpServer.JSON.createObjectNode().put("register", true))).isFalse();
    }
}
