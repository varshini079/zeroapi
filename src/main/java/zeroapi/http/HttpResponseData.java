package zeroapi.http;

import zeroapi.json.JsonNode;
import zeroapi.json.JsonParser;
import java.net.http.*;
import java.util.*;

public class HttpResponseData {
    private final int statusCode;
    private final Map<String, List<String>> headers;
    private final String body;
    private final long durationMs;

    public HttpResponseData(int s, Map<?, ?> h, String b) {
        this(s, h, b, 0);
    }

    public HttpResponseData(int s, Map<?, ?> h, String b, long d) {
        statusCode = s;
        headers = normalize(h);
        body = b == null ? "" : b;
        durationMs = d;
    }

    public HttpResponseData(HttpResponse<String> r, long d) {
        this(r.statusCode(), r.headers().map(), r.body(), d);
    }

    public int getStatusCode() {
        return statusCode;
    }

    public int status() {
        return statusCode;
    }

    public Map<String, List<String>> getHeaders() {
        return headers;
    }

    public String getBody() {
        return body;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public String header(String name) {
        for (var e : headers.entrySet())
            if (e.getKey().equalsIgnoreCase(name) && !e.getValue().isEmpty())
                return e.getValue().get(0);
        return null;
    }

    private static Map<String, List<String>> normalize(Map<?, ?> source) {
        Map<String, List<String>> out = new LinkedHashMap<>();
        if (source != null)
            for (var e : source.entrySet()) {
                List<String> values = new ArrayList<>();
                if (e.getValue() instanceof Iterable<?> it)
                    for (Object v : it)
                        values.add(String.valueOf(v));
                else if (e.getValue() != null)
                    values.add(String.valueOf(e.getValue()));
                out.put(String.valueOf(e.getKey()), values);
            }
        return out;
    }

    public Object json() {
        try {
            return JsonParser.parse(body);
        } catch (RuntimeException e) {
            return null;
        }
    }

    public JsonNode jsonNode() {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            return JsonNode.fromValue(JsonParser.parse(body));
        } catch (RuntimeException e) {
            return null;
        }
    }
}
