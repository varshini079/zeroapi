package zeroapi.json;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Tree representation for parsed JSON values. */
public abstract class JsonNode {
    /** Creates a JsonNode from a Java value. */
    public static JsonNode fromValue(Object value) {
        if (value == null) {
            return new NullNode();
        }
        if (value instanceof Map<?, ?> map) {
            ObjectNode object = new ObjectNode();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                object.set(String.valueOf(entry.getKey()), fromValue(entry.getValue()));
            }
            return object;
        }
        if (value instanceof Iterable<?> list) {
            ArrayNode array = new ArrayNode();
            for (Object item : list) {
                array.add(fromValue(item));
            }
            return array;
        }
        if (value instanceof String s) {
            return new StringNode(s);
        }
        if (value instanceof Number n) {
            return new NumberNode(n);
        }
        if (value instanceof Boolean b) {
            return new BooleanNode(b);
        }
        return new StringNode(String.valueOf(value));
    }

    /** Returns the JsonNode type name. */
    public abstract String type();

    /** Converts the node back into a simple Java value. */
    public abstract Object toJava();

    /** Returns the underlying text when this node is a string. */
    public String asText() {
        return toJava() == null ? null : String.valueOf(toJava());
    }

    /** Returns the numeric value when this node is a number. */
    public Number asNumber() {
        Object value = toJava();
        return value instanceof Number number ? number : null;
    }

    /** Returns the value as an object when this node is an object. */
    public Map<String, JsonNode> asObject() {
        return this instanceof ObjectNode object ? object.values : null;
    }

    /** Returns the values as a list when this node is an array. */
    public List<JsonNode> asArray() {
        return this instanceof ArrayNode array ? array.values : null;
    }

    /** Returns a direct property from an object node. */
    public JsonNode get(String field) {
        if (field == null || !(this instanceof ObjectNode object)) {
            return null;
        }
        return object.values.get(field);
    }

    /** Returns a nested property using dot notation, such as "user.profile.name". */
    public JsonNode path(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }

        JsonNode current = this;
        for (String part : path.split("\\.")) {
            if (part == null || part.isEmpty()) {
                continue;
            }
            if (current == null || !(current instanceof ObjectNode object)) {
                return null;
            }
            current = object.values.get(part);
        }
        return current;
    }

    /** Simple object node. */
    public static final class ObjectNode extends JsonNode {
        private final Map<String, JsonNode> values = new LinkedHashMap<>();

        /** Sets a property on the object. */
        public void set(String key, JsonNode value) {
            values.put(key, value);
        }

        @Override
        public String type() {
            return "object";
        }

        @Override
        public Object toJava() {
            Map<String, Object> map = new LinkedHashMap<>();
            for (Map.Entry<String, JsonNode> entry : values.entrySet()) {
                map.put(entry.getKey(), entry.getValue().toJava());
            }
            return map;
        }
    }

    /** Simple array node. */
    public static final class ArrayNode extends JsonNode {
        private final List<JsonNode> values = new ArrayList<>();

        /** Appends a value to the array. */
        public void add(JsonNode value) {
            values.add(value);
        }

        @Override
        public String type() {
            return "array";
        }

        @Override
        public Object toJava() {
            List<Object> list = new ArrayList<>();
            for (JsonNode value : values) {
                list.add(value.toJava());
            }
            return list;
        }
    }

    /** String node. */
    public static final class StringNode extends JsonNode {
        private final String value;

        public StringNode(String value) {
            this.value = value;
        }

        @Override
        public String type() {
            return "string";
        }

        @Override
        public Object toJava() {
            return value;
        }
    }

    /** Number node. */
    public static final class NumberNode extends JsonNode {
        private final Number value;

        public NumberNode(Number value) {
            this.value = value;
        }

        @Override
        public String type() {
            return value instanceof Integer || value instanceof Long || value instanceof Short || value instanceof Byte ? "integer" : "number";
        }

        @Override
        public Object toJava() {
            return value;
        }
    }

    /** Boolean node. */
    public static final class BooleanNode extends JsonNode {
        private final boolean value;

        public BooleanNode(boolean value) {
            this.value = value;
        }

        @Override
        public String type() {
            return "boolean";
        }

        @Override
        public Object toJava() {
            return value;
        }
    }

    /** Null node. */
    public static final class NullNode extends JsonNode {
        @Override
        public String type() {
            return "null";
        }

        @Override
        public Object toJava() {
            return null;
        }
    }
}
