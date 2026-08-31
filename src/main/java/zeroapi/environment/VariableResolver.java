package zeroapi.environment;

import java.util.*;
import java.util.regex.*;

public class VariableResolver {
    private static final Pattern P = Pattern.compile("\\{\\{\\s*([\\w.-]+)\\s*\\}\\}|\\$\\{([\\w.-]+)\\}");
    private final Map<String, String> values = new LinkedHashMap<>();

    public VariableResolver() {
        values.putAll(System.getenv());
    }

    public VariableResolver(Map<String, String> vars) {
        this(vars, true);
    }

    public VariableResolver(Map<String, String> vars, boolean includeSystem) {
        if (vars != null)
            values.putAll(vars);
        if (includeSystem)
            values.putAll(System.getenv());
    }

    public void put(String k, String v) {
        values.put(k, v);
    }

    public Map<String, String> getValues() {
        return Collections.unmodifiableMap(values);
    }

    private String lookup(String key) {
        String value = values.get(key);
        if (value != null)
            return value;
        return System.getenv(key);
    }

    public String resolve(String s) {
        if (s == null)
            return null;
        Matcher m = P.matcher(s);
        StringBuffer b = new StringBuffer();
        while (m.find()) {
            String key = m.group(1) != null ? m.group(1) : m.group(2);
            String v = lookup(key);
            if (v == null) {
                throw new IllegalArgumentException(
                        "Environment variable '" + key + "' is not defined. Checked: system environment and .env file.");
            }
            m.appendReplacement(b, Matcher.quoteReplacement(v));
        }
        m.appendTail(b);
        return b.toString();
    }

    public String resolveVariable(String s) {
        return resolve(s);
    }

    public Object resolveValue(Object v) {
        if (v instanceof String)
            return resolve((String) v);
        if (v instanceof Map<?, ?> m) {
            Map<String, Object> o = new LinkedHashMap<>();
            for (var e : m.entrySet())
                o.put(String.valueOf(e.getKey()), resolveValue(e.getValue()));
            return o;
        }
        if (v instanceof Iterable<?> it) {
            List<Object> o = new ArrayList<>();
            for (Object x : it)
                o.add(resolveValue(x));
            return o;
        }
        return v;
    }

    public static String resolve(String value, Map<String, String> vars) {
        return new VariableResolver(vars, false).resolve(value);
    }
}
