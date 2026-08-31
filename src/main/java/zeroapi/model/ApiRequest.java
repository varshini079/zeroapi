package zeroapi.model;

import java.util.*;

public class ApiRequest {
    private String method = "GET", url;
    private final Map<String, String> headers = new LinkedHashMap<>(), queryParams = new LinkedHashMap<>(),
            pathParams = new LinkedHashMap<>();
    private Object body;
    private Map<String, Object> auth;
    private TimeoutConfig timeout;

    public ApiRequest() {
    }

    public ApiRequest(String method, String url) {
        this.method = method;
        this.url = url;
    }

    public ApiRequest(String method, String url, Map<String, String> headers, Object body) {
        this(method, url);
        if (headers != null)
            this.headers.putAll(headers);
        this.body = body;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String v) {
        if (v != null)
            method = v.toUpperCase(Locale.ROOT);
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String v) {
        url = v;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public Map<String, String> getQueryParams() {
        return queryParams;
    }

    public Map<String, String> getPathParams() {
        return pathParams;
    }

    public void setHeaders(Map<String, String> v) {
        headers.clear();
        if (v != null)
            headers.putAll(v);
    }

    public void setQueryParams(Map<String, String> v) {
        queryParams.clear();
        if (v != null)
            queryParams.putAll(v);
    }

    public void setPathParams(Map<String, String> v) {
        pathParams.clear();
        if (v != null)
            pathParams.putAll(v);
    }

    public Object getBody() {
        return body;
    }

    public void setBody(Object b) {
        body = b;
    }

    public Map<String, Object> getAuth() {
        return auth;
    }

    public void setAuth(Map<String, Object> a) {
        auth = a;
    }

    public TimeoutConfig getTimeout() {
        return timeout;
    }

    public void setTimeout(TimeoutConfig v) {
        timeout = v;
    }

    public void setTimeout(String raw) {
        if (raw == null || raw.isBlank()) {
            timeout = null;
            return;
        }
        timeout = TimeoutConfig.fromRaw(raw, "request");
    }

    public Long getTimeoutMillis() {
        return timeout == null ? null : timeout.getTimeoutMillis();
    }

    public void setTimeoutMillis(Long v) {
        if (v == null) {
            timeout = null;
        } else {
            timeout = TimeoutConfig.fromMillis(v);
        }
    }

    public ApiRequest header(String k, String v) {
        headers.put(k, v);
        return this;
    }

    public ApiRequest query(String k, String v) {
        queryParams.put(k, v);
        return this;
    }

    public ApiRequest path(String k, String v) {
        pathParams.put(k, v);
        return this;
    }
}
