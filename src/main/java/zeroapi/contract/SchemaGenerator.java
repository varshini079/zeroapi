package zeroapi.contract;

import java.util.*;

/** Infers a JSON schema from a representative JSON value. */
public class SchemaGenerator {
    public static Map<String, Object> generate(Object value) {
        return schema(value);
    }

    public static Map<String, Object> generateSchema(Object value) {
        return schema(value);
    }

    public static Map<String, Object> from(Object value) {
        return schema(value);
    }

    public static Map<String, Object> generate(String json) {
        return schema(zeroapi.json.JsonParser.parse(json));
    }

    private static Map<String, Object> schema(Object v) {
        Map<String, Object> s = new LinkedHashMap<>();
        if (v == null) {
            s.put("type", "null");
            return s;
        }
        if (v instanceof Map<?, ?> m) {
            s.put("type", "object");
            Map<String, Object> p = new LinkedHashMap<>();
            for (var e : m.entrySet())
                p.put(String.valueOf(e.getKey()), schema(e.getValue()));
            s.put("properties", p);
            if (!p.isEmpty())
                s.put("required", new ArrayList<>(p.keySet()));
        } else if (v instanceof List<?> l) {
            s.put("type", "array");
            if (!l.isEmpty())
                s.put("items", schema(l.get(0)));
        } else if (v instanceof Boolean)
            s.put("type", "boolean");
        else if (v instanceof Byte || v instanceof Short || v instanceof Integer || v instanceof Long)
            s.put("type", "integer");
        else if (v instanceof Number)
            s.put("type", "number");
        else
            s.put("type", "string");
        return s;
    }
}
