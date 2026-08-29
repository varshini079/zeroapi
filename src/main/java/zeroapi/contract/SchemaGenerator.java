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
        if (v instanceof Map<?, ?> m && isSchemaLike(m)) {
            Map<String, Object> normalized = new LinkedHashMap<>();
            for (var e : m.entrySet()) {
                Object value = e.getValue();
                if (value instanceof Map<?, ?> nested && isSchemaLike(nested))
                    normalized.put(String.valueOf(e.getKey()), schema(nested));
                else if (value instanceof Map<?, ?> nested)
                    normalized.put(String.valueOf(e.getKey()), schema(nested));
                else
                    normalized.put(String.valueOf(e.getKey()), value);
            }
            return normalized;
        }

        if (v instanceof Map<?, ?> m && m.size() == 1 && m.containsKey("data")) {
            Object data = m.get("data");
            if (data instanceof Map<?, ?> || data instanceof List<?>) {
                return schema(data);
            }
        }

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

    private static boolean isSchemaLike(Map<?, ?> map) {
        return map.containsKey("type")
                || map.containsKey("properties")
                || map.containsKey("required")
                || map.containsKey("items")
                || map.containsKey("enum")
                || map.containsKey("anyOf")
                || map.containsKey("oneOf");
    }
}
