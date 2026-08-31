package zeroapi.config;

import java.util.Locale;

public final class ZeroFileSyntax {
    public static final String KEY_REQUEST = "REQUEST";
    public static final String KEY_AUTH = "AUTH";
    public static final String KEY_BASE_URL = "BASE_URL";
    public static final String KEY_TIMEOUT = "TIMEOUT";

    private ZeroFileSyntax() {
    }

    public static boolean isTopLevel(String line) {
        if (line == null) {
            return false;
        }
        String trimmed = line.trim();
        if (trimmed.isEmpty()) {
            return false;
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        return lower.startsWith("request:")
                || lower.startsWith("auth:")
                || lower.startsWith("base_url:")
                || lower.startsWith("base-url:")
                || lower.startsWith("base url:");
    }

    public static boolean isRequestBlockStart(String line) {
        return line != null && (line.startsWith("REQUEST:") || line.equalsIgnoreCase("REQUEST"));
    }

    public static boolean isAuthBlockStart(String line) {
        return line != null && (line.startsWith("AUTH:") || line.equalsIgnoreCase("AUTH"));
    }

    public static boolean isBaseUrlBlockStart(String line) {
        return line != null && (line.startsWith("BASE_URL:") || line.equalsIgnoreCase("BASE_URL"));
    }

    public static boolean isTimeoutBlockStart(String line) {
        return line != null && (line.startsWith("TIMEOUT:") || line.equalsIgnoreCase("TIMEOUT"));
    }

    public static boolean hasKey(String line, String key) {
        if (line == null || line.isBlank()) {
            return false;
        }
        int idx = line.indexOf(':');
        if (idx < 0) {
            return false;
        }
        return line.substring(0, idx).trim().equalsIgnoreCase(key);
    }

    public static String valueAfterColon(String line, String key) {
        int idx = line.indexOf(':');
        if (idx < 0) {
            return "";
        }
        String prefix = line.substring(0, idx).trim();
        if (prefix.equalsIgnoreCase(key)) {
            return line.substring(idx + 1).trim();
        }
        return line.substring(idx + 1).trim();
    }

    public static String cleanKey(String key) {
        return key == null ? "" : key.trim();
    }

    public static boolean isEnvAssignment(String line) {
        if (line == null || line.isBlank()) {
            return false;
        }
        String trimmed = line.trim();
        return trimmed.startsWith("$env:") || trimmed.startsWith("$env ");
    }

    public static String envNameFromAssignment(String line) {
        if (!isEnvAssignment(line)) {
            return "";
        }
        String trimmed = line.trim();
        String withoutPrefix = trimmed.startsWith("$env:") ? trimmed.substring("$env:".length()) : trimmed.substring("$env".length()).trim();
        int eq = withoutPrefix.indexOf('=');
        if (eq < 0) {
            return "";
        }
        return withoutPrefix.substring(0, eq).trim();
    }

    public static String envValueFromAssignment(String line) {
        if (!isEnvAssignment(line)) {
            return "";
        }
        String trimmed = line.trim();
        int eq = trimmed.indexOf('=');
        if (eq < 0) {
            return "";
        }
        String value = trimmed.substring(eq + 1).trim();
        if (value.length() >= 2 && ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'")))) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }
}
