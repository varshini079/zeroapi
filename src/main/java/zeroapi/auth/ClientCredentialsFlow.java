package zeroapi.auth;

import zeroapi.environment.VariableResolver;
import zeroapi.json.JsonParser;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ClientCredentialsFlow {
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();

    private ClientCredentialsFlow() {
    }

    public static OAuthToken exchange(Map<String, Object> config, VariableResolver resolver) {
        String tokenUrl = OAuthTokenProvider.resolveString(config, resolver, "tokenUrl");
        if (tokenUrl == null || tokenUrl.isBlank())
            throw new IllegalArgumentException("Missing tokenUrl.");

        String clientId = OAuthTokenProvider.resolveString(config, resolver, "clientId");
        String clientSecret = OAuthTokenProvider.resolveString(config, resolver, "clientSecret");
        if (clientId == null || clientId.isBlank())
            throw new IllegalArgumentException("Missing clientId.");
        if (clientSecret == null || clientSecret.isBlank()) {
            if (Boolean.TRUE.equals(config.get("requireClientSecret")))
                throw new IllegalArgumentException("Missing clientSecret.");
        }

        Map<String, String> form = new LinkedHashMap<>();
        form.put("grant_type", "client_credentials");
        if (config.get("scope") != null && !String.valueOf(config.get("scope")).isBlank())
            form.put("scope", String.valueOf(config.get("scope")));

        String authMethod = OAuthTokenProvider.resolveString(config, resolver, "tokenEndpointAuthMethod");
        String body = OAuthTokenProvider.buildFormBody(form);

        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(URI.create(tokenUrl))
                .header("Accept", "application/json")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));

        if ("client_secret_basic".equalsIgnoreCase(authMethod)) {
            String basic = java.util.Base64.getEncoder().encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
            requestBuilder.header("Authorization", "Basic " + basic);
        } else {
            if (clientId != null && !clientId.isBlank())
                form.put("client_id", clientId);
            if (clientSecret != null && !clientSecret.isBlank())
                form.put("client_secret", clientSecret);
            requestBuilder.POST(HttpRequest.BodyPublishers.ofString(OAuthTokenProvider.buildFormBody(form), StandardCharsets.UTF_8));
        }

        try {
            HttpResponse<String> response = CLIENT.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString());
            return OAuthTokenProvider.parseTokenResponse(response);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("OAuth client credentials flow was interrupted.", e);
        } catch (Exception e) {
            throw new IllegalStateException("Invalid OAuth token endpoint response.", e);
        }
    }
}
