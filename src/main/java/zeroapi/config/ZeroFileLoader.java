package zeroapi.config;

import zeroapi.json.JsonParser;
import zeroapi.model.ApiTest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ZeroFileLoader {
    private ZeroFileLoader() {
    }

    public static List<ApiTest> load(String file) throws IOException {
        return load(Path.of(file));
    }

    public static List<ApiTest> load(Path p) throws IOException {
        return parse(Files.readString(p, StandardCharsets.UTF_8));
    }

    public static List<ApiTest> parse(String text) {
        if (text == null || text.trim().isEmpty())
            return List.of();
        List<String> lines = new ArrayList<>();
        for (String raw : text.split("\\R")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#"))
                continue;
            lines.add(line);
        }
        if (lines.isEmpty())
            return List.of();

        List<ApiTest> tests = new ArrayList<>();
        Map<String, Object> globals = new LinkedHashMap<>();
        List<Map<String, Object>> authBlocks = new ArrayList<>();
        globals.put("authBlocks", authBlocks);
        int i = 0;
        while (i < lines.size()) {
            String line = lines.get(i);
            if (line.startsWith("AUTH:") || line.equalsIgnoreCase("AUTH")) {
                var parsed = parseSimpleMap(lines, i + 1, true);
                Map<String, Object> authConfig = parsed.map();
                if (authConfig.isEmpty()) {
                    i = parsed.nextIndex();
                    continue;
                }
                authBlocks.add(authConfig);
                globals.put("auth", authConfig);
                i = parsed.nextIndex();
                continue;
            }
            if (line.startsWith("BASE_URL:") || line.equalsIgnoreCase("BASE_URL")) {
                String base = line.substring(line.indexOf(':') + 1).trim();
                if (base.isEmpty()) {
                    String[] next = readSimpleLine(lines, i + 1);
                    base = next[0];
                    i = Integer.parseInt(next[1]);
                } else {
                    i++;
                }
                globals.put("baseUrl", base);
                continue;
            }
            if (line.startsWith("REQUEST:")) {
                var parsed = parseRequest(lines, i, globals);
                tests.add(parsed.test());
                i = parsed.nextIndex();
                continue;
            }
            i++;
        }
        if (tests.isEmpty())
            throw new IllegalArgumentException("No REQUEST blocks found in .zero file");
        return tests;
    }

    private static RequestParseResult parseRequest(List<String> lines, int startIndex, Map<String, Object> globals) {
        String requestName = "Request";
        String requestLine = lines.get(startIndex).trim();
        if (requestLine.length() > "REQUEST:".length())
            requestName = requestLine.substring("REQUEST:".length()).trim();
        if (requestName.isEmpty())
            requestName = "Request";

        Map<String, Object> request = new LinkedHashMap<>();
        Map<String, Object> contract = new LinkedHashMap<>();
        int i = startIndex + 1;
        String method = "GET";
        String url = null;
        String requestId = null;
        Map<String, Object> headers = new LinkedHashMap<>();
        Object body = null;
        Map<String, Object> auth = null;

        while (i < lines.size()) {
            String line = lines.get(i);
            if (line.isEmpty()) {
                i++;
                continue;
            }
            if (isTopLevel(line))
                break;

            if (hasKey(line, "REQUEST-ID") || hasKey(line, "Request-Id") || hasKey(line, "RequestID") || hasKey(line, "requestId")) {
                requestId = valueAfterColon(line, "REQUEST-ID");
                if (requestId.isBlank())
                    requestId = valueAfterColon(line, "requestId");
                i++;
                continue;
            }
            if (hasKey(line, "Method")) {
                method = valueAfterColon(line, "Method");
                i++;
                continue;
            }
            if (hasKey(line, "URL") || hasKey(line, "Url")) {
                url = valueAfterColon(line, "URL");
                i++;
                continue;
            }
            if (hasKey(line, "Headers") || hasKey(line, "Header")) {
                var parsed = parseSimpleMap(lines, i + 1, false);
                headers.putAll(parsed.map());
                i = parsed.nextIndex();
                continue;
            }
            if (hasKey(line, "Body")) {
                String raw = valueAfterColon(line, "Body");
                if (raw.isEmpty()) {
                    var parsed = parseBlockValue(lines, i + 1);
                    body = parsed.value();
                    i = parsed.nextIndex();
                } else {
                    body = parseScalarOrJson(raw);
                    i++;
                }
                continue;
            }
            if (hasKey(line, "Auth")) {
                var parsed = parseSimpleMap(lines, i + 1, true);
                auth = parsed.map();
                i = parsed.nextIndex();
                continue;
            }
            if (hasKey(line, "Expected-Status") || hasKey(line, "ExpectedStatus")) {
                contract.put("expectedStatus", parseInt(valueAfterColon(line, "Expected-Status")));
                i++;
                continue;
            }
            if (hasKey(line, "Expected-Body") || hasKey(line, "ExpectedBody")) {
                contract.put("expectedBody", parseScalarOrJson(valueAfterColon(line, "Expected-Body")));
                i++;
                continue;
            }
            if (hasKey(line, "Expected-Response-Header") || hasKey(line, "ExpectedResponseHeader")) {
                String value = valueAfterColon(line, hasKey(line, "Expected-Response-Header") ? "Expected-Response-Header" : "ExpectedResponseHeader");
                contract.put("responseHeaders", parseSimpleHeaderMap(value));
                i++;
                continue;
            }
            i++;
        }

        if (url == null)
            throw new IllegalArgumentException("Request " + requestName + " is missing a URL");
        String resolvedUrl = resolveUrl(globals.get("baseUrl"), url);
        request.put("method", method);
        request.put("url", resolvedUrl);
        if (!headers.isEmpty())
            request.put("headers", headers);
        if (body != null)
            request.put("body", body);

        Map<String, Object> resolvedAuth = resolveAuthForRequest(auth, requestId, globals);
        if (resolvedAuth != null && !resolvedAuth.isEmpty())
            request.put("auth", resolvedAuth);

        Map<String, Object> test = new LinkedHashMap<>();
        test.put("name", requestName);
        if (requestId != null && !requestId.isBlank())
            test.put("requestId", requestId.trim());
        test.put("request", request);
        if (!contract.isEmpty())
            test.put("contract", contract);

        ApiTest parsed = TestFileLoader.fromMap(test);
        if ((parsed.getRequestId() == null || parsed.getRequestId().isBlank()) && requestId != null && !requestId.isBlank())
            parsed.setRequestId(requestId.trim());
        if ((parsed.getRequestId() == null || parsed.getRequestId().isBlank()) && !requestName.equals("Request"))
            parsed.setRequestId(requestName.trim());

        return new RequestParseResult(parsed, i);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> resolveAuthForRequest(Map<String, Object> explicitAuth, String requestId, Map<String, Object> globals) {
        if (explicitAuth != null && !explicitAuth.isEmpty())
            return explicitAuth;

        Object o = globals.get("authBlocks");
        if (!(o instanceof List<?> authBlocks))
            return null;

        List<Map<String, Object>> matches = new ArrayList<>();
        List<Map<String, Object>> defaults = new ArrayList<>();
        for (Object item : authBlocks) {
            if (!(item instanceof Map<?, ?> m))
                continue;
            Map<String, Object> authConfig = (Map<String, Object>) m;
            if (authConfig.containsKey("requestIds") && !requestIdMatches(authConfig.get("requestIds"), requestId))
                continue;
            if (authConfig.containsKey("requestIds"))
                matches.add(authConfig);
            else
                defaults.add(authConfig);
        }

        if (!matches.isEmpty()) {
            if (matches.size() > 1)
                throw new IllegalArgumentException("Duplicate or conflicting authentication configuration for request ID: " + requestId);
            return matches.get(0);
        }
        if (defaults.size() > 1)
            throw new IllegalArgumentException("Duplicate or conflicting default authentication configuration for request ID: " + requestId);
        if (defaults.size() == 1)
            return defaults.get(0);
        return null;
    }

    private static boolean requestIdMatches(Object requestIds, String requestId) {
        if (requestId == null || requestId.isBlank())
            return false;
        if (requestIds == null)
            return false;
        if (requestIds instanceof Iterable<?> it) {
            for (Object item : it) {
                if (item != null && item.toString().trim().equalsIgnoreCase(requestId.trim()))
                    return true;
            }
            return false;
        }
        String raw = String.valueOf(requestIds);
        for (String candidate : raw.split(",")) {
            if (candidate.trim().equalsIgnoreCase(requestId.trim()))
                return true;
        }
        return false;
    }

    private static String resolveUrl(Object base, String url) {
        if (base == null)
            return url;
        String baseUrl = String.valueOf(base).trim();
        if (url == null || url.isBlank())
            return baseUrl;
        String trimmedUrl = url.trim();
        if (trimmedUrl.startsWith("http://") || trimmedUrl.startsWith("https://"))
            return trimmedUrl;
        if (trimmedUrl.startsWith("/"))
            return baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) + trimmedUrl : baseUrl + trimmedUrl;
        return baseUrl.endsWith("/") ? baseUrl + trimmedUrl : baseUrl + "/" + trimmedUrl;
    }

    private static Object parseScalarOrJson(String src) {
        String value = src == null ? "" : src.trim();
        if (value.isEmpty())
            return "";
        if ((value.startsWith("{") && value.endsWith("}")) || (value.startsWith("[") && value.endsWith("]"))) {
            try {
                return JsonParser.parse(value);
            } catch (Exception ignored) {
                return value;
            }
        }
        if ("true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value))
            return Boolean.parseBoolean(value);
        if (value.matches("-?\\d+"))
            return Integer.parseInt(value);
        if (value.matches("-?\\d+\\.\\d+"))
            return Double.parseDouble(value);
        if (value.startsWith("\"") && value.endsWith("\""))
            return value.substring(1, value.length() - 1);
        return value;
    }

    private static Map<String, Object> parseSimpleHeaderMap(String raw) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (raw == null || raw.isBlank())
            return out;
        for (String part : raw.split(",")) {
            String item = part.trim();
            if (item.isEmpty())
                continue;
            int idx = item.indexOf(':');
            if (idx > 0) {
                out.put(item.substring(0, idx).trim(), item.substring(idx + 1).trim());
            }
        }
        return out;
    }

    private static ParsedMap parseSimpleMap(List<String> lines, int startIndex, boolean allowNestedBlock) {
        Map<String, Object> map = new LinkedHashMap<>();
        int i = startIndex;
        while (i < lines.size()) {
            String line = lines.get(i);
            if (line.isEmpty()) {
                i++;
                continue;
            }
            if (isTopLevel(line)
                    || hasKey(line, "Method")
                    || hasKey(line, "URL")
                    || hasKey(line, "Headers")
                    || hasKey(line, "Header")
                    || hasKey(line, "Body")
                    || hasKey(line, "Auth")
                    || hasKey(line, "Expected-Status")
                    || hasKey(line, "ExpectedStatus")
                    || hasKey(line, "Expected-Body")
                    || hasKey(line, "ExpectedBody")
                    || hasKey(line, "Expected-Response-Header")
                    || hasKey(line, "ExpectedResponseHeader"))
                break;
            int idx = line.indexOf(':');
            if (idx < 0) {
                i++;
                continue;
            }
            String key = cleanKey(line.substring(0, idx));
            String value = line.substring(idx + 1).trim();
            if (value.isEmpty()) {
                if (!allowNestedBlock) {
                    String[] next = readSimpleLine(lines, i + 1);
                    value = next[0];
                    i = Integer.parseInt(next[1]);
                } else {
                    var parsed = parseBlockValue(lines, i + 1);
                    map.put(key, parsed.value());
                    i = parsed.nextIndex();
                    continue;
                }
            }
            map.put(key, parseScalarOrJson(value));
            i++;
        }
        return new ParsedMap(map, i);
    }

    private static BlockValue parseBlockValue(List<String> lines, int startIndex) {
        int i = startIndex;
        StringBuilder sb = new StringBuilder();
        int braceDepth = 0;
        int bracketDepth = 0;
        boolean inString = false;
        boolean hasStarted = false;
        while (i < lines.size()) {
            String raw = lines.get(i);
            if (!hasStarted) {
                if (raw.isEmpty()) {
                    i++;
                    continue;
                }
                if (isTopLevel(raw))
                    break;
                hasStarted = true;
            }
            String line = raw.trim();
            if (line.isEmpty()) {
                if (sb.length() > 0)
                    sb.append('\n');
                i++;
                continue;
            }
            if (sb.length() > 0)
                sb.append('\n');
            sb.append(line);
            for (int j = 0; j < line.length(); j++) {
                char c = line.charAt(j);
                if (c == '"' && (j == 0 || line.charAt(j - 1) != '\\'))
                    inString = !inString;
                else if (!inString && c == '{')
                    braceDepth++;
                else if (!inString && c == '}')
                    braceDepth--;
                else if (!inString && c == '[')
                    bracketDepth++;
                else if (!inString && c == ']')
                    bracketDepth--;
            }
            if (sb.toString().trim().startsWith("{") || sb.toString().trim().startsWith("[")) {
                if (braceDepth == 0 && bracketDepth == 0 && !inString) {
                    break;
                }
            }
            if (line.contains(":") && !line.startsWith("#") && !line.startsWith("REQUEST:") && !line.startsWith("AUTH:") && !line.startsWith("BASE_URL:")) {
                if (braceDepth == 0 && bracketDepth == 0 && !inString && !line.contains("{") && !line.contains("[")) {
                    // End of a simple multiline string block.
                    break;
                }
            }
            i++;
        }
        String content = sb.toString().trim();
        if (content.isEmpty())
            return new BlockValue("", i);
        Object value = parseScalarOrJson(content);
        return new BlockValue(value, i);
    }

    private static boolean isTopLevel(String line) {
        if (line == null)
            return false;
        String trimmed = line.trim();
        if (trimmed.isEmpty())
            return false;
        String lower = trimmed.toLowerCase(Locale.ROOT);
        return lower.startsWith("request:") || lower.startsWith("auth:") || lower.startsWith("base_url:")
                || lower.startsWith("base-url:") || lower.startsWith("base url:");
    }

    private static boolean hasKey(String line, String key) {
        if (line == null || line.isBlank())
            return false;
        int idx = line.indexOf(':');
        if (idx < 0)
            return false;
        return line.substring(0, idx).trim().equalsIgnoreCase(key);
    }

    private static String valueAfterColon(String line, String key) {
        int idx = line.indexOf(':');
        if (idx < 0)
            return "";
        String prefix = line.substring(0, idx).trim();
        if (prefix.equalsIgnoreCase(key))
            return line.substring(idx + 1).trim();
        return line.substring(idx + 1).trim();
    }

    private static String cleanKey(String key) {
        return key.trim();
    }

    private static int parseInt(Object value) {
        return Integer.parseInt(String.valueOf(value).replaceAll("[^0-9-]", ""));
    }

    private static String[] readSimpleLine(List<String> lines, int startIndex) {
        for (int i = startIndex; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty() || line.startsWith("#"))
                continue;
            if (isTopLevel(line))
                return new String[] { "", String.valueOf(i) };
            if (line.startsWith("http://") || line.startsWith("https://") || line.startsWith("/") || line.startsWith("{{"))
                return new String[] { line, String.valueOf(i + 1) };
            int idx = line.indexOf(':');
            if (idx >= 0) {
                String key = cleanKey(line.substring(0, idx));
                String value = line.substring(idx + 1).trim();
                if (value.isEmpty())
                    return new String[] { "", String.valueOf(i + 1) };
                return new String[] { value, String.valueOf(i + 1) };
            }
        }
        return new String[] { "", String.valueOf(lines.size()) };
    }

    private record ParsedMap(Map<String, Object> map, int nextIndex) {
    }

    private record BlockValue(Object value, int nextIndex) {
    }

    private record RequestParseResult(ApiTest test, int nextIndex) {
    }
}
