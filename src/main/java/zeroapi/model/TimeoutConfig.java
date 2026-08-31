package zeroapi.model;

import java.time.Duration;
import java.util.Locale;

public class TimeoutConfig {
    private final Long timeoutMillis;
    private final String rawValue;
    private final boolean infinite;

    private TimeoutConfig(Long timeoutMillis, String rawValue, boolean infinite) {
        this.timeoutMillis = timeoutMillis;
        this.rawValue = rawValue == null ? null : rawValue.trim();
        this.infinite = infinite;
    }

    public static TimeoutConfig defaultTimeout() {
        return new TimeoutConfig(30000L, "30s", false);
    }

    public static TimeoutConfig infinite() {
        return new TimeoutConfig(null, "infinite", true);
    }

    public static TimeoutConfig fromMillis(Long ms) {
        if (ms == null || ms <= 0)
            return infinite();
        return new TimeoutConfig(ms, String.valueOf(ms) + "ms", false);
    }

    public static TimeoutConfig fromRaw(String raw, String context) {
        if (raw == null || raw.isBlank())
            return null;
        String value = raw.trim();
        if (value.equalsIgnoreCase("infinite") || value.equalsIgnoreCase("none") || value.equalsIgnoreCase("no-timeout"))
            return infinite();
        if (value.matches("-?\\d+"))
            return fromMillis(Long.parseLong(value));
        if (value.toLowerCase(Locale.ROOT).endsWith("ms")) {
            long ms = parseNumber(value.substring(0, value.length() - 2));
            return fromMillis(ms);
        }
        if (value.toLowerCase(Locale.ROOT).endsWith("s")) {
            long sec = parseNumber(value.substring(0, value.length() - 1));
            return fromMillis(sec * 1000L);
        }
        if (value.toLowerCase(Locale.ROOT).endsWith("m")) {
            long min = parseNumber(value.substring(0, value.length() - 1));
            return fromMillis(min * 60_000L);
        }
        if (value.toLowerCase(Locale.ROOT).endsWith("h")) {
            long hours = parseNumber(value.substring(0, value.length() - 1));
            return fromMillis(hours * 3_600_000L);
        }
        throw new IllegalArgumentException("Invalid timeout value for " + (context == null ? "request" : context) + ": " + raw);
    }

    public static TimeoutConfig fromCli(String raw) {
        if (raw == null || raw.isBlank())
            return null;
        return fromRaw(raw, "cli");
    }

    public static TimeoutConfig resolveEffective(TimeoutConfig cli, TimeoutConfig request, TimeoutConfig collection) {
        if (cli != null)
            return cli;
        if (request != null)
            return request;
        if (collection != null)
            return collection;
        return defaultTimeout();
    }

    public Long getTimeoutMillis() {
        return timeoutMillis;
    }

    public boolean isInfinite() {
        return infinite;
    }

    public Duration toDuration() {
        if (timeoutMillis == null)
            return Duration.ofMillis(Long.MAX_VALUE);
        return Duration.ofMillis(timeoutMillis);
    }

    public String timeoutMessage() {
        if (infinite)
            return "Timeout: disabled (no timeout)";
        if (timeoutMillis == null)
            return "Timeout: request exceeded the configured timeout.";
        return "Timeout: client stopped waiting after " + format(timeoutMillis);
    }

    public String text() {
        return rawValue == null ? (infinite ? "infinite" : "30s") : rawValue;
    }

    @Override
    public String toString() {
        return text();
    }

    private static long parseNumber(String value) {
        String cleaned = value.trim();
        if (cleaned.isEmpty())
            throw new IllegalArgumentException("Timeout value is empty.");
        try {
            return Long.parseLong(cleaned);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid timeout duration: " + value, ex);
        }
    }

    private static String format(long ms) {
        if (ms < 1000)
            return ms + "ms";
        if (ms % 1000 == 0 && ms % 60_000 != 0)
            return (ms / 1000) + "s";
        if (ms % 60_000 == 0)
            return (ms / 60_000) + "m";
        double sec = ms / 1000.0;
        return String.format(Locale.ROOT, "%.1fs", sec);
    }
}
