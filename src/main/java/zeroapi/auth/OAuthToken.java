package zeroapi.auth;

public record OAuthToken(String accessToken, String tokenType, String refreshToken, long expiresAtEpochMillis) {
    public boolean isExpired() {
        return expiresAtEpochMillis <= System.currentTimeMillis() + 5_000L;
    }

    public boolean isValid() {
        return accessToken != null && !accessToken.isBlank() && !isExpired();
    }
}
