package com.cultivera.cvera.catalog;

import com.google.gson.*;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;

/** Evaluates the finite draft-07 subset used by the packaged profile schema. */
final class Schema {
    static final int MAX_BYTES = 16384;
    private static final Pattern ID =
            Pattern.compile("[a-z0-9._-]+:[a-z0-9_-]+(?:[./][a-z0-9_-]+)*");
    private final JsonObject definitions;

    Schema(JsonObject definitions) {
        this.definitions = definitions;
    }

    static String key(String key) {
        if (key == null || key.length() > 256 || !ID.matcher(key).matches())
            throw new IllegalArgumentException("Invalid ID: " + key);
        return key;
    }

    static JsonObject parse(String text) {
        if (text.length() > MAX_BYTES || text.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES)
            throw new IllegalArgumentException("Oversize profile");
        try (var reader = new JsonReader(new StringReader(text))) {
            var result = read(reader, 0);
            if (reader.peek() != JsonToken.END_DOCUMENT || !result.isJsonObject())
                throw new IllegalArgumentException("Expected one profile");
            return result.getAsJsonObject();
        } catch (IOException | IllegalStateException e) {
            throw new IllegalArgumentException("Invalid JSON", e);
        }
    }

    private static JsonElement read(JsonReader r, int depth) throws IOException {
        if (depth > 9) throw new IllegalArgumentException("Profile nesting limit exceeded");
        return switch (r.peek()) {
            case BEGIN_ARRAY -> {
                r.beginArray();
                var a = new JsonArray();
                while (r.hasNext()) {
                    if (a.size() >= 32) throw new IllegalArgumentException("Oversize profile list");
                    a.add(read(r, depth + 1));
                }
                r.endArray();
                yield a;
            }
            case BEGIN_OBJECT -> {
                r.beginObject();
                var o = new JsonObject();
                while (r.hasNext()) {
                    String name = r.nextName();
                    if (o.has(name)) throw new IllegalArgumentException("Duplicate field: " + name);
                    o.add(name, read(r, depth + 1));
                }
                r.endObject();
                yield o;
            }
            case BOOLEAN -> new JsonPrimitive(r.nextBoolean());
            case NUMBER -> new JsonPrimitive(Integer.parseInt(r.nextString()));
            case STRING -> new JsonPrimitive(r.nextString());
            default -> throw new IllegalArgumentException("Unsupported profile value");
        };
    }

    static String string(JsonObject o, String field) {
        var raw = o.get(field);
        if (raw == null || !raw.isJsonPrimitive() || !raw.getAsJsonPrimitive().isString())
            throw new IllegalArgumentException("Missing string: " + field);
        return raw.getAsString();
    }

    static int number(JsonObject o, String field) {
        return o.get(field).getAsInt();
    }

    static boolean disabled(JsonObject o) {
        return new JsonPrimitive(false).equals(o.get("enabled"));
    }

    void validate(JsonObject profile) {
        String kind = disabled(profile) ? "disable" : string(profile, "kind");
        if (!Set.of(
                                "disable",
                                "food",
                                "sample",
                                "container",
                                "machine_process",
                                "porridge",
                                "distillation",
                                "brew",
                                "booster",
                                "crop")
                        .contains(kind)
                || !accepts(definitions.getAsJsonObject(kind), profile))
            throw new IllegalArgumentException("Invalid " + kind + " profile " + profile.get("id"));
    }

    private boolean accepts(JsonObject rule, JsonElement value) {
        if (rule.has("$ref"))
            return accepts(
                    definitions.getAsJsonObject(
                            string(rule, "$ref").substring("#/definitions/".length())),
                    value);
        if (rule.has("const")) return rule.get("const").equals(value);
        for (String operator : List.of("oneOf", "anyOf"))
            if (rule.has(operator)) {
                int matches = 0;
                for (var option : rule.getAsJsonArray(operator))
                    if (accepts(option.getAsJsonObject(), value)) matches++;
                if (matches == 0 || (operator.equals("oneOf") && matches != 1)) return false;
            }
        if (rule.has("required")) {
            if (!value.isJsonObject()) return false;
            for (var name : rule.getAsJsonArray("required"))
                if (!value.getAsJsonObject().has(name.getAsString())) return false;
        }
        if (!rule.has("type")) return true;
        return switch (string(rule, "type")) {
            case "object" -> {
                if (!value.isJsonObject()) yield false;
                JsonObject fields = rule.getAsJsonObject("properties");
                boolean ok = true;
                for (var entry : value.getAsJsonObject().entrySet()) {
                    if (!fields.has(entry.getKey())
                            || !accepts(fields.getAsJsonObject(entry.getKey()), entry.getValue())) {
                        ok = false;
                        break;
                    }
                }
                yield ok;
            }
            case "array" -> {
                if (!value.isJsonArray()) yield false;
                var list = value.getAsJsonArray();
                if (list.size() < number(rule, "minItems")
                        || list.size() > number(rule, "maxItems")) yield false;
                boolean ok = true;
                Set<JsonElement> seen = new HashSet<>();
                for (var e : list) {
                    if (!accepts(rule.getAsJsonObject("items"), e)
                            || (rule.has("uniqueItems") && !seen.add(e))) {
                        ok = false;
                        break;
                    }
                }
                yield ok;
            }
            case "string" ->
                    value.isJsonPrimitive()
                            && value.getAsJsonPrimitive().isString()
                            && (!rule.has("maxLength")
                                    || value.getAsString().length() <= number(rule, "maxLength"))
                            && value.getAsString().matches(string(rule, "pattern"));
            case "integer" ->
                    value.isJsonPrimitive()
                            && value.getAsJsonPrimitive().isNumber()
                            && value.getAsInt() >= number(rule, "minimum")
                            && value.getAsInt() <= number(rule, "maximum");
            case "boolean" -> value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean();
            default -> throw new IllegalStateException("Unsupported bundled rule");
        };
    }
}
