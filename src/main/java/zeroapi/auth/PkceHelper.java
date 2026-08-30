package zeroapi.auth;

import zeroapi.environment.VariableResolver;
import java.util.Base64;
import java.util.Map;
import java.util.Objects;
import java.security.SecureRandom;

public final class PkceHelper {
    private static final SecureRandom RANDOM = new SecureRandom();

    private PkceHelper() {
    }

    public static String resolveCodeVerifier(Map<String, Object> config, VariableResolver resolver) {
        Object candidate = config == null ? null : config.get("codeVerifier");
        if (candidate == null)
            candidate = config == null ? null : config.get("pkceCodeVerifier");
        if (candidate == null)
            return null;
        String resolved = String.valueOf(candidate).trim();
        return resolved.isBlank() ? null : (resolver == null ? resolved : resolver.resolve(resolved));
    }

    public static String createCodeVerifier() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String createCodeChallenge(String verifier) {
        if (verifier == null || verifier.isBlank())
            throw new IllegalArgumentException("Missing PKCE codeVerifier.");
        try {
            byte[] bytes = verifier.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256").digest(bytes);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to generate PKCE code challenge.", e);
        }
    }
}
