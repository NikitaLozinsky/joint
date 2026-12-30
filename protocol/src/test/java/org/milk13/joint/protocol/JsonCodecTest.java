package org.milk13.joint.protocol;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.milk13.joint.protocol.api.ApiError;
import org.milk13.joint.protocol.api.AuthRequest;
import org.milk13.joint.protocol.api.AuthResponse;
import org.milk13.joint.protocol.api.BoardPatch;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.CreateChatRequest;
import org.milk13.joint.protocol.api.ReadRequest;
import org.milk13.joint.protocol.api.RoleRequest;
import org.milk13.joint.protocol.api.ServerInfo;
import org.milk13.joint.protocol.api.UserSummary;
import org.milk13.joint.protocol.message.AckPayload;
import org.milk13.joint.protocol.message.AuthPayload;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.BoardChangedPayload;
import org.milk13.joint.protocol.message.ChatRemovedPayload;
import org.milk13.joint.protocol.message.ChatUpdatedPayload;
import org.milk13.joint.protocol.message.Envelope;
import org.milk13.joint.protocol.message.ErrorPayload;
import org.milk13.joint.protocol.message.MessageType;
import org.milk13.joint.protocol.message.UserUpdatedPayload;

class JsonCodecTest {

    private static final Instant TIME = Instant.parse("2026-11-14T10:15:30Z");

    private static final ChatSummary GROUP = new ChatSummary(5, ChatKinds.GROUP, "Команда", null, "alice",
            List.of("alice", "bob"), 2, new ChatMessagePayload(9L, 5L, "bob", "Готово", TIME), 3, 6);
    private static final ChatSummary EMPTY_DIRECT = new ChatSummary(6, ChatKinds.DIRECT, "bob", "bob", null,
            List.of("alice", "bob"), 2, null, 0, 0);

    private final JsonCodec codec = new JsonCodec();

    @Test
    void encodesChatMessageInDocumentedFormat() {
        Envelope envelope = new Envelope(MessageType.CHAT_MESSAGE, "id-1", TIME,
                new ChatMessagePayload(42L, 1L, "alice", "Hello", TIME));

        // The same example appears in docs/protocol.md.
        assertThat(codec.encode(envelope)).isEqualTo("""
                {"type":"chat.message","id":"id-1","timestamp":"2026-11-14T10:15:30Z",\
                "payload":{"messageId":42,"chatId":1,"author":"alice","text":"Hello",\
                "sentAt":"2026-11-14T10:15:30Z"}}""");
    }

    @Test
    void leavesNullFieldsOut() {
        Envelope envelope = new Envelope(MessageType.CHAT_MESSAGE, "id-2", TIME,
                ChatMessagePayload.outgoing(1, "Hi"));

        assertThat(codec.encode(envelope)).isEqualTo("""
                {"type":"chat.message","id":"id-2","timestamp":"2026-11-14T10:15:30Z",\
                "payload":{"chatId":1,"text":"Hi"}}""");
    }

    @Test
    void roundTripsEveryMessageType() throws ProtocolException {
        Envelope[] envelopes = {
                Envelope.of(new AuthPayload("secret-token")),
                Envelope.of(new ChatMessagePayload(7L, 1L, "bob", "Привет, мир", TIME)),
                Envelope.of(ChatMessagePayload.outgoing(3, "text with \"quotes\" and \n newline")),
                Envelope.of(new BoardChangedPayload(new BoardPatch(1, 2, 3, "bob", null, true, false,
                        null, null, null, null))),
                Envelope.of(new ChatRemovedPayload(7)),
                Envelope.of(new ChatUpdatedPayload(GROUP)),
                Envelope.of(new ChatUpdatedPayload(EMPTY_DIRECT)),
                Envelope.of(new UserUpdatedPayload(new UserSummary("alice", Roles.GUEST))),
                Envelope.of(new AckPayload("ref-1")),
                Envelope.of(new ErrorPayload("ref-2", ErrorCodes.BAD_REQUEST, "Something went wrong")),
                Envelope.of(new ErrorPayload(null, ErrorCodes.BAD_REQUEST, "No reference")),
        };
        // Every message type must be covered by this test.
        assertThat(envelopes).extracting(Envelope::type).contains(MessageType.values());

        for (Envelope original : envelopes) {
            Envelope decoded = codec.decode(codec.encode(original));
            assertThat(decoded).isEqualTo(original);
        }
    }

    @Test
    void decodesHandWrittenJson() throws ProtocolException {
        Envelope envelope = codec.decode("""
                { "type": "auth", "id": "a1", "timestamp": "2026-11-14T10:15:30.123Z",
                  "payload": { "token": "abc" } }
                """);

        assertThat(envelope.type()).isEqualTo(MessageType.AUTH);
        assertThat(envelope.id()).isEqualTo("a1");
        assertThat(envelope.timestamp()).isEqualTo(Instant.parse("2026-11-14T10:15:30.123Z"));
        assertThat(envelope.payload()).isEqualTo(new AuthPayload("abc"));
    }

    @Test
    void ignoresUnknownFields() throws ProtocolException {
        Envelope envelope = codec.decode("""
                {"type":"ack","id":"a2","timestamp":"2026-11-14T10:15:30Z","extra":1,
                 "payload":{"ref":"x","addedInNewerVersion":true}}
                """);

        assertThat(envelope.payload()).isEqualTo(new AckPayload("x"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "not json",
            "[1, 2, 3]",
            "{\"id\":\"1\",\"timestamp\":\"2026-11-14T10:15:30Z\",\"payload\":{}}",
            "{\"type\":\"no.such.type\",\"id\":\"1\",\"timestamp\":\"2026-11-14T10:15:30Z\",\"payload\":{}}",
            "{\"type\":\"ack\",\"timestamp\":\"2026-11-14T10:15:30Z\",\"payload\":{}}",
            "{\"type\":\"ack\",\"id\":\"\",\"timestamp\":\"2026-11-14T10:15:30Z\",\"payload\":{}}",
            "{\"type\":\"ack\",\"id\":\"1\",\"timestamp\":\"yesterday\",\"payload\":{}}",
            "{\"type\":\"ack\",\"id\":\"1\",\"timestamp\":\"2026-11-14T10:15:30Z\"}",
            "{\"type\":\"ack\",\"id\":\"1\",\"timestamp\":\"2026-11-14T10:15:30Z\",\"payload\":\"text\"}",
            "{\"type\":\"chat.message\",\"id\":\"1\",\"timestamp\":\"2026-11-14T10:15:30Z\",\"payload\":{\"messageId\":\"abc\"}}",
    })
    void rejectsInvalidMessages(String json) {
        assertThatThrownBy(() -> codec.decode(json)).isInstanceOf(ProtocolException.class);
    }

    @Test
    void unknownTypeIsToldApartFromAMalformedMessage() {
        // Clients skip such a message of a newer server instead of reporting an error.
        assertThatThrownBy(() -> codec.decode(
                "{\"type\":\"board.updated\",\"id\":\"1\",\"timestamp\":\"2026-11-14T10:15:30Z\",\"payload\":{\"x\":1}}"))
                .isInstanceOfSatisfying(UnknownMessageTypeException.class,
                        e -> assertThat(e.type()).isEqualTo("board.updated"));
        assertThatThrownBy(() -> codec.decode("{\"type\":\"ack\",\"id\":\"1\",\"timestamp\":\"yesterday\",\"payload\":{}}"))
                .isInstanceOf(ProtocolException.class).isNotInstanceOf(UnknownMessageTypeException.class);
    }

    @Test
    void envelopeRejectsPayloadOfWrongType() {
        assertThatThrownBy(() -> new Envelope(MessageType.AUTH, "1", TIME, new AckPayload("x")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void envelopeOfAssignsTypeIdAndTimestamp() {
        Envelope envelope = Envelope.of(new AckPayload("x"));

        assertThat(envelope.type()).isEqualTo(MessageType.ACK);
        assertThat(envelope.id()).isNotBlank();
        assertThat(envelope.timestamp()).isNotNull();
        assertThat(Envelope.of(new AckPayload("x")).id()).isNotEqualTo(envelope.id());
    }

    @Test
    void restBodiesRoundTrip() throws ProtocolException {
        AuthRequest request = new AuthRequest("alice", "password123");
        AuthResponse response = new AuthResponse("token", "alice", TIME);
        ApiError error = new ApiError(ErrorCodes.USERNAME_TAKEN, "Username is already taken");

        assertThat(codec.fromJson(codec.toJson(request), AuthRequest.class)).isEqualTo(request);
        assertThat(codec.fromJson(codec.toJson(response), AuthResponse.class)).isEqualTo(response);
        assertThat(codec.fromJson(codec.toJson(error), ApiError.class)).isEqualTo(error);
        Map<?, ?> json = codec.fromJson(codec.toJson(response), Map.class);
        assertThat(json.get("expiresAt")).isEqualTo("2026-11-14T10:15:30Z");
    }

    @Test
    void chatBodiesRoundTrip() throws ProtocolException {
        Object[] bodies = {
                new ServerInfo("Lab 3", ProtocolConstants.PROTOCOL_VERSION, "0.1.0"),
                new ServerInfo("Lab 3", ProtocolConstants.PROTOCOL_VERSION, null),
                new UserSummary("alice", Roles.ADMIN),
                new RoleRequest(Roles.GUEST),
                GROUP,
                EMPTY_DIRECT,
                CreateChatRequest.direct("bob"),
                CreateChatRequest.group("Команда", List.of("bob", "carol")),
                new ReadRequest(42),
        };
        for (Object body : bodies) {
            assertThat(codec.fromJson(codec.toJson(body), body.getClass())).isEqualTo(body);
        }
    }

    @Test
    void chatSummaryHasTheDocumentedFormat() {
        // The same example appears in docs/protocol.md.
        assertThat(codec.toJson(GROUP)).isEqualTo("""
                {"id":5,"kind":"group","title":"Команда","owner":"alice","members":["alice","bob"],\
                "memberCount":2,"lastMessage":{"messageId":9,"chatId":5,"author":"bob","text":"Готово",\
                "sentAt":"2026-11-14T10:15:30Z"},"unreadCount":3,"lastReadMessageId":6}""");
    }

    @Test
    void userAndRoleChangeHaveTheDocumentedFormat() {
        // The same examples appear in docs/protocol.md.
        assertThat(codec.toJson(new UserSummary("bob", Roles.MEMBER))).isEqualTo("""
                {"username":"bob","role":"member"}""");
        assertThat(codec.toJson(new RoleRequest(Roles.GUEST))).isEqualTo("""
                {"role":"guest"}""");
        assertThat(codec.encode(new Envelope(MessageType.USER_UPDATED, "id-3", TIME,
                new UserUpdatedPayload(new UserSummary("bob", Roles.GUEST))))).isEqualTo("""
                {"type":"user.updated","id":"id-3","timestamp":"2026-11-14T10:15:30Z",\
                "payload":{"user":{"username":"bob","role":"guest"}}}""");
    }

    @Test
    void readsListsAndTreatsAMissingMemberListAsEmpty() throws ProtocolException {
        List<ChatSummary> chats = codec.listFromJson("""
                [{"id":1,"kind":"general","title":"general","memberCount":4,"unreadCount":0,"lastReadMessageId":0},
                 {"id":6,"kind":"direct","title":"bob","peer":"bob","members":["alice","bob"],"memberCount":2,
                  "unreadCount":1,"lastReadMessageId":0,"addedInNewerVersion":true}]
                """, ChatSummary.class);

        assertThat(chats).extracting(ChatSummary::title).containsExactly("general", "bob");
        assertThat(chats.get(0).members()).isEmpty();
        assertThat(chats.get(0).lastMessage()).isNull();
        assertThat(codec.listFromJson("[]", UserSummary.class)).isEmpty();
        assertThatThrownBy(() -> codec.listFromJson("{\"id\":1}", ChatSummary.class))
                .isInstanceOf(ProtocolException.class);
        assertThatThrownBy(() -> codec.listFromJson("null", ChatSummary.class))
                .isInstanceOf(ProtocolException.class);
    }

    @Test
    void secretsAreNotPrinted() {
        assertThat(new AuthPayload("secret-token").toString()).doesNotContain("secret-token");
        assertThat(new AuthRequest("alice", "password123").toString()).doesNotContain("password123");
        assertThat(new AuthResponse("secret-token", "alice", TIME).toString()).doesNotContain("secret-token");
    }
}
