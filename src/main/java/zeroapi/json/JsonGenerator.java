package zeroapi.json;

import java.io.IOException;

/** Streams JSON output for Java values and JsonNode trees. */
public final class JsonGenerator {
    private JsonGenerator() {
    }

    /** Serializes a value to compact JSON. */
    public static String toJson(Object value) {
        return JsonWriter.write(value);
    }

    /** Serializes a JsonNode to compact JSON. */
    public static String toJson(JsonNode node) {
        return JsonWriter.write(node == null ? null : node.toJava());
    }

    /** Writes a value with indentation for easier debug output. */
    public static String pretty(Object value) {
        return JsonWriter.pretty(value);
    }

    /** Writes a value to an Appendable target. */
    public static void write(Object value, Appendable out) throws IOException {
        out.append(toJson(value));
    }
}
