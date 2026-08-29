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
        this();
        if (vars != null)
            values.putAll(vars);
    }

    public VariableResolver(Map<String, String> vars, boolean includeSystem) {
        if (includeSystem)
            values.putAll(System.getenv());
        if (vars != null)
            values.putAll(vars);
    }

    public void put(String k, String v) {
        values.put(k, v);
    }

    public Map<String, String> getValues() {
        return Collections.unmodifiableMap(values);
    }

    public String resolve(String s) {
        if (s == null)
            return null;
        Matcher m = P.matcher(s);
        StringBuffer b = new StringBuffer();
        while (m.find()) {
            String key = m.group(1) != null ? m.group(1) : m.group(2);
            String v = values.get(key);
            if (v == null)
                v = System.getenv(key);
            if (v == null)
                v = m.group(0);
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
