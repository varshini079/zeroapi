package zeroapi.auth;

import java.net.http.*;

public class BearerAuthHandler implements AuthHandler {
    private final String token;

    public BearerAuthHandler(String t) {
        token = t;
    }

    private String value() {
        return "Bearer " + token;
    }

    public void apply(HttpRequest.Builder b) {
        b.header("Authorization", value());
    }

    public void apply(java.util.Map<String, String> h) {
        h.put("Authorization", value());
    }

    public String getToken() {
        return token;
    }
}
