package zeroapi.json;

import java.io.IOException;
import java.io.Reader;
import java.util.List;
import java.util.Map;

/** Facade over the default JSON parser implementation. */
public final class JsonParser {
    private static final ReaderBasedJsonParser DEFAULT = new ReaderBasedJsonParser();

    /** Parses a JSON string into a Java value. */
    public static Object parse(String text) {
        return DEFAULT.parse(text);
    }

    /** Parses a JSON string into a Java value and returns it as a value object. */
    public static Object parseValue(String text) {
        return parse(text);
    }

    /** Parses a JSON object from text and enforces object-only output. */
    public static Map<String, Object> parseObject(String text) {
        Object value = parse(text);
        if (!(value instanceof Map<?, ?> map)) {
            throw new JsonParseException("Expected JSON object");
        }
        @SuppressWarnings("unchecked") Map<String, Object> result = (Map<String, Object>) map;
        return result;
    }

    /** Parses a JSON array from text and enforces array-only output. */
    public static List<Object> parseArray(String text) {
        Object value = parse(text);
        if (!(value instanceof List<?> list)) {
            throw new JsonParseException("Expected JSON array");
        }
        @SuppressWarnings("unchecked") List<Object> result = (List<Object>) list;
        return result;
    }

    /** Parses a JSON string into a JsonNode tree model. */
    public static JsonNode parseTree(String text) {
        return JsonNode.fromValue(parse(text));
    }

    /** Parses a JSON document from a Reader. */
    public static Object parse(Reader reader) throws IOException {
        return DEFAULT.parse(reader);
    }

    /** Default constructor kept for compatibility. */
    public JsonParser() {
    }
}
