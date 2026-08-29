package zeroapi.json;

import java.lang.reflect.Array;
import java.util.*;

/** JSON serializer supporting the value types produced by JsonParser. */
public final class JsonWriter {
    public JsonWriter() {
    }

    public static String write(Object value) {
        StringBuilder b = new StringBuilder();
        write(value, b);
        return b.toString();
    }

    public static String stringify(Object value) {
        return write(value);
    }

    public static String pretty(Object value) {
        return pretty(value, 2);
    }

    public static String pretty(Object value, int spaces) {
        StringBuilder b = new StringBuilder();
        write(value, b, 0, Math.max(0, spaces));
        return b.toString();
    }

    private static void write(Object v, StringBuilder b) {
        if (v == null)
            b.append("null");
        else if (v instanceof String || v instanceof Character)
            quote(v.toString(), b);
        else if (v instanceof Boolean || v instanceof Number)
            b.append(number(v));
        else if (v instanceof Map) {
            b.append('{');
            boolean first = true;
            for (Object e0 : ((Map<?, ?>) v).entrySet()) {
                Map.Entry<?, ?> e = (Map.Entry<?, ?>) e0;
                if (!first)
                    b.append(',');
                first = false;
                quote(String.valueOf(e.getKey()), b);
                b.append(':');
                write(e.getValue(), b);
            }
            b.append('}');
        } else if (v instanceof Iterable) {
            b.append('[');
            boolean f = true;
            for (Object x : (Iterable<?>) v) {
                if (!f)
                    b.append(',');
                f = false;
                write(x, b);
            }
            b.append(']');
        } else if (v.getClass().isArray()) {
            b.append('[');
            for (int i = 0; i < Array.getLength(v); i++) {
                if (i > 0)
                    b.append(',');
                write(Array.get(v, i), b);
            }
            b.append(']');
        } else
            quote(v.toString(), b);
    }

    private static void write(Object v, StringBuilder b, int level, int indent) {
        if (!(v instanceof Map || v instanceof Iterable)) {
            write(v, b);
            return;
        }
        if (v instanceof Map m) {
            b.append('{');
            if (!m.isEmpty()) {
                int i = 0;
                for (Object e0 : m.entrySet()) {
                    Map.Entry<?, ?> e = (Map.Entry<?, ?>) e0;
                    if (i++ > 0)
                        b.append(',');
                    b.append('\n');
                    tabs(b, level + 1, indent);
                    quote(String.valueOf(e.getKey()), b);
                    b.append(": ");
                    write(e.getValue(), b, level + 1, indent);
                }
                b.append('\n');
                tabs(b, level, indent);
            }
            b.append('}');
        } else {
            b.append('[');
            List<Object> l = new ArrayList<>();
            for (Object x : (Iterable<?>) v)
                l.add(x);
            for (int i = 0; i < l.size(); i++) {
                if (i > 0)
                    b.append(',');
                b.append('\n');
                tabs(b, level + 1, indent);
                write(l.get(i), b, level + 1, indent);
            }
            if (!l.isEmpty()) {
                b.append('\n');
                tabs(b, level, indent);
            }
            b.append(']');
        }
    }

    private static String number(Object n) {
        if (n instanceof Double d && (d.isNaN() || d.isInfinite())
                || n instanceof Float f && (f.isNaN() || f.isInfinite()))
            return "null";
        return n.toString();
    }

    private static void quote(String s, StringBuilder b) {
        b.append('"');
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\b' -> b.append("\\b");
                case '\f' -> b.append("\\f");
                case '\n' -> b.append("\\n");
                case '\r' -> b.append("\\r");
                case '\t' -> b.append("\\t");
                default -> {
                    if (c < 32)
                        b.append(String.format("\\u%04x", (int) c));
                    else
                        b.append(c);
                }
            }
        }
        b.append('"');
    }

    private static void tabs(StringBuilder b, int n, int indent) {
        b.append(" ".repeat(n * indent));
    }
}
