package zeroapi.auth;

import zeroapi.environment.VariableResolver;
import java.net.http.HttpRequest;
import java.util.Map;

public class OAuthAuthHandler implements AuthHandler {
    private final Map<String, Object> config;
    private final VariableResolver resolver;

    public OAuthAuthHandler(Map<String, Object> config) {
        this(config, new VariableResolver());
    }

    public OAuthAuthHandler(Map<String, Object> config, VariableResolver resolver) {
        this.config = config == null ? Map.of() : config;
        this.resolver = resolver == null ? new VariableResolver() : resolver;
    }
    @Override
    public void apply(HttpRequest.Builder request) {
        String token = OAuthTokenProvider.resolveAccessToken(config, resolver);

        if (token == null || token.isBlank()) {
            throw new IllegalStateException(
                    "OAuth authentication failed: access token is empty."
            );
        }

    System.out.println("OAuth access token obtained successfully.");

    request.header("Authorization", "Bearer " + token);
}
    // @Override
    // public void apply(HttpRequest.Builder request) {
    //     request.header("Authorization", "Bearer " + OAuthTokenProvider.resolveAccessToken(config, resolver));
    // }

    @Override
    public void apply(Map<String, String> headers) {
        headers.put("Authorization", "Bearer " + OAuthTokenProvider.resolveAccessToken(config, resolver));
    }
}
