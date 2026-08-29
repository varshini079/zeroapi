package zeroapi.model;

import java.util.Locale;

public class ValidationError {
    private final String path, message, type;
    private final Object expected, actual;

    public ValidationError(String path, String message) {
        this(path, message, null, null, null);
    }

    public ValidationError(String path, String message, String type, Object expected, Object actual) {
        this.path = path;
        this.message = message;
        this.type = type;
        this.expected = expected;
        this.actual = actual;
    }

    public String getPath() {
        return path;
    }

    public String getMessage() {
        return message;
    }

    public String getType() {
        return type;
    }

    public Object getExpected() {
        return expected;
    }

    public Object getActual() {
        return actual;
    }

    public String displayPath() {
        String p = path == null ? "$" : path.trim();
        if (p.isEmpty())
            return "$";
        p = p.replace("request.body", "$")
                .replace("response.body", "$")
                .replace("request.", "$")
                .replace("response.", "$")
                .replace("body.", "")
                .replace("body", "$")
                .replace("headers.", "$.headers.");
        if (!p.startsWith("$"))
            p = "$." + p;
        p = p.replace("[", ".").replace("]", "");
        while (p.contains(".."))
            p = p.replace("..", ".");
        return p;
    }

    @Override
    public String toString() {
        String p = displayPath();
        if ("type".equals(type) || "enum".equals(type) || "pattern".equals(type) || "constraint".equals(type)
                || "status".equals(type) || "header".equals(type)) {
            StringBuilder s = new StringBuilder();
            s.append("Path: ").append(p).append('\n');
            if (expected != null) {
                s.append("Expected: ").append(formatValue(expected)).append('\n');
            }
            if (actual != null) {
                s.append("Actual: ").append(formatValue(actual));
            } else {
                s.append("Actual: null");
            }
            return s.toString();
        }
        if ("additionalProperties".equals(type) || "Unexpected property".equalsIgnoreCase(message)) {
            return "Path: " + p + "\nProblem: unexpected property";
        }
        if ("required".equals(type) || message != null && message.toLowerCase(Locale.ROOT).contains("missing")) {
            return "Path: " + p + "\nProblem: missing required field";
        }
        StringBuilder out = new StringBuilder();
        if (p != null && !p.isEmpty())
            out.append("Path: ").append(p).append('\n');
        if (message != null && !message.isBlank())
            out.append(message);
        return out.toString().trim();
    }

    private static String formatValue(Object v) {
        if (v == null)
            return "null";
        if (v instanceof String)
            return String.valueOf(v);
        if (v instanceof Number || v instanceof Boolean)
            return String.valueOf(v);
        return String.valueOf(v);
    }
}
