package zeroapi.auth;

import java.net.http.HttpRequest;
import java.util.Map;

/** Adds an API key to a header or query-independent request header. */
public class ApiKeyAuthHandler implements AuthHandler {
    private final String name, value;

    public ApiKeyAuthHandler(String name, String value) {
        this.name = name;
        this.value = value;
    }

    public void apply(HttpRequest.Builder b) {
        b.header(name, value);
    }

    public void apply(Map<String, String> h) {
        h.put(name, value);
    }

    public String getName() {
        return name;
    }

    public String getValue() {
        return value;
    }
}
