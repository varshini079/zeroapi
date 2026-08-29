package zeroapi.config;

import zeroapi.json.JsonParser;
import zeroapi.model.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class TestFileLoader {
    private TestFileLoader() {
    }

    public static ApiTest load(String file) throws IOException {
        return load(Path.of(file));
    }

    public static ApiTest loadTest(String file) throws IOException {
        return load(file);
    }

    public static ApiTest load(Path p) throws IOException {
        String text = Files.readString(p);
        if (p.toString().toLowerCase(Locale.ROOT).endsWith(".zero") || looksLikeZero(text))
            return ZeroFileLoader.load(p).stream().findFirst().orElseThrow(() -> new IllegalArgumentException("No request found in " + p));
        if (p.toString().toLowerCase(Locale.ROOT).endsWith(".curl") || looksLikeCurl(text))
            return CurlFileLoader.load(p).stream().findFirst().orElseThrow(() -> new IllegalArgumentException("No curl command found in " + p));
        return fromMap(JsonParser.parseObject(text));
    }

    public static ApiTest load(Reader r) throws IOException {
        StringBuilder b = new StringBuilder();
        char[] c = new char[4096];
        for (int n; (n = r.read(c)) >= 0;)
            b.append(c, 0, n);
        return fromMap(JsonParser.parseObject(b.toString()));
    }

    @SuppressWarnings("unchecked")
    public static ApiTest fromMap(Map<String, Object> m) {
        ApiTest t = new ApiTest();
        t.setName(str(m, "name", str(m, "title", "API test")));
        String requestId = str(m, "requestId", str(m, "REQUEST-ID", str(m, "request_id", "")));
        if (!requestId.isBlank())
            t.setRequestId(requestId);
        else if (m.get("request") instanceof Map<?, ?> rm && rm.containsKey("requestId"))
            t.setRequestId(String.valueOf(rm.get("requestId")));
        Map<String, Object> rm = map(m.get("request"));
        if (rm.isEmpty())
            rm = m;
        t.setRequest(request(rm));
        Map<String, Object> cm = map(m.get("contract"));
        if (cm.isEmpty())
            cm = map(m.get("expected"));
        if (cm.isEmpty())
            cm = map(m.get("expect"));
        if (cm.isEmpty())
            cm = m;
        t.setContract(contract(cm));
        if (m.get("assertions") instanceof Map<?, ?> a)
            t.setAssertions((Map<String, Object>) a);
        return t;
    }

    static ApiRequest request(Map<String, Object> m) {
        ApiRequest r = new ApiRequest(str(m, "method", str(m, "httpMethod", "GET")), str(m, "url", str(m, "uri", "")));
        Map<String, Object> headers = map(m.get("headers"));
        if (headers.isEmpty())
            headers = map(m.get("header"));
        copyStrings(headers, r.getHeaders());
        copyStrings(map(m.get("query")), r.getQueryParams());
        copyStrings(map(m.get("queryParams")), r.getQueryParams());
        copyStrings(map(m.get("path")), r.getPathParams());
        copyStrings(map(m.get("pathParams")), r.getPathParams());
        if (m.containsKey("body"))
            r.setBody(m.get("body"));
        if (m.get("auth") instanceof Map<?, ?> a)
            r.setAuth((Map<String, Object>) a);
        return r;
    }

    // private static void copyHeaders(Object headersValue, Map<String, String> target) {
    //     if (headersValue instanceof Map<?, ?> map) {
    //         copyStrings(map, target);
    //     } else if (headersValue instanceof Iterable<?> list) {
    //         for (Object item : list) {
    //             if (item instanceof Map<?, ?> mapItem) {
    //                 copyStrings(mapItem, target);
    //             }
    //         }
    //     }
    // }

    static ContractConfig contract(Map<String, Object> m) {
        ContractConfig c = new ContractConfig();
        Map<String, Object> response = map(m.get("response"));
        if (!response.isEmpty()) {
            Map<String, Object> merged = new LinkedHashMap<>(m);
            merged.putAll(response);
            if (response.containsKey("body") && !response.containsKey("expectedBody"))
                merged.put("expectedBody", response.get("body"));
            m = merged;
        }
        Object statuses = m.get("expectedStatus");
        if (statuses == null)
            statuses = m.get("expectedStatuses");
        if (statuses == null)
            statuses = m.get("status");
        if (statuses == null)
            statuses = m.get("statusCode");
        Set<Integer> s = new LinkedHashSet<>();
        if (statuses instanceof Number)
            n(s, statuses);
        else if (statuses instanceof Iterable<?> it)
            for (Object x : it)
                n(s, x);
        else if (statuses != null)
            try {
                s.add(Integer.parseInt(String.valueOf(statuses)));
            } catch (Exception ignored) {
            }
        c.setExpectedStatuses(s);
        if (m.get("requestSchema") instanceof Map<?, ?> x)
            c.setRequestSchema((Map<String, Object>) x);
        if (m.get("responseSchema") instanceof Map<?, ?> x)
            c.setResponseSchema((Map<String, Object>) x);
        if (m.get("schema") instanceof Map<?, ?> x)
            c.setResponseSchema((Map<String, Object>) x);
        if (m.containsKey("expectedBody"))
            c.setExpectedBody(m.get("expectedBody"));
        if (m.get("strictSchema") instanceof Boolean)
            b(c, m.get("strictSchema"));
        Map<String, Object> rh = map(m.get("requiredHeaders"));
        if (rh.isEmpty())
            rh = map(m.get("requiredRequestHeaders"));
        copyStrings(rh, c.getRequiredRequestHeaders());
        copyStrings(map(m.get("responseHeaders")), c.getExpectedResponseHeaders());
        return c;
    }

    private static void n(Set<Integer> s, Object x) {
        try {
            s.add(((Number) x).intValue());
        } catch (Exception e) {
            try {
                s.add(Integer.parseInt(String.valueOf(x)));
            } catch (Exception ignored) {
            }
        }
    }

    private static void b(ContractConfig c, Object x) {
        c.setStrictSchema((Boolean) x);
    }

    static String str(Map<String, Object> m, String k, String d) {
        return m.get(k) == null ? d : String.valueOf(m.get(k));
    }

    static Map<String, Object> map(Object x) {
        return x instanceof Map<?, ?> ? (Map<String, Object>) x : Collections.emptyMap();
    }

    static boolean looksLikeZero(String text) {
        if (text == null)
            return false;
        String trimmed = text.trim();
        return trimmed.startsWith("AUTH:") || trimmed.startsWith("BASE_URL:") || trimmed.startsWith("REQUEST:")
                || trimmed.contains("\nREQUEST:") || trimmed.contains("\r\nREQUEST:");
    }

    static boolean looksLikeCurl(String text) {
        if (text == null)
            return false;
        String trimmed = text.trim();
        return trimmed.toLowerCase(Locale.ROOT).startsWith("curl ") || trimmed.toLowerCase(Locale.ROOT).startsWith("curl\n")
                || trimmed.toLowerCase(Locale.ROOT).contains("\ncurl ") || trimmed.toLowerCase(Locale.ROOT).contains("\r\ncurl ");
    }

    static void copyStrings(Map<String, Object> from, Map<String, String> to) {
        from.forEach((k, v) -> to.put(k, String.valueOf(v)));
    }
}
