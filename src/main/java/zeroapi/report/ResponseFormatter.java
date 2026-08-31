package zeroapi.report;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import zeroapi.json.JsonParser;
import zeroapi.json.JsonWriter;
import zeroapi.model.ApiRequest;
import zeroapi.model.ValidationError;

public final class ResponseFormatter {
    private static final Set<String> SENSITIVE_HEADERS = Set.of(
            "authorization",
            "proxy-authorization",
            "cookie",
            "set-cookie",
            "x-api-key",
            "api-key",
            "apikey",
            "x-auth-token",
            "auth-token",
            "token",
            "secret",
            "password",
            "client-secret",
            "client_id",
            "client-id"
    );

    private ResponseFormatter() {
    }

    public static String describeRequest(ApiRequest request) {
        if (request == null) {
            return "Request";
        }
        String method = request.getMethod() == null ? "GET" : request.getMethod().trim();
        String url = request.getUrl() == null ? "" : request.getUrl().trim();
        if (url.isBlank()) {
            return method;
        }
        try {
            URI uri = URI.create(url);
            String path = uri.getPath();
            if (path == null || path.isEmpty()) {
                path = "/";
            }
            if (uri.getQuery() != null && !uri.getQuery().isBlank()) {
                path = path + "?" + uri.getQuery();
            }
            return method + " " + path;
        } catch (Exception ex) {
            return method + " " + url;
        }
    }

    public static String formatStatus(int statusCode) {
        String reason = switch (statusCode) {
            case 100 -> "Continue";
            case 101 -> "Switching Protocols";
            case 102 -> "Processing";
            case 103 -> "Early Hints";
            case 200 -> "OK";
            case 201 -> "Created";
            case 202 -> "Accepted";
            case 203 -> "Non-Authoritative Information";
            case 204 -> "No Content";
            case 205 -> "Reset Content";
            case 206 -> "Partial Content";
            case 300 -> "Multiple Choices";
            case 301 -> "Moved Permanently";
            case 302 -> "Found";
            case 303 -> "See Other";
            case 304 -> "Not Modified";
            case 307 -> "Temporary Redirect";
            case 308 -> "Permanent Redirect";
            case 400 -> "Bad Request";
            case 401 -> "Unauthorized";
            case 402 -> "Payment Required";
            case 403 -> "Forbidden";
            case 404 -> "Not Found";
            case 405 -> "Method Not Allowed";
            case 406 -> "Not Acceptable";
            case 407 -> "Proxy Authentication Required";
            case 408 -> "Request Timeout";
            case 409 -> "Conflict";
            case 410 -> "Gone";
            case 411 -> "Length Required";
            case 412 -> "Precondition Failed";
            case 413 -> "Payload Too Large";
            case 414 -> "URI Too Long";
            case 415 -> "Unsupported Media Type";
            case 416 -> "Range Not Satisfiable";
            case 417 -> "Expectation Failed";
            case 418 -> "I'm a teapot";
            case 421 -> "Misdirected Request";
            case 422 -> "Unprocessable Content";
            case 423 -> "Locked";
            case 424 -> "Failed Dependency";
            case 425 -> "Too Early";
            case 426 -> "Upgrade Required";
            case 428 -> "Precondition Required";
            case 429 -> "Too Many Requests";
            case 431 -> "Request Header Fields Too Large";
            case 451 -> "Unavailable For Legal Reasons";
            case 500 -> "Internal Server Error";
            case 501 -> "Not Implemented";
            case 502 -> "Bad Gateway";
            case 503 -> "Service Unavailable";
            case 504 -> "Gateway Timeout";
            case 505 -> "HTTP Version Not Supported";
            case 506 -> "Variant Also Negotiates";
            case 507 -> "Insufficient Storage";
            case 508 -> "Loop Detected";
            case 510 -> "Not Extended";
            case 511 -> "Network Authentication Required";
            default -> "Status";
        };
        return statusCode + " " + reason;
    }

    public static String formatDuration(long durationMs) {
        if (durationMs < 1000) {
            return durationMs + " ms";
        }
        double seconds = durationMs / 1000.0;
        return String.format(Locale.US, "%.2f s", seconds);
    }

    public static String formatSize(long byteCount) {
        if (byteCount <= 0) {
            return "0 B";
        }
        final String[] units = {"B", "KB", "MB", "GB"};
        double value = byteCount;
        int unitIndex = 0;
        while (value >= 1024 && unitIndex < units.length - 1) {
            value /= 1024.0;
            unitIndex++;
        }
        if (unitIndex == 0) {
            return byteCount + " B";
        }
        return String.format(Locale.US, "%.1f %s", value, units[unitIndex]);
    }

    public static String formatBody(String body) {
        if (body == null || body.isBlank()) {
            return "<empty>\n";
        }
        String clean = body.replace("\r", "");
        if (clean.isBlank()) {
            return "<empty>\n";
        }
        String trimmed = clean.trim();
        if (looksLikeJson(trimmed)) {
            try {
                Object value = JsonParser.parse(trimmed);
                return JsonWriter.pretty(value) + System.lineSeparator();
            } catch (RuntimeException ex) {
                return clean + System.lineSeparator();
            }
        }
        return clean + System.lineSeparator();
    }

    public static String formatValidationError(ValidationError error) {
        if (error == null) {
            return "  Unknown validation error";
        }

        StringBuilder out = new StringBuilder();
        String path = error.getPath();
        if (path != null && !path.isBlank()) {
            out.append("  ").append(path).append(System.lineSeparator());
        }
        if (error.getMessage() != null && !error.getMessage().isBlank()) {
            out.append("    ").append(error.getMessage()).append(System.lineSeparator());
        }
        if (error.getExpected() != null) {
            out.append("    Expected: ").append(formatScalar(error.getExpected())).append(System.lineSeparator());
        }
        if (error.getActual() != null) {
            out.append("    Actual:   ").append(formatScalar(error.getActual())).append(System.lineSeparator());
        }
        if (path == null && error.getMessage() == null && error.getExpected() == null && error.getActual() == null) {
            return "  Validation error";
        }
        return out.toString().trim();
    }

    private static boolean looksLikeJson(String value) {
        String trimmed = value.trim();
        return trimmed.startsWith("{") || trimmed.startsWith("[");
    }

    private static boolean isSensitiveHeader(String headerName) {
        if (headerName == null) {
            return false;
        }
        String normalized = headerName.trim().toLowerCase(Locale.ROOT);
        return SENSITIVE_HEADERS.contains(normalized) || normalized.contains("secret") || normalized.contains("token") || normalized.contains("key") || normalized.contains("password") || normalized.contains("cookie");
    }

    private static String formatScalar(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof String) {
            return String.valueOf(value);
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        if (value instanceof Iterable<?> iterable) {
            List<String> parts = new ArrayList<>();
            for (Object item : iterable) {
                parts.add(formatScalar(item));
            }
            return parts.toString();
        }
        if (value instanceof Map<?, ?> map) {
            return map.toString();
        }
        return String.valueOf(value);
    }
}
