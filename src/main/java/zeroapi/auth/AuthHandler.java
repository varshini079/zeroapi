package zeroapi.auth;

import zeroapi.environment.VariableResolver;
import java.net.http.HttpRequest;
import java.util.*;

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
//     static AuthHandler from(Map<String, Object> c, VariableResolver resolver) {
//         if (c == null)
//             return b -> {};

//         String type = normalizeType(String.valueOf(c.getOrDefault("type", "")));
//         // if (isOAuthType(type)) {
//         //     String accessToken = String.valueOf(c.getOrDefault("accessToken", c.getOrDefault("token", ""))).trim();
//         //     if (!accessToken.isEmpty())
//         //         return new BearerAuthHandler(accessToken);
//         //     return new OAuthAuthHandler(c, resolver);
//         // }
//         if (isOAuthType(type)) {
//         String accessToken = String.valueOf(
//                 c.getOrDefault("accessToken",
//                 c.getOrDefault("token", ""))
//         ).trim();

//         if (!accessToken.isEmpty()) {
//             return new BearerAuthHandler(
//                     resolver == null
//                             ? accessToken
//                             : resolver.resolve(accessToken)
//             );
//         }

//     return new OAuthAuthHandler(c, resolver);
// }

//         return switch (type) {
//             case "basic" -> new BasicAuthHandler(
//                     String.valueOf(c.getOrDefault("username", "")),
//                     String.valueOf(c.getOrDefault("password", "")));
//             case "bearer" -> new BearerAuthHandler(
//                     String.valueOf(c.getOrDefault("accessToken", c.getOrDefault("token", ""))));
//             case "api-key", "apikey", "api_key" -> new ApiKeyAuthHandler(
//                     String.valueOf(c.getOrDefault("name", c.getOrDefault("key", "X-API-Key"))),
//                     String.valueOf(c.getOrDefault("value", "")));
//             default -> b -> {
//                 String key = String.valueOf(c.getOrDefault("key", ""));
//                 String value = String.valueOf(c.getOrDefault("value", ""));
//                 if (!key.isEmpty())
//                     b.header(key, value);
//             };
//         };
//     }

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

