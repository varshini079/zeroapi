package zeroapi.http;

import zeroapi.auth.*;
import zeroapi.environment.VariableResolver;
import zeroapi.json.JsonWriter;
import zeroapi.model.ApiRequest;
import zeroapi.model.TimeoutConfig;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class HttpRequestBuilder {
    public HttpRequest build(ApiRequest r) {
        return build(r, new VariableResolver(), r.getTimeout());
    }

    public HttpRequest build(ApiRequest r, VariableResolver vars) {
        return build(r, vars, r.getTimeout());
    }

    public HttpRequest build(ApiRequest r, VariableResolver vars, TimeoutConfig timeout) {
        String url = vars.resolve(r.getUrl());
        for (var e : r.getPathParams().entrySet()) {
            String v = enc(vars.resolve(e.getValue()));
            url = url.replace("{" + e.getKey() + "}", v).replace(":" + e.getKey(), v);
        }
        if (!r.getQueryParams().isEmpty()) {
            StringJoiner q = new StringJoiner("&");
            r.getQueryParams().forEach((k, v) -> q.add(enc(vars.resolve(k)) + "=" + enc(vars.resolve(v))));
            url += (url.contains("?") ? "&" : "?") + q;
        }
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url));
        if (timeout != null && !timeout.isInfinite()) {
            b.timeout(timeout.toDuration());
        }
        r.getHeaders().forEach((k, v) -> b.header(vars.resolve(k), vars.resolve(v)));
        if (r.getAuth() != null) {
            applyAuth(b, r.getAuth(), vars);
        }
        String body = r.getBody() == null ? null
                : (r.getBody() instanceof String ? vars.resolve((String) r.getBody())
                        : JsonWriter.write(vars.resolveValue(r.getBody())));
        if (body != null && !has(r.getHeaders(), "Content-Type"))
            b.header("Content-Type", "application/json");
        HttpRequest.BodyPublisher pub = body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8);
        String m = normalizeMethod(r.getMethod());
        if (m.equals("GET") || m.equals("HEAD")) {
            return b.method(m, HttpRequest.BodyPublishers.noBody()).build();
        }
        return b.method(m, pub).build();
    }

    private static String normalizeMethod(String method) {
        if (method == null) {
            return "GET";
        }
        String normalized = method.trim();
        return normalized.isEmpty() ? "GET" : normalized.toUpperCase(Locale.ROOT);
    }

    private static boolean has(Map<String, String> m, String k) {
        return m.keySet().stream().anyMatch(x -> x.equalsIgnoreCase(k));
    }

    @SuppressWarnings("unchecked")
    static void applyAuth(HttpRequest.Builder b, Map<String, Object> a, VariableResolver v) {
        String t = normalizeType(String.valueOf(a.getOrDefault("type", "")));
        if (t.equals("basic"))
            new BasicAuthHandler(v.resolve(String.valueOf(a.getOrDefault("username", ""))),
                    v.resolve(String.valueOf(a.getOrDefault("password", "")))).apply(b);
        else if (t.equals("bearer")) {
            String accessToken = v.resolve(String.valueOf(a.getOrDefault("accessToken", a.getOrDefault("token", ""))));
            if (!accessToken.isBlank())
                new BearerAuthHandler(accessToken).apply(b);
        } else if (isOAuthType(t)) {
            new OAuthAuthHandler(a, v).apply(b);
        } else if (t.equals("apikey"))
            new ApiKeyAuthHandler(String.valueOf(a.getOrDefault("name", a.getOrDefault("key", "X-API-Key"))),
                    v.resolve(String.valueOf(a.getOrDefault("value", "")))).apply(b);
        else if (a.containsKey("header"))
            b.header(String.valueOf(a.get("header")), v.resolve(String.valueOf(a.getOrDefault("value", ""))));
        else if (a.containsKey("key"))
            b.header(String.valueOf(a.get("key")), v.resolve(String.valueOf(a.getOrDefault("value", ""))));
    }

    private static String normalizeType(String type) {
        if (type == null)
            return "";
        return type.trim().toLowerCase(Locale.ROOT)
                .replace(" ", "")
                .replace("_", "")
                .replace("-", "")
                .replace(".", "");
    }

    private static boolean isOAuthType(String type) {
        return "oauth".equals(type) || "oauth2".equals(type) || "oauth20".equals(type);
    }

    static String enc(String s) {
        try {
            return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8).replace("+", "%20");
        } catch (Exception e) {
            return s;
        }
    }
}
