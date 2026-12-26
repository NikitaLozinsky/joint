package org.milk13.joint.protocol;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import org.milk13.joint.protocol.message.Envelope;
import org.milk13.joint.protocol.message.MessageType;
import org.milk13.joint.protocol.message.Payload;

/**
 * Converts protocol objects to and from JSON. The server and all clients use this class, so both
 * sides always produce and accept exactly the same format.
 *
 * <p>Envelopes are written and read field by field (instead of letting Jackson map the whole
 * envelope automatically) because the class of {@code payload} depends on the {@code type} field.
 * Payloads themselves are plain records that Jackson maps automatically.
 *
 * <p>Instances are thread-safe and can be shared.
 */
public final class JsonCodec {

    private final ObjectMapper mapper = JsonMapper.builder()
            // Instant <-> ISO-8601 text such as "2026-01-01T12:00:00Z".
            .addModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            // Fields that are null are left out of the JSON.
            .defaultPropertyInclusion(JsonInclude.Value.construct(JsonInclude.Include.NON_NULL, JsonInclude.Include.NON_NULL))
            // A newer peer may send extra fields; ignore them instead of failing.
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    /** Writes an envelope as one line of JSON. */
    public String encode(Envelope envelope) {
        ObjectNode root = mapper.createObjectNode();
        root.put("type", envelope.type().wireName());
        root.put("id", envelope.id());
        root.put("timestamp", envelope.timestamp().toString());
        root.set("payload", mapper.valueToTree(envelope.payload()));
        return root.toString();
    }

    /**
     * Reads an envelope.
     *
     * @throws UnknownMessageTypeException if the message has a type this version does not know
     * @throws ProtocolException           if the JSON is malformed, a required field is missing
     *                                     or the payload does not fit the type
     */
    public Envelope decode(String json) throws ProtocolException {
        JsonNode root;
        try {
            root = mapper.readTree(json);
        } catch (JsonProcessingException e) {
            throw new ProtocolException("Malformed JSON", e);
        }
        if (root == null || !root.isObject()) {
            throw new ProtocolException("A message must be a JSON object");
        }

        String typeName = requiredText(root, "type");
        MessageType type = MessageType.fromWireName(typeName)
                .orElseThrow(() -> new UnknownMessageTypeException(typeName));
        String id = requiredText(root, "id", type == MessageType.CHAT_MESSAGE);
        Instant timestamp = parseTimestamp(requiredText(root, "timestamp"));

        JsonNode payloadNode = root.get("payload");
        if (payloadNode == null || !payloadNode.isObject()) {
            throw new ProtocolException("Field 'payload' must be a JSON object");
        }
        Payload payload;
        try {
            payload = mapper.treeToValue(payloadNode, type.payloadClass());
        } catch (JsonProcessingException e) {
            throw new ProtocolException("Invalid payload for type " + typeName, e);
        }
        return new Envelope(type, id, timestamp, payload);
    }

    /** Writes any protocol object (for example a REST request body) as JSON. */
    public String toJson(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            // Protocol objects are simple records, so this indicates a programming error.
            throw new IllegalArgumentException("Cannot serialize " + value.getClass(), e);
        }
    }

    /** Reads any protocol object (for example a REST response body) from JSON. */
    public <T> T fromJson(String json, Class<T> type) throws ProtocolException {
        try {
            return mapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new ProtocolException("Invalid JSON for " + type.getSimpleName(), e);
        }
    }

    /** Reads a JSON array of protocol objects (for example the chat list). */
    public <T> List<T> listFromJson(String json, Class<T> elementType) throws ProtocolException {
        try {
            List<T> list = mapper.readValue(json,
                    mapper.getTypeFactory().constructCollectionType(List.class, elementType));
            if (list == null) {
                throw new ProtocolException("Expected a JSON array of " + elementType.getSimpleName());
            }
            return list;
        } catch (JsonProcessingException e) {
            throw new ProtocolException("Invalid JSON for a list of " + elementType.getSimpleName(), e);
        }
    }

    private static String requiredText(JsonNode root, String field) throws ProtocolException {
        return requiredText(root, field, false);
    }

    private static String requiredText(JsonNode root, String field, boolean allowEmpty) throws ProtocolException {
        JsonNode node = root.get(field);
        if (node == null || !node.isTextual() || (!allowEmpty && node.asText().isEmpty())) {
            throw new ProtocolException("Field '" + field + "' must be "
                    + (allowEmpty ? "a string" : "a non-empty string"));
        }
        return node.asText();
    }

    private static Instant parseTimestamp(String text) throws ProtocolException {
        try {
            return Instant.parse(text);
        } catch (DateTimeParseException e) {
            throw new ProtocolException("Field 'timestamp' must be an ISO-8601 UTC time", e);
        }
    }
}
