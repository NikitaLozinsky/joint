package org.milk13.joint.client.desktop.mcp;

import static com.fasterxml.jackson.databind.node.JsonNodeFactory.instance;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import java.util.Map;

/** Helpers for MCP tool schemas, tool annotations, resources, prompts and structured errors. */
public final class McpSchema {

    private McpSchema() {
    }

    public static ObjectNode tool(String name, String title, String description,
                                  ObjectNode inputSchema, ObjectNode outputSchema,
                                  boolean readOnly, boolean destructive, boolean idempotent, boolean openWorld) {
        ObjectNode node = instance.objectNode()
                .put("name", name)
                .put("title", title)
                .put("description", description);
        node.set("inputSchema", inputSchema);
        if (outputSchema != null) {
            node.set("outputSchema", outputSchema);
        }
        node.putObject("annotations")
                .put("title", title)
                .put("readOnlyHint", readOnly)
                .put("destructiveHint", destructive)
                .put("idempotentHint", idempotent)
                .put("openWorldHint", openWorld);
        return node;
    }

    public static ObjectNode objectSchema(boolean additionalProperties) {
        ObjectNode schema = instance.objectNode()
                .put("type", "object")
                .put("additionalProperties", additionalProperties);
        schema.putObject("properties");
        schema.putArray("required");
        return schema;
    }

    public static ObjectNode stringProp(ObjectNode schema, String name, String description,
                                        boolean required, int maxLength, List<String> allowed) {
        ObjectNode prop = schema.withObject("properties").putObject(name).put("type", "string");
        if (description != null && !description.isEmpty()) prop.put("description", description);
        if (maxLength > 0) prop.put("maxLength", maxLength);
        if (allowed != null && !allowed.isEmpty()) {
            ArrayNode values = prop.putArray("enum");
            allowed.forEach(values::add);
        }
        if (required) schema.withArray("required").add(name);
        return prop;
    }

    public static ObjectNode intProp(ObjectNode schema, String name, String description,
                                     boolean required, long min, long max) {
        ObjectNode prop = schema.withObject("properties").putObject(name)
                .put("type", "integer")
                .put("minimum", min)
                .put("maximum", max);
        if (description != null && !description.isEmpty()) prop.put("description", description);
        if (required) schema.withArray("required").add(name);
        return prop;
    }

    public static ObjectNode boolProp(ObjectNode schema, String name, String description, boolean required) {
        ObjectNode prop = schema.withObject("properties").putObject(name).put("type", "boolean");
        if (description != null && !description.isEmpty()) prop.put("description", description);
        if (required) schema.withArray("required").add(name);
        return prop;
    }

    public static ObjectNode stringArrayProp(ObjectNode schema, String name, String description,
                                             boolean required, int maxItems, int itemMaxLength) {
        ObjectNode prop = schema.withObject("properties").putObject(name).put("type", "array");
        if (description != null && !description.isEmpty()) prop.put("description", description);
        if (maxItems > 0) prop.put("maxItems", maxItems);
        ObjectNode items = prop.putObject("items").put("type", "string");
        if (itemMaxLength > 0) items.put("maxLength", itemMaxLength);
        if (required) schema.withArray("required").add(name);
        return prop;
    }

    public static ObjectNode objectArrayProp(ObjectNode schema, String name, String description,
                                             boolean required, int maxItems, ObjectNode itemSchema) {
        ObjectNode prop = schema.withObject("properties").putObject(name).put("type", "array");
        if (description != null && !description.isEmpty()) prop.put("description", description);
        if (maxItems > 0) prop.put("maxItems", maxItems);
        prop.set("items", itemSchema);
        if (required) schema.withArray("required").add(name);
        return prop;
    }

    public static ObjectNode resource(String uri, String name, String description, String mimeType) {
        return instance.objectNode()
                .put("uri", uri)
                .put("name", name)
                .put("description", description)
                .put("mimeType", mimeType);
    }

    public static ObjectNode prompt(String name, String description, List<Map<String, Object>> arguments) {
        ObjectNode node = instance.objectNode()
                .put("name", name)
                .put("description", description);
        ArrayNode args = node.putArray("arguments");
        for (Map<String, Object> arg : arguments) {
            ObjectNode item = args.addObject()
                    .put("name", String.valueOf(arg.get("name")))
                    .put("description", String.valueOf(arg.getOrDefault("description", "")))
                    .put("required", Boolean.TRUE.equals(arg.get("required")));
            if (arg.containsKey("title")) item.put("title", String.valueOf(arg.get("title")));
        }
        return node;
    }

    public static ObjectNode ok() {
        return instance.objectNode().put("ok", true);
    }

    public static ObjectNode error(String code) {
        return instance.objectNode().put("ok", false).put("error", code);
    }

    public static ObjectNode error(String code, String hint) {
        ObjectNode node = error(code);
        if (hint != null && !hint.isBlank()) node.put("hint", hint);
        return node;
    }

    /** Strict recursive validation against the subset of JSON Schema used by Joint MCP tools. */
    public static boolean validObject(JsonNode schema, JsonNode value) {
        if (schema == null || value == null || !value.isObject()) return false;
        if (schema.has("required")) {
            for (JsonNode req : schema.get("required")) {
                if (!value.has(req.asText()) || value.get(req.asText()).isNull()) return false;
            }
        }
        boolean allowExtra = schema.path("additionalProperties").asBoolean(true);
        JsonNode props = schema.path("properties");
        for (var entry : value.properties()) {
            JsonNode spec = props.get(entry.getKey());
            if (spec == null) {
                if (!allowExtra) return false;
                continue;
            }
            if (!validValue(spec, entry.getValue())) return false;
        }
        return true;
    }

    private static boolean validValue(JsonNode spec, JsonNode value) {
        if (value == null || value.isNull()) return false;
        String type = spec.path("type").asText();
        return switch (type) {
            case "string" -> {
                if (!value.isTextual()) yield false;
                String text = value.asText();
                if (spec.has("maxLength") && text.length() > spec.get("maxLength").asInt()) yield false;
                if (spec.has("minLength") && text.length() < spec.get("minLength").asInt()) yield false;
                if (spec.has("enum") && spec.get("enum").valueStream().noneMatch(value::equals)) yield false;
                yield true;
            }
            case "integer" -> {
                if (!value.isIntegralNumber()) yield false;
                long number = value.asLong();
                if (spec.has("minimum") && number < spec.get("minimum").asLong()) yield false;
                if (spec.has("maximum") && number > spec.get("maximum").asLong()) yield false;
                yield true;
            }
            case "boolean" -> value.isBoolean();
            case "array" -> {
                if (!value.isArray()) yield false;
                if (spec.has("maxItems") && value.size() > spec.get("maxItems").asInt()) yield false;
                if (spec.has("minItems") && value.size() < spec.get("minItems").asInt()) yield false;
                JsonNode itemSpec = spec.get("items");
                if (itemSpec != null) {
                    for (JsonNode element : value) {
                        if (!validValue(itemSpec, element)) yield false;
                    }
                }
                yield true;
            }
            case "object" -> validObject(spec, value);
            default -> true;
        };
    }
}
