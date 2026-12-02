package org.milk13.joint.protocol;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** The bounded, unauthenticated UDP discovery format (C8). Invalid packets return null. */
public final class BeaconCodec {
    public static final int MAX_PROBE = 512;
    public static final int MAX_REPLY = 1024;
    private static final String PREFIX = "JOINT1 ";
    private static final ObjectMapper JSON = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    public record Probe(String nonce, String serverId) { }
    public record Reply(String nonce, String serverId, String name, int port, boolean tls,
                        String fingerprint, int protocol, String version, String registration) { }

    private BeaconCodec() { }

    public static byte[] probe(String nonce, String serverId) {
        if (!nonce(nonce) || (serverId != null && !id(serverId))) throw new IllegalArgumentException("Invalid probe");
        ObjectNode node = JSON.createObjectNode().put("t", "probe").put("n", nonce);
        if (serverId != null) node.put("id", serverId);
        return bytes(node, MAX_PROBE);
    }

    public static Probe readProbe(byte[] bytes, int length) {
        JsonNode node = read(bytes, length, MAX_PROBE);
        if (node == null || !"probe".equals(text(node, "t")) || !nonce(text(node, "n"))) return null;
        String id = text(node, "id");
        if (node.has("id") && !id(id)) return null;
        return new Probe(text(node, "n"), id);
    }

    public static byte[] reply(Reply reply) {
        ObjectNode node = JSON.createObjectNode().put("t", "here").put("n", reply.nonce())
                .put("id", reply.serverId()).put("name", cleanName(reply.name()))
                .put("port", reply.port()).put("tls", reply.tls()).put("proto", reply.protocol())
                .put("version", reply.version()).put("reg", reply.registration());
        if (reply.fingerprint() != null) node.put("fp", reply.fingerprint());
        return bytes(node, MAX_REPLY);
    }

    public static String replyNonce(byte[] bytes, int length) {
        JsonNode node = read(bytes, length, MAX_REPLY);
        return node != null && nonce(text(node, "n")) ? text(node, "n") : null;
    }

    public static Reply readReply(byte[] bytes, int length, String nonce, String expectedId) {
        JsonNode node = read(bytes, length, MAX_REPLY);
        if (node == null || !"here".equals(text(node, "t")) || !nonce(nonce)
                || !nonce.equals(text(node, "n")) || !id(text(node, "id"))
                || (expectedId != null && !expectedId.equals(text(node, "id")))
                || text(node, "name") == null || !node.path("port").isIntegralNumber()
                || !node.path("port").canConvertToInt() || node.path("port").asInt() < 1
                || node.path("port").asInt() > 65535 || !node.path("tls").isBoolean()
                || !node.path("proto").isIntegralNumber() || !node.path("proto").canConvertToInt()
                || node.path("proto").asInt() < 1 || text(node, "version") == null
                || !registration(text(node, "reg"))) return null;
        String fp = text(node, "fp");
        if (node.path("tls").asBoolean() && (fp == null || !fp.matches("[0-9A-HJKMNP-TV-Z]{20}"))) return null;
        return new Reply(nonce, text(node, "id"), cleanName(text(node, "name")), node.path("port").asInt(),
                node.path("tls").asBoolean(), fp, node.path("proto").asInt(), text(node, "version"), text(node, "reg"));
    }

    public static String cleanName(String name) {
        if (name == null) return "";
        StringBuilder out = new StringBuilder();
        for (int i = 0, count = 0; i < name.length() && count < 64;) {
            int cp = name.codePointAt(i);
            i += Character.charCount(cp);
            int type = Character.getType(cp);
            if (Character.isISOControl(cp) || type == Character.FORMAT || type == Character.PRIVATE_USE
                    || type == Character.SURROGATE || type == Character.LINE_SEPARATOR
                    || type == Character.PARAGRAPH_SEPARATOR || cp == 0x034f
                    || (cp >= 0xfe00 && cp <= 0xfe0f) || (cp >= 0xe0100 && cp <= 0xe01ef)) continue;
            out.appendCodePoint(cp);
            count++;
        }
        return out.toString().trim();
    }

    public static boolean id(String value) {
        if (value == null || !value.matches("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}")) return false;
        try { UUID.fromString(value); return true; } catch (IllegalArgumentException e) { return false; }
    }

    private static boolean nonce(String value) { return value != null && value.matches("[0-9a-fA-F]{16}"); }
    private static boolean registration(String value) {
        return "open".equals(value) || "approval".equals(value) || "invite".equals(value) || "closed".equals(value);
    }
    private static String text(JsonNode node, String key) {
        return node.path(key).isTextual() ? node.path(key).asText() : null;
    }
    private static byte[] bytes(JsonNode node, int max) {
        byte[] bytes = (PREFIX + node).getBytes(StandardCharsets.UTF_8);
        if (bytes.length > max) throw new IllegalArgumentException("Beacon packet too large");
        return bytes;
    }
    private static JsonNode read(byte[] bytes, int length, int max) {
        if (length < PREFIX.length() || length > max || length > bytes.length) return null;
        try {
            String data = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes, 0, length)).toString();
            if (!data.startsWith(PREFIX)) return null;
            JsonNode node = JSON.readTree(data.substring(PREFIX.length()));
            return node != null && node.isObject() ? node : null;
        } catch (IOException | RuntimeException e) { return null; }
    }
}
