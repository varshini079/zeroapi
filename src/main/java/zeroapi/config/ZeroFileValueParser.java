package zeroapi.config;

import zeroapi.json.JsonParser;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ZeroFileValueParser {
    private ZeroFileValueParser() {
    }

    public static Object parseScalarOrJson(String src) {
        String value = src == null ? "" : src.trim();
        if (value.isEmpty()) {
            return "";
        }
        if (value.matches("\\{\\{\\s*[A-Za-z0-9_.-]+\\s*\\}\\}") || value.matches("\\$\\{[A-Za-z0-9_.-]+\\}")) {
            return value;
        }
        if ((value.startsWith("{") && value.endsWith("}")) || (value.startsWith("[") && value.endsWith("]"))) {
            try {
                return JsonParser.parse(value);
            } catch (RuntimeException ex) {
                throw new IllegalArgumentException("Invalid JSON value: " + value, ex);
            }
        }
        if ("true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value)) {
            return Boolean.parseBoolean(value);
        }
        if (value.matches("-?\\d+")) {
            return Integer.parseInt(value);
        }
        if (value.matches("-?\\d+\\.\\d+")) {
            return Double.parseDouble(value);
        }
        if (value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    public static Map<String, Object> parseSimpleHeaderMap(String raw) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (raw == null || raw.isBlank()) {
            return out;
        }
        for (String part : raw.split(",")) {
            String item = part.trim();
            if (item.isEmpty()) {
                continue;
            }
            int idx = item.indexOf(':');
            if (idx > 0) {
                out.put(item.substring(0, idx).trim(), item.substring(idx + 1).trim());
            }
        }
        return out;
    }
}
