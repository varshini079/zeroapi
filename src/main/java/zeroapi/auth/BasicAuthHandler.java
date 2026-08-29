package zeroapi.auth;

import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

public class BasicAuthHandler implements AuthHandler {
    private final String user;
    private final String password;

    public BasicAuthHandler(String user, String password) {
        this.user = user;
        this.password = password;
    }

    private String value() {
        return "Basic " + Base64.getEncoder()
                .encodeToString((user + ":" + password).getBytes(StandardCharsets.UTF_8));
    }

    public void apply(HttpRequest.Builder request) {
        request.header("Authorization", value());
    }

    public void apply(Map<String, String> headers) {
        headers.put("Authorization", value());
    }

    public String getUsername() {
        return user;
    }
}
