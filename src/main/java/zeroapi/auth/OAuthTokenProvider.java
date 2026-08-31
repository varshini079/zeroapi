package zeroapi.auth;

import zeroapi.environment.VariableResolver;
import zeroapi.json.JsonParser;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class OAuthTokenProvider {
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();

    private OAuthTokenProvider() {
    }

    public static String resolveAccessToken(Map<String, Object> config, VariableResolver resolver) {
        if (config == null || config.isEmpty())
            throw new IllegalArgumentException("OAuth configuration is required.");

        String accessToken = resolveString(config, resolver, "accessToken");
        if (accessToken == null || accessToken.isBlank())
            accessToken = resolveString(config, resolver, "token");
        if (accessToken != null && !accessToken.isBlank())
            return accessToken;

        String tokenUrl = resolveString(config, resolver, "tokenUrl");
        if (tokenUrl == null || tokenUrl.isBlank())
            throw new IllegalArgumentException("Missing tokenUrl.");

        String grantType = resolveString(config, resolver, "grantType");
        if (grantType == null || grantType.isBlank())
            grantType = "client_credentials";
        grantType = normalizeGrantType(grantType);

        String cacheKey = TokenCache.buildKey(config, resolver);
        OAuthToken cached = TokenCache.get(cacheKey);
        if (cached != null && cached.isValid())
            return cached.accessToken();

        OAuthToken token = switch (grantType) {
            case "client_credentials" -> ClientCredentialsFlow.exchange(config, resolver);
            case "refresh_token" -> RefreshTokenFlow.exchange(config, resolver);
            case "authorization_code", "auth_code" -> AuthorizationCodeFlow.exchange(config, resolver);
            default -> throw new IllegalArgumentException("Unsupported OAuth grantType: " + grantType);
        };

        if (token == null || token.accessToken() == null || token.accessToken().isBlank())
            throw new IllegalArgumentException("OAuth token response missing access_token.");

        TokenCache.put(cacheKey, token);
        return token.accessToken();
    }

    public static String resolveString(Map<String, Object> config, VariableResolver resolver, String key) {
        return resolveString(config, resolver, key, new String[0]);
    }

    public static String resolveString(Map<String, Object> config, VariableResolver resolver, String key, String... aliases) {
        if (config == null || key == null)
            return null;
        java.util.List<String> candidates = new java.util.ArrayList<>();
        candidates.add(key);
        if (aliases != null) {
            for (String alias : aliases) {
                if (alias != null && !alias.isBlank() && !candidates.contains(alias))
                    candidates.add(alias);
            }
        }
        for (String candidate : candidates) {
            Object raw = config.get(candidate);
            if (raw == null)
                continue;
            String value = String.valueOf(raw).trim();
            if (value.isEmpty())
                continue;
            return resolver == null ? value : resolver.resolve(value);
        }
        return null;
    }

    public static String buildFormBody(Map<String, String> form) {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Map.Entry<String, String> e : form.entrySet()) {
            if (e.getValue() == null)
                continue;
            if (!first)
                sb.append('&');
            sb.append(URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8))
              .append('=')
              .append(URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8));
            first = false;
        }
        return sb.toString();
    }

    public static OAuthToken parseTokenResponse(HttpResponse<String> response) {
        if (response == null)
            throw new IllegalArgumentException("Invalid OAuth token endpoint response.");
        int status = response.statusCode();
        String body = response.body() == null ? "" : response.body().trim();
        if (status < 200 || status >= 300) {
            throw new IllegalArgumentException("OAuth token endpoint returned " + status + ": " + body);
        }
        if (body.isBlank())
            throw new IllegalArgumentException("Invalid OAuth token endpoint response.");

        Map<String, Object> parsed;
        try {
            parsed = JsonParser.parseObject(body);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid OAuth token endpoint response.", e);
        }

        Object access = parsed.get("access_token");
        if (access == null)
            throw new IllegalArgumentException("OAuth token response missing access_token.");

        String accessToken = String.valueOf(access).trim();
        if (accessToken.isBlank())
            throw new IllegalArgumentException("OAuth token response missing access_token.");

        String tokenType = parsed.get("token_type") == null ? "Bearer" : String.valueOf(parsed.get("token_type"));
        String refreshToken = parsed.get("refresh_token") == null ? null : String.valueOf(parsed.get("refresh_token"));

        long expiresInMillis = 0L;
        Object expiresIn = parsed.get("expires_in");
        if (expiresIn != null) {
            try {
                double d = Double.parseDouble(String.valueOf(expiresIn));
                expiresInMillis = System.currentTimeMillis() + (long) (d * 1000L) - 5_000L;
            } catch (Exception ignored) {
                expiresInMillis = System.currentTimeMillis() + 3600_000L;
            }
        }
        return new OAuthToken(accessToken, tokenType, refreshToken, expiresInMillis);
    }

    public static void rememberRefreshToken(Map<String, Object> config, VariableResolver resolver, String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }

        String saved = refreshToken.trim();
        if (resolver != null) {
            resolver.put("OAUTH_REFRESH_TOKEN", saved);
        }
        if (config != null) {
            config.put("refreshToken", saved);
            config.put("refresh_token", saved);
            config.put("OAUTH_REFRESH_TOKEN", saved);
            saveRefreshTokenToEnv(saved);
        }

    }

    public static String normalizeGrantType(String grantType) {
        if (grantType == null)
            return "";
        String normalized = grantType.trim().toLowerCase(Locale.ROOT).replace('_', '-').replace(" ", "");
        if ("client-credentials".equals(normalized))
            return "client_credentials";
        if ("refresh-token".equals(normalized))
            return "refresh_token";
        if ("authorization-code".equals(normalized) || "auth-code".equals(normalized))
            return "authorization_code";
        return normalized;
    }
    public static void saveRefreshTokenToEnv(String refreshToken) {
    if (refreshToken == null || refreshToken.isBlank()) {
        return;
    }

    Path envFile = Path.of(".env");

    try {
        List<String> lines = Files.exists(envFile)
                ? Files.readAllLines(envFile)
                : new ArrayList<>();

        String entry = "OAUTH_REFRESH_TOKEN=" + refreshToken.trim();

        boolean updated = false;

        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).startsWith("OAUTH_REFRESH_TOKEN=")) {
                lines.set(i, entry);
                updated = true;
                break;
            }
        }

        if (!updated) {
            lines.add(entry);
        }

        Files.write(
                envFile,
                lines,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING
        );

    } catch (Exception e) {
        throw new IllegalStateException("Failed to save refresh token to .env.", e);
    }
}
}
