package org.milk13.joint.protocol;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.milk13.joint.protocol.api.RenameGroupRequest;
import org.milk13.joint.protocol.api.AddMemberRequest;
import org.milk13.joint.protocol.api.ApiError;
import org.milk13.joint.protocol.api.AuditEntry;
import org.milk13.joint.protocol.api.AuthRequest;
import org.milk13.joint.protocol.api.AuthResponse;
import org.milk13.joint.protocol.api.BoardSummary;
import org.milk13.joint.protocol.api.BoardColumn;
import org.milk13.joint.protocol.api.Card;
import org.milk13.joint.protocol.api.Board;
import org.milk13.joint.protocol.api.BoardPatch;
import org.milk13.joint.protocol.api.CardRef;
import org.milk13.joint.protocol.api.CreateBoardRequest;
import org.milk13.joint.protocol.api.CreateInviteRequest;
import org.milk13.joint.protocol.api.InviteResponse;
import org.milk13.joint.protocol.api.ServerSettings;
import org.milk13.joint.protocol.api.TransferOwnerRequest;
import org.milk13.joint.protocol.api.UpdateBoardRequest;
import org.milk13.joint.protocol.api.UpdateServerSettingsRequest;
import org.milk13.joint.protocol.api.CreateColumnRequest;
import org.milk13.joint.protocol.api.UpdateColumnRequest;
import org.milk13.joint.protocol.api.MoveColumnRequest;
import org.milk13.joint.protocol.api.CreateCardRequest;
import org.milk13.joint.protocol.api.UpdateCardRequest;
import org.milk13.joint.protocol.api.MoveCardRequest;
import org.milk13.joint.protocol.message.BoardChangedPayload;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.CreateChatRequest;
import org.milk13.joint.protocol.api.ReadRequest;
import org.milk13.joint.protocol.api.RoleRequest;
import org.milk13.joint.protocol.api.ServerInfo;
import org.milk13.joint.protocol.api.UserSummary;
import org.milk13.joint.protocol.message.AckPayload;
import org.milk13.joint.protocol.message.AuthPayload;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.ChatRemovedPayload;
import org.milk13.joint.protocol.message.ChatUpdatedPayload;
import org.milk13.joint.protocol.message.Envelope;
import org.milk13.joint.protocol.message.ErrorPayload;
import org.milk13.joint.protocol.message.MessageType;
import org.milk13.joint.protocol.message.UserUpdatedPayload;

/**
 * Sample JSON of every DTO and of one envelope per message type, in
 * {@code src/test/resources/golden/} (decision D7). Each sample is read and written back, and the
 * result must be the same JSON tree: a renamed field or a changed type breaks the build. The
 * samples are also the input of the compatibility check on Android.
 *
 * <p>Samples: {@code <RecordName>.json} for each record of {@code protocol.api} and
 * {@code protocol.message}, and optionally more variants {@code <RecordName>.<variant>.json}
 * (e.g. a direct chat besides a group: null fields are not written, so one sample cannot show
 * them all); every field of a record appears in at least one of its samples.
 * {@code Envelope.<wire name>.json} for each {@link MessageType}.
 */
class GoldenFilesTest {

    /** Every record of the two packages except {@link Envelope}, which has one sample per type. */
    static final List<Class<? extends Record>> RECORDS = List.of(
            RenameGroupRequest.class,
            AddMemberRequest.class,
            ApiError.class,
            AuditEntry.class,
            AuthRequest.class,
            AuthResponse.class,
            BoardSummary.class,
            BoardColumn.class,
            Card.class,
            Board.class,
            BoardPatch.class,
            CardRef.class,
            CreateBoardRequest.class,
            CreateInviteRequest.class,
            InviteResponse.class,
            ServerSettings.class,
            TransferOwnerRequest.class,
            UpdateBoardRequest.class,
            UpdateServerSettingsRequest.class,
            CreateColumnRequest.class,
            UpdateColumnRequest.class,
            MoveColumnRequest.class,
            CreateCardRequest.class,
            UpdateCardRequest.class,
            MoveCardRequest.class,
            BoardChangedPayload.class,
            ChatSummary.class,
            CreateChatRequest.class,
            ReadRequest.class,
            RoleRequest.class,
            ServerInfo.class,
            UserSummary.class,
            AckPayload.class,
            AuthPayload.class,
            ChatMessagePayload.class,
            ChatRemovedPayload.class,
            ChatUpdatedPayload.class,
            ErrorPayload.class,
            UserUpdatedPayload.class);

    private static final String[] PACKAGES = {"org.milk13.joint.protocol.api", "org.milk13.joint.protocol.message"};

    private final JsonCodec codec = new JsonCodec();
    private final ObjectMapper trees = new ObjectMapper();

    static Stream<Class<? extends Record>> records() {
        return RECORDS.stream();
    }

    @ParameterizedTest
    @MethodSource("records")
    void samplesOfEveryRecordSurviveAReadAndAWrite(Class<? extends Record> type) throws Exception {
        for (String name : samplesOf(type)) {
            String sample = golden(name);

            Object value = codec.fromJson(sample, type);
            String written = codec.toJson(value);

            assertThat(trees.readTree(written)).as("%s written back", name).isEqualTo(trees.readTree(sample));
        }
    }

    /**
     * D7: every component names its JSON field with {@code @JsonProperty}. On the JVM Jackson finds
     * the names without it, so only this test notices a missing one; Android before API 34 does not.
     */
    @ParameterizedTest
    @MethodSource("records")
    void samplesOfEveryRecordNameEveryField(Class<? extends Record> type) throws Exception {
        List<String> names = samplesOf(type);
        Set<String> fields = new TreeSet<>();
        for (String name : names) {
            trees.readTree(golden(name)).fieldNames().forEachRemaining(fields::add);
        }

        for (var component : type.getRecordComponents()) {
            JsonProperty property = type.getDeclaredField(component.getName()).getAnnotation(JsonProperty.class);
            assertThat(property).as("@JsonProperty on %s.%s (decision D7)", type.getSimpleName(), component.getName())
                    .isNotNull();
            assertThat(property.value()).as("JSON name of %s.%s", type.getSimpleName(), component.getName()).isNotEmpty();
            assertThat(fields).as("fields of %s", names).contains(property.value());
        }
    }

    @ParameterizedTest
    @EnumSource(MessageType.class)
    void envelopeOfEveryMessageTypeSurvivesADecodeAndAnEncode(MessageType type) throws Exception {
        String sample = golden("Envelope." + type.wireName() + ".json");

        Envelope envelope = codec.decode(sample);

        assertThat(envelope.type()).isEqualTo(type);
        assertThat(trees.readTree(codec.encode(envelope))).isEqualTo(trees.readTree(sample));
    }

    @Test
    void theListNamesEveryRecordOfTheProtocolPackages() throws Exception {
        Set<String> listed = RECORDS.stream().map(Class::getName).collect(Collectors.toCollection(TreeSet::new));
        listed.add(Envelope.class.getName());

        Set<String> found = new TreeSet<>();
        for (String pkg : PACKAGES) {
            found.addAll(recordsIn(pkg));
        }

        assertThat(found).as("records of %s", List.of(PACKAGES)).isNotEmpty();
        assertThat(listed).as("RECORDS in GoldenFilesTest").isEqualTo(found);
    }

    @Test
    void everySampleBelongsToARecordOrAMessageType() throws Exception {
        Set<String> expected = new TreeSet<>();
        RECORDS.forEach(type -> expected.addAll(samplesOf(type)));
        for (MessageType type : MessageType.values()) {
            expected.add("Envelope." + type.wireName() + ".json");
        }

        assertThat(sampleNames()).isEqualTo(expected);
    }

    /** {@code Name.json} first, then the variants {@code Name.<variant>.json}. */
    private static List<String> samplesOf(Class<? extends Record> type) {
        String main = type.getSimpleName() + ".json";
        List<String> names = new ArrayList<>(List.of(main));
        sampleNames().stream()
                .filter(n -> n.startsWith(type.getSimpleName() + ".") && !n.equals(main)
                        && n.chars().filter(c -> c == '.').count() == 2)
                .forEach(names::add);
        return names;
    }

    private static Set<String> sampleNames() {
        try {
            Path dir = Paths.get(GoldenFilesTest.class.getResource("/golden").toURI());
            try (Stream<Path> files = Files.list(dir)) {
                return files.map(p -> p.getFileName().toString()).collect(Collectors.toCollection(TreeSet::new));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Names of the top-level records compiled into a package, read from the classes directory. */
    private static Set<String> recordsIn(String pkg) throws IOException, URISyntaxException {
        Path root = Paths.get(JsonCodec.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path dir = root.resolve(pkg.replace('.', '/'));
        Set<String> names = new TreeSet<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : (Iterable<Path>) files::iterator) {
                String name = file.getFileName().toString();
                if (!name.endsWith(".class") || name.contains("$")) {
                    continue;
                }
                String className = pkg + "." + name.substring(0, name.length() - ".class".length());
                try {
                    if (Class.forName(className).isRecord()) {
                        names.add(className);
                    }
                } catch (ClassNotFoundException e) {
                    throw new IllegalStateException(className, e);
                }
            }
        }
        return names;
    }

    private static String golden(String name) {
        try (InputStream in = GoldenFilesTest.class.getResourceAsStream("/golden/" + name)) {
            assertThat(in).as("sample golden/%s", name).isNotNull();
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
