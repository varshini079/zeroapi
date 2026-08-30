package zeroapi.auth;

import zeroapi.environment.VariableResolver;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

public final class TokenCache {
    private static final Map<String, OAuthToken> CACHE = new ConcurrentHashMap<>();

    private TokenCache() {
    }

    public static OAuthToken get(String key) {
        OAuthToken token = CACHE.get(key);
        if (token == null)
            return null;
        if (token.isExpired()) {
            CACHE.remove(key);
            return null;
        }
        return token;
    }

    public static void put(String key, OAuthToken token) {
        if (token != null)
            CACHE.put(key, token);
    }

    public static void clear(String key) {
        CACHE.remove(key);
    }

    public static String buildKey(Map<String, Object> config, VariableResolver resolver) {
        if (config == null || config.isEmpty())
            return "";
        Map<String, Object> normalized = new TreeMap<>();
        config.forEach((k, v) -> {
            if (v == null)
                return;
            Object resolved = resolver == null ? v : resolver.resolveValue(v);
            normalized.put(String.valueOf(k), resolved);
        });
        return normalized.toString();
    }
}
