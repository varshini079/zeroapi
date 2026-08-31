package zeroapi.auth;

import zeroapi.environment.VariableResolver;

import java.net.http.HttpRequest;
import java.util.Locale;
import java.util.Map;

public interface AuthHandler {

    String DEFAULT_API_KEY_HEADER = "X-API-Key";

    void apply(HttpRequest.Builder request);

    default void apply(Map<String, String> headers) {
        HttpRequest.Builder request = HttpRequest.newBuilder();
        apply(request);
    }

    /**
     * Creates the appropriate authentication handler from the configuration.
     */
    static AuthHandler from(
            Map<String, Object> config,
            VariableResolver resolver
    ) {
        if (config == null || config.isEmpty()) {
            return request -> {};
        }

        String type = normalizeType(
                value(config, "type")
        );

        if (isOAuthType(type)) {
            return new OAuthAuthHandler(config, resolver);
        }

        return switch (type) {
            case "basic" -> createBasicAuth(config, resolver);

            case "bearer" -> createBearerAuth(config, resolver);

            case "apikey" -> createApiKeyAuth(config, resolver);

            default -> request -> {};
        };
    }

    private static AuthHandler createBasicAuth(
            Map<String, Object> config,
            VariableResolver resolver
    ) {
        String username = resolve(
                value(config, "username"),
                resolver
        );

        String password = resolve(
                value(config, "password"),
                resolver
        );

        return new BasicAuthHandler(username, password);
    }

    private static AuthHandler createBearerAuth(
            Map<String, Object> config,
            VariableResolver resolver
    ) {
        String token = value(
                config,
                "accessToken",
                "token"
        );

        return new BearerAuthHandler(
                resolve(token, resolver)
        );
    }

    private static AuthHandler createApiKeyAuth(
            Map<String, Object> config,
            VariableResolver resolver
    ) {
        String name = value(
                config,
                "name",
                "key"
        );

        if (name.isBlank()) {
            name = DEFAULT_API_KEY_HEADER;
        }

        String value = resolve(
                value(config, "value"),
                resolver
        );

        return new ApiKeyAuthHandler(
                resolve(name, resolver),
                value
        );
    }

    /**
     * Gets the first available value from the supplied keys.
     */
    private static String value(
            Map<String, Object> config,
            String... keys
    ) {
        for (String key : keys) {
            Object value = config.get(key);

            if (value != null) {
                return String.valueOf(value);
            }
        }

        return "";
    }

    /**
     * Resolves environment variables/placeholders when a resolver is available.
     */
    private static String resolve(
            String value,
            VariableResolver resolver
    ) {
        if (value == null || value.isEmpty()) {
            return "";
        }

        return resolver == null
                ? value
                : resolver.resolve(value);
    }

    /**
     * Normalizes authentication type names.
     *
     * Examples:
     *   api-key  -> apikey
     *   api_key  -> apikey
     *   OAuth 2  -> oauth2
     */
    static String normalizeType(String type) {
        if (type == null) {
            return "";
        }

        return type.trim()
                .toLowerCase(Locale.ROOT)
                .replace(" ", "")
                .replace("_", "")
                .replace("-", "")
                .replace(".", "");
    }

    /**
     * Checks whether the supplied type represents OAuth 2.
     */
    static boolean isOAuthType(String type) {
        return "oauth".equals(type)
                || "oauth2".equals(type)
                || "oauth20".equals(type);
    }
}
