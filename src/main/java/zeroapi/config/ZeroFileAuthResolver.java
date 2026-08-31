package zeroapi.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ZeroFileAuthResolver {
    private ZeroFileAuthResolver() {
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> resolveAuthForRequest(Map<String, Object> explicitAuth, String requestId, Map<String, Object> globals) {
        if (explicitAuth != null && !explicitAuth.isEmpty()) {
            return explicitAuth;
        }

        Object authBlocksValue = globals.get("authBlocks");
        if (!(authBlocksValue instanceof List<?> authBlocks)) {
            return null;
        }

        List<Map<String, Object>> matches = new ArrayList<>();
        List<Map<String, Object>> defaults = new ArrayList<>();
        for (Object item : authBlocks) {
            if (!(item instanceof Map<?, ?> map)) {
                continue;
            }
            Map<String, Object> authConfig = (Map<String, Object>) map;
            if (authConfig.containsKey("requestIds") && !requestIdMatches(authConfig.get("requestIds"), requestId)) {
                continue;
            }
            if (authConfig.containsKey("requestIds")) {
                matches.add(authConfig);
            } else {
                defaults.add(authConfig);
            }
        }

        if (!matches.isEmpty()) {
            if (matches.size() > 1) {
                throw new IllegalArgumentException("Duplicate or conflicting authentication configuration for request ID: " + requestId);
            }
            return matches.get(0);
        }
        if (defaults.size() > 1) {
            throw new IllegalArgumentException("Duplicate or conflicting default authentication configuration");
        }
        if (defaults.size() == 1) {
            return defaults.get(0);
        }
        return null;
    }

    private static boolean requestIdMatches(Object requestIds, String requestId) {
        if (requestId == null || requestId.isBlank()) {
            return false;
        }
        if (requestIds == null) {
            return false;
        }
        if (requestIds instanceof Iterable<?> it) {
            for (Object item : it) {
                if (item != null && item.toString().trim().equalsIgnoreCase(requestId.trim())) {
                    return true;
                }
            }
            return false;
        }
        String raw = String.valueOf(requestIds);
        for (String candidate : raw.split(",")) {
            if (candidate.trim().equalsIgnoreCase(requestId.trim())) {
                return true;
            }
        }
        return false;
    }
}
