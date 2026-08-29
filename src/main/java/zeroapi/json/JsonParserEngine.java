package zeroapi.json;

import java.io.IOException;
import java.io.Reader;

/** Common contract for JSON parsing engines. */
public interface JsonParserEngine {
    /** Parses a JSON string into a Java value. */
    Object parse(String json);

    /** Parses JSON from a reader into a Java value. */
    Object parse(Reader reader) throws IOException;

    /** Parses a JSON string into a JsonNode tree. */
    default JsonNode parseTree(String json) {
        return JsonNode.fromValue(parse(json));
    }

    /** Parses JSON from a reader into a JsonNode tree. */
    default JsonNode parseTree(Reader reader) throws IOException {
        return JsonNode.fromValue(parse(reader));
    }
}
