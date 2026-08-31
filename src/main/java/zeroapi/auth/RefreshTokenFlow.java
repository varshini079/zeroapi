package zeroapi.auth;

import zeroapi.environment.VariableResolver;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

public final class RefreshTokenFlow {
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();

    private RefreshTokenFlow() {
    }

    public static OAuthToken exchange(Map<String, Object> config, VariableResolver resolver) {
        String tokenUrl = OAuthTokenProvider.resolveString(config, resolver, "tokenUrl");
        if (tokenUrl == null || tokenUrl.isBlank())
            throw new IllegalArgumentException("Missing tokenUrl.");

        String refreshToken = OAuthTokenProvider.resolveString(config, resolver, "refreshToken", "refresh_token", "refresh-token");
        if (refreshToken == null || refreshToken.isBlank())
            throw new IllegalArgumentException("Missing refreshToken.");

        String clientId = OAuthTokenProvider.resolveString(config, resolver, "clientId");
        String clientSecret = OAuthTokenProvider.resolveString(config, resolver, "clientSecret");
        if (clientId == null || clientId.isBlank())
            throw new IllegalArgumentException("Missing clientId.");

        Map<String, String> form = new LinkedHashMap<>();
        form.put("grant_type", "refresh_token");
        form.put("refresh_token", refreshToken);
        if (clientId != null && !clientId.isBlank())
            form.put("client_id", clientId);
        if (clientSecret != null && !clientSecret.isBlank())
            form.put("client_secret", clientSecret);
        if (config.get("scope") != null && !String.valueOf(config.get("scope")).isBlank())
            form.put("scope", String.valueOf(config.get("scope")));

        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(tokenUrl))
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(OAuthTokenProvider.buildFormBody(form), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            OAuthToken token = OAuthTokenProvider.parseTokenResponse(response);
            OAuthTokenProvider.rememberRefreshToken(config, resolver, token.refreshToken());
            return token;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("OAuth refresh flow was interrupted.", e);
        } catch (Exception e) {
            throw new IllegalStateException("Invalid OAuth token endpoint response.", e);
        }
    }
}
