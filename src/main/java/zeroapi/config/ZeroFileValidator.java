package zeroapi.config;

import java.util.Map;

public final class ZeroFileValidator {
    private ZeroFileValidator() {
    }

    public static void validateMalformedKeyValue(String line, int lineNumber, String context) {
        throw new IllegalArgumentException("Malformed key/value syntax in " + context + " at line " + (lineNumber + 1) + ": " + line);
    }

    public static void validateTimeout(String value, String context) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(context + " has an empty timeout value");
        }
        String trimmed = value.trim();
        if (trimmed.equalsIgnoreCase("infinite")) {
            return;
        }
        if (trimmed.matches("-?\\d+")) {
            return;
        }
        if (trimmed.matches("-?\\d+(ms|s|m|h)")) {
            return;
        }
        throw new IllegalArgumentException("Invalid timeout value '" + value + "' in " + context + ". Use numbers, ms/s/m/h, or infinite.");
    }

    public static void validateExpectedStatus(Object value, String context) {
        if (value == null) {
            return;
        }
        String raw = String.valueOf(value).trim();
        if (raw.isEmpty()) {
            throw new IllegalArgumentException("Expected status is empty in " + context);
        }
        try {
            int parsed = Integer.parseInt(raw);
            if (parsed < 100 || parsed > 599) {
                throw new IllegalArgumentException("Expected status value '" + raw + "' is out of range in " + context);
            }
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid expected status '" + raw + "' in " + context + ". Expected a number between 100 and 599.", ex);
        }
    }

    public static void validateRequest(Map<String, Object> request, String requestName) {
        Object urlValue = request.get("url");
        if (urlValue == null || String.valueOf(urlValue).isBlank()) {
            throw new IllegalArgumentException("Request '" + requestName + "' is missing a URL");
        }
        Object methodValue = request.get("method");
        if (methodValue != null) {
            String method = String.valueOf(methodValue).trim();
            if (method.isEmpty()) {
                throw new IllegalArgumentException("Request '" + requestName + "' has an empty HTTP method");
            }
        }
        Object timeoutValue = request.get("timeout");
        if (timeoutValue != null) {
            validateTimeout(String.valueOf(timeoutValue), "Request '" + requestName + "'");
        }
        Object contractStatus = request.get("expectedStatus");
        if (contractStatus != null) {
            validateExpectedStatus(contractStatus, "Request '" + requestName + "'");
        }
    }

    public static void validateAuthConfig(Map<String, Object> authConfig, String context) {
        if (authConfig == null || authConfig.isEmpty()) {
            return;
        }
        Object type = authConfig.get("type");
        if (type == null || String.valueOf(type).isBlank()) {
            throw new IllegalArgumentException("Authentication block in " + context + " is missing a type");
        }
        if (authConfig.containsKey("requestIds")) {
            Object requestIds = authConfig.get("requestIds");
            if (requestIds == null) {
                throw new IllegalArgumentException("Authentication block in " + context + " has a null requestIds value");
            }
            String text = String.valueOf(requestIds).trim();
            if (text.isEmpty()) {
                throw new IllegalArgumentException("Authentication block in " + context + " has an empty requestIds value");
            }
            if (requestIds instanceof Iterable<?> it) {
                boolean hasValue = false;
                for (Object item : it) {
                    if (item != null && !String.valueOf(item).trim().isEmpty()) {
                        hasValue = true;
                        break;
                    }
                }
                if (!hasValue) {
                    throw new IllegalArgumentException("Authentication block in " + context + " has no valid requestIds values");
                }
            }
        }
    }
}
