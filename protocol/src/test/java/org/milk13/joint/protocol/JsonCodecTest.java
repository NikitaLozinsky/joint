package org.milk13.joint.protocol;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.milk13.joint.protocol.api.ApiError;
import org.milk13.joint.protocol.api.AuthRequest;
import org.milk13.joint.protocol.api.AuthResponse;
import org.milk13.joint.protocol.message.AckPayload;
import org.milk13.joint.protocol.message.AuthPayload;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.Envelope;
import org.milk13.joint.protocol.message.ErrorPayload;
import org.milk13.joint.protocol.message.MessageType;

class JsonCodecTest {

    private static final Instant TIME = Instant.parse("2026-11-14T10:15:30Z");

    private final JsonCodec codec = new JsonCodec();

    @Test
    void encodesChatMessageInDocumentedFormat() {
        Envelope envelope = new Envelope(MessageType.CHAT_MESSAGE, "id-1", TIME,
                new ChatMessagePayload(42L, "general", "alice", "Hello", TIME));

        // The same example appears in docs/protocol.md.
        assertThat(codec.encode(envelope)).isEqualTo("""
                {"type":"chat.message","id":"id-1","timestamp":"2026-11-14T10:15:30Z",\
                "payload":{"messageId":42,"room":"general","author":"alice","text":"Hello",\
                "sentAt":"2026-11-14T10:15:30Z"}}""");
    }

    @Test
    void leavesNullFieldsOut() {
        Envelope envelope = new Envelope(MessageType.CHAT_MESSAGE, "id-2", TIME,
                ChatMessagePayload.outgoing("general", "Hi"));

        assertThat(codec.encode(envelope)).isEqualTo("""
                {"type":"chat.message","id":"id-2","timestamp":"2026-11-14T10:15:30Z",\
                "payload":{"room":"general","text":"Hi"}}""");
    }

    @Test
    void roundTripsEveryMessageType() throws ProtocolException {
        Envelope[] envelopes = {
                Envelope.of(new AuthPayload("secret-token")),
                Envelope.of(new ChatMessagePayload(7L, "general", "bob", "Привет, мир", TIME)),
                Envelope.of(ChatMessagePayload.outgoing("general", "text with \"quotes\" and \n newline")),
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
    void secretsAreNotPrinted() {
        assertThat(new AuthPayload("secret-token").toString()).doesNotContain("secret-token");
        assertThat(new AuthRequest("alice", "password123").toString()).doesNotContain("password123");
        assertThat(new AuthResponse("secret-token", "alice", TIME).toString()).doesNotContain("secret-token");
    }
}
