package zeroapi.contract;

import zeroapi.http.HttpResponseData;
import zeroapi.model.*;
import java.util.*;
import java.util.regex.*;

public class ContractValidator {
    public List<ValidationError> validateRequest(ApiRequest r, ContractConfig c) {
        List<ValidationError> e = new ArrayList<>();
        if (c == null)
            return e;
        for (var h : c.getRequiredRequestHeaders().entrySet()) {
            String got = null;
            for (var actual : r.getHeaders().entrySet())
                if (actual.getKey().equalsIgnoreCase(h.getKey())) {
                    got = actual.getValue();
                    break;
                }
            boolean suppliedByAuth = got == null && h.getKey().equalsIgnoreCase("Authorization") && r.getAuth() != null;
            if (got == null && !suppliedByAuth)
                e.add(new ValidationError("request.headers." + h.getKey(), "Required header is missing", "required",
                        h.getValue(), null));
            else if (got != null && h.getValue() != null && !h.getValue().isEmpty() && !got.equals(h.getValue()))
                e.add(new ValidationError("request.headers." + h.getKey(), "Header value does not match", "header",
                        h.getValue(), got));
        }
        if (c.getRequestSchema() != null) {
            e.addAll(validateSchema(r.getBody(), c.getRequestSchema(), "request.body"));
            if (c.isStrictSchema())
                e.addAll(unexpectedProperties(r.getBody(), c.getRequestSchema(), "request.body"));
        }
        return e;
    }

    public List<ValidationError> validateResponse(HttpResponseData r, ContractConfig c) {
        List<ValidationError> e = new ArrayList<>();
        if (c == null)
            return e;
        if (r != null && c.getExpectedStatuses().isEmpty()) {
            if (r.getStatusCode() < 200 || r.getStatusCode() >= 300)
                e.add(new ValidationError("response.status", "Unexpected response status", "status",
                        "2xx", r.getStatusCode()));
        } else if (r != null && !c.getExpectedStatuses().isEmpty() && !c.getExpectedStatuses().contains(r.getStatusCode())) {
            e.add(new ValidationError("response.status", "Unexpected response status", "status",
                    c.getExpectedStatuses(), r.getStatusCode()));
        }
        if (r == null)
            return e;
        for (var h : c.getExpectedResponseHeaders().entrySet()) {
            String got = r.header(h.getKey());
            if (got == null)
                e.add(new ValidationError("response.headers." + h.getKey(), "Required response header is missing",
                        "required", h.getValue(), null));
            else if (h.getValue() != null && !h.getValue().isEmpty() && !got.equals(h.getValue()))
                e.add(new ValidationError("response.headers." + h.getKey(), "Response header does not match", "header",
                        h.getValue(), got));
        }
        Object body = r.json();
        if (c.getResponseSchema() != null) {
            e.addAll(validateSchema(body, c.getResponseSchema(), "response.body"));
            if (c.isStrictSchema())
                e.addAll(unexpectedProperties(body, c.getResponseSchema(), "response.body"));
        }
        if (c.getExpectedBody() != null && !Objects.equals(c.getExpectedBody(), body))
            e.add(new ValidationError("response.body", "Response body does not match expected body", "body",
                    c.getExpectedBody(), body));
        return e;
    }

    private static List<ValidationError> unexpectedProperties(Object value, Map<String, Object> schema, String path) {
        List<ValidationError> e = new ArrayList<>();
        if (value instanceof Map<?, ?> m && schema.get("properties") instanceof Map<?, ?> p) {
            Set<String> known = new HashSet<>();
            for (Object key : p.keySet())
                known.add(String.valueOf(key));
            for (Object key : m.keySet())
                if (!known.contains(String.valueOf(key)))
                    e.add(new ValidationError(path + "." + key, "Unexpected property", "additionalProperties", false,
                            m.get(key)));
            for (Object key : p.keySet())
                if (m.containsKey(key) && p.get(key) instanceof Map<?, ?> child)
                    e.addAll(unexpectedProperties(m.get(key), cast(child), path + "." + key));
        }
        if (value instanceof List<?> l && schema.get("items") instanceof Map<?, ?> item)
            for (int i = 0; i < l.size(); i++)
                e.addAll(unexpectedProperties(l.get(i), cast(item), path + "[" + i + "]"));
        return e;
    }

    public List<ValidationError> validate(ApiRequest req, HttpResponseData res, ContractConfig c) {
        List<ValidationError> x = validateRequest(req, c);
        if (res != null)
            x.addAll(validateResponse(res, c));
        return x;
    }

    public static List<ValidationError> validateSchema(Object value, Map<String, Object> schema, String path) {
        List<ValidationError> e = new ArrayList<>();
        if (schema == null)
            return e;
        String type = schema.get("type") == null ? null : String.valueOf(schema.get("type"));
        boolean ok = switch (type == null ? "" : type) {
            case "object" -> value instanceof Map;
            case "array" -> value instanceof List;
            case "string" -> value instanceof String;
            case "integer" -> value instanceof Number && ((Number) value).doubleValue() % 1 == 0;
            case "number" -> value instanceof Number;
            case "boolean" -> value instanceof Boolean;
            case "null" -> value == null;
            default -> true;
        };
        if (!ok) {
            e.add(new ValidationError(path, "Expected type " + type, "type", type, value));
            return e;
        }
        if (value instanceof Map<?, ?> m) {
            Object req = schema.get("required");
            if (req instanceof Iterable<?> it)
                for (Object k : it)
                    if (!m.containsKey(String.valueOf(k)))
                        e.add(new ValidationError(path + "." + k, "Required property is missing", "required", k, null));
            if (schema.get("properties") instanceof Map<?, ?> p)
                for (var x : p.entrySet())
                    if (m.containsKey(x.getKey()) && x.getValue() instanceof Map<?, ?>)
                        e.addAll(validateSchema(m.get(x.getKey()), cast(x.getValue()), path + "." + x.getKey()));
        }
        if (value instanceof List<?> l && schema.get("items") instanceof Map<?, ?> i)
            for (int n = 0; n < l.size(); n++)
                e.addAll(validateSchema(l.get(n), cast(i), path + "[" + n + "]"));
        if (schema.get("enum") instanceof Iterable<?> it && !contains(it, value))
            e.add(new ValidationError(path, "Value is not in enum", "enum", schema.get("enum"), value));
        if (value instanceof String s) {
            if (schema.get("pattern") != null
                    && !Pattern.compile(String.valueOf(schema.get("pattern"))).matcher(s).find())
                e.add(new ValidationError(path, "String does not match pattern", "pattern", schema.get("pattern"), s));
            checkNum(e, schema.get("minLength"), s.length(), path, "minimum length");
            checkNum(e, schema.get("maxLength"), s.length(), path, "maximum length");
        }
        if (value instanceof Number n) {
            checkNum(e, schema.get("minimum"), n.doubleValue(), path, "minimum");
            checkNum(e, schema.get("maximum"), n.doubleValue(), path, "maximum");
        }
        return e;
    }

    private static boolean contains(Iterable<?> i, Object v) {
        for (Object x : i)
            if (Objects.equals(x, v))
                return true;
        return false;
    }

    private static void checkNum(List<ValidationError> e, Object x, double v, String p, String msg) {
        if (x instanceof Number n && ((msg.startsWith("minimum") && v < n.doubleValue())
                || (msg.startsWith("maximum") && v > n.doubleValue())))
            e.add(new ValidationError(p, msg, "constraint", x, v));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> cast(Object x) {
        return (Map<String, Object>) x;
    }
}
