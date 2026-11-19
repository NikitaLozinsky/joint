package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Every REST path of the server (method and path template) is described in
 * {@code docs/protocol.md} (card 7.1, pitfall PR8): a new endpoint without documentation breaks
 * the build. Path variables are compared without their names ({@code {chatId}} in the code,
 * {@code {id}} in the document), query strings of the document are ignored.
 */
@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"joint.mdns-enabled=false"})
@DirtiesContext
class ProtocolDocTest {

    /** Method and path in backquotes, as in the tables of the document: {@code `GET /api/chats`}. */
    private static final Pattern DOCUMENTED =
            Pattern.compile("`(GET|POST|PUT|PATCH|DELETE) (/[^`?\\s]*)[^`]*`");

    @TempDir
    static Path dataDir;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("joint.data-dir", dataDir::toString);
    }

    @Autowired
    ApplicationContext context;

    @Test
    void everyPathOfTheServerIsInTheProtocolDocument() throws IOException {
        Set<String> served = servedPaths();
        Set<String> documented = documentedPaths();

        assertThat(served).as("REST paths of the server").isNotEmpty();
        assertThat(documented).as("paths in %s", protocolDoc()).containsAll(served);
    }

    /** "METHOD /path" of every handler of the project's own controllers. */
    private Set<String> servedPaths() {
        Set<String> paths = new TreeSet<>();
        for (RequestMappingHandlerMapping mapping : context.getBeansOfType(RequestMappingHandlerMapping.class).values()) {
            mapping.getHandlerMethods().forEach((RequestMappingInfo info, HandlerMethod handler) -> {
                if (!handler.getBeanType().getPackageName().startsWith("org.milk13.joint")) {
                    return; // Spring's own /error
                }
                for (String pattern : info.getPatternValues()) {
                    for (var method : info.getMethodsCondition().getMethods()) {
                        paths.add(method.name() + " " + normalize(pattern));
                    }
                }
            });
        }
        return paths;
    }

    private static Set<String> documentedPaths() throws IOException {
        Set<String> paths = new TreeSet<>();
        Matcher m = DOCUMENTED.matcher(Files.readString(protocolDoc(), StandardCharsets.UTF_8));
        while (m.find()) {
            paths.add(m.group(1) + " " + normalize(m.group(2)));
        }
        return paths;
    }

    private static String normalize(String path) {
        return path.replaceAll("\\{[^}]*}", "{}");
    }

    private static Path protocolDoc() {
        String configured = System.getProperty("joint.protocolDoc");
        return configured != null ? Path.of(configured) : Path.of("..", "docs", "protocol.md");
    }
}
