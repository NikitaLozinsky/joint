package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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
 * The table of REST paths in {@code docs/protocol.md} (the one headed "Method and path") lists
 * exactly the paths of the server, method and path template (card 7.1, pitfall PR8): a new
 * endpoint without a row, or a row of an endpoint that is gone, breaks the build. A mention
 * elsewhere in the text does not count. Path variables are compared without their names
 * ({@code {chatId}} in the code, {@code {id}} in the document), query strings are ignored. A
 * handler without an HTTP method answers every method and is reported as {@code ANY /path}:
 * give it a method.
 */
@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"joint.mdns-enabled=false", "joint.beacon.enabled=false"})
@DirtiesContext
class ProtocolDocTest {

    /** First cell of a row of the table: {@code | `GET /api/chats?q=x` | ...}. */
    private static final Pattern ROW =
            Pattern.compile("^\\|\\s*`(GET|POST|PUT|PATCH|DELETE) (/[^`?\\s]*)[^`]*`\\s*\\|");
    private static final String TABLE_HEADER = "| Method and path";

    @TempDir
    static Path dataDir;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("joint.data-dir", dataDir::toString);
    }

    @Autowired
    ApplicationContext context;

    @Test
    void theTableOfPathsInTheProtocolDocumentListsExactlyThePathsOfTheServer() throws IOException {
        Set<String> served = servedPaths();
        Set<String> documented = documentedPaths();

        assertThat(served).as("REST paths of the server").isNotEmpty();
        assertThat(documented).as("rows of the table '%s' in %s", TABLE_HEADER, protocolDoc()).isEqualTo(served);
    }

    /** "METHOD /path" of every handler of the project's own controllers. */
    private Set<String> servedPaths() {
        Set<String> paths = new TreeSet<>();
        for (RequestMappingHandlerMapping mapping : context.getBeansOfType(RequestMappingHandlerMapping.class).values()) {
            mapping.getHandlerMethods().forEach((RequestMappingInfo info, HandlerMethod handler) -> {
                if (!handler.getBeanType().getPackageName().startsWith("org.milk13.joint")) {
                    return; // Spring's own /error
                }
                var methods = info.getMethodsCondition().getMethods();
                for (String pattern : info.getPatternValues()) {
                    if (methods.isEmpty()) {
                        paths.add("ANY " + normalize(pattern));
                    }
                    for (var method : methods) {
                        paths.add(method.name() + " " + normalize(pattern));
                    }
                }
            });
        }
        return paths;
    }

    private static Set<String> documentedPaths() throws IOException {
        Set<String> paths = new TreeSet<>();
        List<String> lines = Files.readAllLines(protocolDoc(), StandardCharsets.UTF_8);
        int header = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).startsWith(TABLE_HEADER)) {
                assertThat(header).as("one table '%s' in %s", TABLE_HEADER, protocolDoc()).isEqualTo(-1);
                header = i;
            }
        }
        assertThat(header).as("table '%s' in %s", TABLE_HEADER, protocolDoc()).isNotEqualTo(-1);
        // Rows after the header and the |---| line, up to the first line that is not a row.
        for (int i = header + 2; i < lines.size() && lines.get(i).startsWith("|"); i++) {
            Matcher m = ROW.matcher(lines.get(i));
            assertThat(m.find()).as("row %d of the table starts with `METHOD /path`: %s", i + 1, lines.get(i)).isTrue();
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
