package zeroapi.config;

import zeroapi.model.ApiTest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ZeroFileParser {
    private ZeroFileParser() {
    }

    public static List<ApiTest> parse(String text) {
        if (text == null || text.trim().isEmpty()) {
            return List.of();
        }
        List<String> lines = new ArrayList<>();
        for (String raw : text.split("\\R")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            lines.add(line);
        }
        if (lines.isEmpty()) {
            return List.of();
        }

        List<ApiTest> tests = new ArrayList<>();
        Map<String, Object> globals = new LinkedHashMap<>();
        Map<String, String> envValues = new LinkedHashMap<>();
        globals.put("authBlocks", new ArrayList<Map<String, Object>>());
        globals.put("env", envValues);

        int i = 0;
        while (i < lines.size()) {
            String line = lines.get(i);
            if (ZeroFileSyntax.isAuthBlockStart(line)) {
                ParsedMap parsed = parseSimpleMap(lines, i + 1, true, globals);
                @SuppressWarnings("unchecked")
                Map<String, Object> authConfig = (Map<String, Object>) resolvePlaceholders(parsed.map(), envValues);
                if (!authConfig.isEmpty()) {
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> authBlocks = (List<Map<String, Object>>) globals.get("authBlocks");
                    authBlocks.add(authConfig);
                    globals.put("auth", authConfig);
                }
                i = parsed.nextIndex();
                continue;
            }
            if (ZeroFileSyntax.isBaseUrlBlockStart(line)) {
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
            if (ZeroFileSyntax.isTimeoutBlockStart(line)) {
                String value = line.substring(line.indexOf(':') + 1).trim();
                if (value.isEmpty()) {
                    String[] next = readSimpleLine(lines, i + 1);
                    value = next[0];
                    i = Integer.parseInt(next[1]);
                } else {
                    i++;
                }
                ZeroFileValidator.validateTimeout(value, "Global TIMEOUT");
                globals.put("timeout", value);
                continue;
            }
            if (ZeroFileSyntax.isRequestBlockStart(line)) {
                RequestParseResult parsed = ZeroFileRequestParser.parseRequest(lines, i, globals);
                tests.add(parsed.test());
                i = parsed.nextIndex();
                continue;
            }
            i++;
        }

        if (tests.isEmpty()) {
            throw new IllegalArgumentException("No REQUEST blocks found in .zero file");
        }
        return tests;
    }

    static ParsedMap parseSimpleMap(List<String> lines, int startIndex, boolean allowNestedBlock, Map<String, Object> globals) {
        Map<String, Object> map = new LinkedHashMap<>();
        @SuppressWarnings("unchecked")
        Map<String, String> envValues = (Map<String, String>) globals.getOrDefault("env", new LinkedHashMap<String, String>());
        int i = startIndex;
        while (i < lines.size()) {
            String line = lines.get(i);
            if (line.isEmpty()) {
                i++;
                continue;
            }
            if (ZeroFileSyntax.isEnvAssignment(line)) {
                String envName = ZeroFileSyntax.envNameFromAssignment(line);
                if (envName.isBlank()) {
                    throw new IllegalArgumentException("Malformed environment assignment: " + line);
                }
                String envValue = ZeroFileSyntax.envValueFromAssignment(line);
                envValues.put(envName, envValue);
                globals.put("env", envValues);
                i++;
                continue;
            }
            if (ZeroFileSyntax.isTopLevel(line)
                    || ZeroFileSyntax.hasKey(line, "Method")
                    || ZeroFileSyntax.hasKey(line, "URL")
                    || ZeroFileSyntax.hasKey(line, "Headers")
                    || ZeroFileSyntax.hasKey(line, "Header")
                    || ZeroFileSyntax.hasKey(line, "Body")
                    || ZeroFileSyntax.hasKey(line, "Auth")
                    || ZeroFileSyntax.hasKey(line, "Expected-Status")
                    || ZeroFileSyntax.hasKey(line, "ExpectedStatus")
                    || ZeroFileSyntax.hasKey(line, "Expected-Body")
                    || ZeroFileSyntax.hasKey(line, "ExpectedBody")
                    || ZeroFileSyntax.hasKey(line, "Expected-Response-Header")
                    || ZeroFileSyntax.hasKey(line, "ExpectedResponseHeader")) {
                break;
            }
            int idx = line.indexOf(':');
            if (idx < 0) {
                throw new IllegalArgumentException("Malformed key/value syntax: " + line);
            }
            String key = ZeroFileSyntax.cleanKey(line.substring(0, idx));
            String value = line.substring(idx + 1).trim();
            if (value.isEmpty()) {
                if (!allowNestedBlock) {
                    String[] next = readSimpleLine(lines, i + 1);
                    value = next[0];
                    i = Integer.parseInt(next[1]);
                } else {
                    BlockValue parsed = parseBlockValue(lines, i + 1);
                    map.put(key, resolvePlaceholders(parsed.value(), envValues));
                    i = parsed.nextIndex();
                    continue;
                }
            }
            map.put(key, resolvePlaceholders(ZeroFileValueParser.parseScalarOrJson(value), envValues));
            i++;
        }
        return new ParsedMap(map, i);
    }

    private static Object resolvePlaceholders(Object value, Map<String, String> envValues) {
        if (value == null) {
            return null;
        }
        if (value instanceof String s) {
            if (s.isBlank()) {
                return s;
            }
            try {
                if (envValues != null && !envValues.isEmpty()) {
                    return new zeroapi.environment.VariableResolver(envValues, true).resolve(s);
                }
                return new zeroapi.environment.VariableResolver().resolve(s);
            } catch (IllegalArgumentException ex) {
                return s;
            }
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> out = new LinkedHashMap<>();
            for (var e : map.entrySet()) {
                out.put(String.valueOf(e.getKey()), resolvePlaceholders(e.getValue(), envValues));
            }
            return out;
        }
        if (value instanceof List<?> list) {
            List<Object> out = new ArrayList<>();
            for (Object item : list) {
                out.add(resolvePlaceholders(item, envValues));
            }
            return out;
        }
        return value;
    }

    static BlockValue parseBlockValue(List<String> lines, int startIndex) {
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
                if (ZeroFileSyntax.isTopLevel(raw)) {
                    break;
                }
                hasStarted = true;
            }

            String line = raw.trim();
            if (line.isEmpty()) {
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                i++;
                continue;
            }
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(line);

            for (int j = 0; j < line.length(); j++) {
                char c = line.charAt(j);
                if (c == '"' && (j == 0 || line.charAt(j - 1) != '\\')) {
                    inString = !inString;
                } else if (!inString && c == '{') {
                    braceDepth++;
                } else if (!inString && c == '}') {
                    braceDepth--;
                } else if (!inString && c == '[') {
                    bracketDepth++;
                } else if (!inString && c == ']') {
                    bracketDepth--;
                }
            }

            if (sb.toString().trim().startsWith("{") || sb.toString().trim().startsWith("[")) {
                if (braceDepth == 0 && bracketDepth == 0 && !inString) {
                    break;
                }
            }
            if (line.contains(":") && !line.startsWith("#") && !line.startsWith("REQUEST:")
                    && !line.startsWith("AUTH:") && !line.startsWith("BASE_URL:")) {
                if (braceDepth == 0 && bracketDepth == 0 && !inString && !line.contains("{") && !line.contains("[")) {
                    break;
                }
            }
            i++;
        }

        String content = sb.toString().trim();
        if (content.isEmpty()) {
            return new BlockValue("", i);
        }
        Object value = ZeroFileValueParser.parseScalarOrJson(content);
        return new BlockValue(value, i);
    }

    static String resolveUrl(Object base, String url) {
        if (base == null) {
            return url;
        }
        String baseUrl = String.valueOf(base).trim();
        if (url == null || url.isBlank()) {
            return baseUrl;
        }
        String trimmedUrl = url.trim();
        if (trimmedUrl.startsWith("http://") || trimmedUrl.startsWith("https://")) {
            return trimmedUrl;
        }
        if (trimmedUrl.startsWith("/")) {
            return baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) + trimmedUrl : baseUrl + trimmedUrl;
        }
        return baseUrl.endsWith("/") ? baseUrl + trimmedUrl : baseUrl + "/" + trimmedUrl;
    }

    private static String[] readSimpleLine(List<String> lines, int startIndex) {
        for (int i = startIndex; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (ZeroFileSyntax.isTopLevel(line)) {
                return new String[] { "", String.valueOf(i) };
            }
            if (line.startsWith("http://") || line.startsWith("https://") || line.startsWith("/") || line.startsWith("{{")) {
                return new String[] { line, String.valueOf(i + 1) };
            }
            int idx = line.indexOf(':');
            if (idx >= 0) {
                String value = line.substring(idx + 1).trim();
                if (value.isEmpty()) {
                    return new String[] { "", String.valueOf(i + 1) };
                }
                return new String[] { value, String.valueOf(i + 1) };
            }
        }
        return new String[] { "", String.valueOf(lines.size()) };
    }

    public record ParsedMap(Map<String, Object> map, int nextIndex) {
    }

    public record BlockValue(Object value, int nextIndex) {
    }

    public record RequestParseResult(ApiTest test, int nextIndex) {
    }
}
