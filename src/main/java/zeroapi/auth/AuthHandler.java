package zeroapi.auth;

import zeroapi.environment.VariableResolver;
import java.net.http.HttpRequest;
import java.util.Locale;
import java.util.Map;

public interface AuthHandler {
    void apply(HttpRequest.Builder request);

    default void apply(Map<String, String> headers) {
        HttpRequest.Builder b = HttpRequest.newBuilder();
        apply(b);
    }
    static AuthHandler from(
        Map<String, Object> c,
        VariableResolver resolver
) {
    if (c == null) {
        return b -> {};
    }

    String type = normalizeType(
            String.valueOf(c.getOrDefault("type", ""))
    );

    if (isOAuthType(type)) {
        return new OAuthAuthHandler(c, resolver);
    }

    return switch (type) {
        case "basic" -> new BasicAuthHandler(
                resolver.resolve(
                        String.valueOf(
                                c.getOrDefault("username", "")
                        )
                ),
                resolver.resolve(
                        String.valueOf(
                                c.getOrDefault("password", "")
                        )
                )
        );

        case "bearer" -> new BearerAuthHandler(
                resolver.resolve(
                        String.valueOf(
                                c.getOrDefault(
                                        "accessToken",
                                        c.getOrDefault("token", "")
                                )
                        )
                )
        );

        case "apikey" -> new ApiKeyAuthHandler(
                resolver.resolve(
                        String.valueOf(
                                c.getOrDefault(
                                        "name",
                                        c.getOrDefault(
                                                "key",
                                                "X-API-Key"
                                        )
                                )
                        )
                ),
                resolver.resolve(
                        String.valueOf(
                                c.getOrDefault("value", "")
                        )
                )
        );

        default -> b -> {};
    };
}
    static String normalizeType(String type) {
        if (type == null)
            return "";
        return type.trim().toLowerCase(Locale.ROOT)
                .replace(" ", "")
                .replace("_", "")
                .replace("-", "")
                .replace(".", "");
    }

    static boolean isOAuthType(String type) {
        if (type == null)
            return false;
        return type.equals("oauth") || type.equals("oauth2") || type.equals("oauth20");
    }
}

