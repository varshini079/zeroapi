package zeroapi.config;

import zeroapi.model.ApiTest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ZeroFileRequestParser {
    private ZeroFileRequestParser() {
    }

    public static ZeroFileParser.RequestParseResult parseRequest(List<String> lines, int startIndex, Map<String, Object> globals) {
        String requestName = "Request";
        String requestLine = lines.get(startIndex).trim();
        if (requestLine.length() > "REQUEST:".length()) {
            requestName = requestLine.substring("REQUEST:".length()).trim();
        }
        if (requestName.isEmpty()) {
            requestName = "Request";
        }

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
            if (ZeroFileSyntax.isTopLevel(line)) {
                break;
            }

            if (ZeroFileSyntax.hasKey(line, "REQUEST-ID") || ZeroFileSyntax.hasKey(line, "Request-Id")
                    || ZeroFileSyntax.hasKey(line, "RequestID") || ZeroFileSyntax.hasKey(line, "requestId")) {
                requestId = ZeroFileSyntax.valueAfterColon(line, "REQUEST-ID");
                if (requestId.isBlank()) {
                    requestId = ZeroFileSyntax.valueAfterColon(line, "requestId");
                }
                i++;
                continue;
            }
            if (ZeroFileSyntax.hasKey(line, "TIMEOUT") || ZeroFileSyntax.hasKey(line, "Timeout")) {
                String timeoutValue = ZeroFileSyntax.valueAfterColon(line, "TIMEOUT");
                if (timeoutValue.isBlank()) {
                    timeoutValue = ZeroFileSyntax.valueAfterColon(line, "Timeout");
                }
                ZeroFileValidator.validateTimeout(timeoutValue, "Request '" + requestName + "'");
                request.put("timeout", timeoutValue);
                i++;
                continue;
            }
            if (ZeroFileSyntax.hasKey(line, "Method")) {
                method = ZeroFileSyntax.valueAfterColon(line, "Method");
                i++;
                continue;
            }
            if (ZeroFileSyntax.hasKey(line, "URL") || ZeroFileSyntax.hasKey(line, "Url")) {
                url = ZeroFileSyntax.valueAfterColon(line, "URL");
                i++;
                continue;
            }
            if (ZeroFileSyntax.hasKey(line, "Headers") || ZeroFileSyntax.hasKey(line, "Header")) {
                ZeroFileParser.ParsedMap parsed = ZeroFileParser.parseSimpleMap(lines, i + 1, false, globals);
                headers.putAll(parsed.map());
                i = parsed.nextIndex();
                continue;
            }
            if (ZeroFileSyntax.hasKey(line, "Body")) {
                String raw = ZeroFileSyntax.valueAfterColon(line, "Body");
                if (raw.isEmpty()) {
                    ZeroFileParser.BlockValue parsed = ZeroFileParser.parseBlockValue(lines, i + 1);
                    body = parsed.value();
                    i = parsed.nextIndex();
                } else {
                    body = ZeroFileValueParser.parseScalarOrJson(raw);
                    i++;
                }
                continue;
            }
            if (ZeroFileSyntax.hasKey(line, "Auth")) {
                ZeroFileParser.ParsedMap parsed = ZeroFileParser.parseSimpleMap(lines, i + 1, true, globals);
                auth = parsed.map();
                ZeroFileValidator.validateAuthConfig(auth, "Request '" + requestName + "'");
                i = parsed.nextIndex();
                continue;
            }
            if (ZeroFileSyntax.hasKey(line, "Expected-Status") || ZeroFileSyntax.hasKey(line, "ExpectedStatus")) {
                String value = ZeroFileSyntax.valueAfterColon(line, "Expected-Status");
                if (value.isBlank()) {
                    value = ZeroFileSyntax.valueAfterColon(line, "ExpectedStatus");
                }
                ZeroFileValidator.validateExpectedStatus(value, "Request '" + requestName + "'");
                contract.put("expectedStatus", Integer.parseInt(value));
                i++;
                continue;
            }
            if (ZeroFileSyntax.hasKey(line, "Expected-Body") || ZeroFileSyntax.hasKey(line, "ExpectedBody")) {
                String value = ZeroFileSyntax.valueAfterColon(line, "Expected-Body");
                if (value.isBlank()) {
                    value = ZeroFileSyntax.valueAfterColon(line, "ExpectedBody");
                }
                contract.put("expectedBody", ZeroFileValueParser.parseScalarOrJson(value));
                i++;
                continue;
            }
            if (ZeroFileSyntax.hasKey(line, "Expected-Response-Header") || ZeroFileSyntax.hasKey(line, "ExpectedResponseHeader")) {
                String value = ZeroFileSyntax.valueAfterColon(line, "Expected-Response-Header");
                if (value.isBlank()) {
                    value = ZeroFileSyntax.valueAfterColon(line, "ExpectedResponseHeader");
                }
                contract.put("responseHeaders", ZeroFileValueParser.parseSimpleHeaderMap(value));
                i++;
                continue;
            }
            if (line.indexOf(':') > 0) {
                ZeroFileValidator.validateMalformedKeyValue(line, i, "Request '" + requestName + "'");
            }
            i++;
        }

        if (url == null) {
            throw new IllegalArgumentException("Request '" + requestName + "' is missing a URL");
        }
        if (requestId == null || requestId.isBlank()) {
            throw new IllegalArgumentException("Request '" + requestName + "' is missing a REQUEST-ID");
        }

        String resolvedUrl = ZeroFileParser.resolveUrl(globals.get("baseUrl"), url);
        request.put("method", method);
        request.put("url", resolvedUrl);
        if (!headers.isEmpty()) {
            request.put("headers", headers);
        }
        if (body != null) {
            request.put("body", body);
        }
        if (globals.containsKey("timeout") && !request.containsKey("timeout")) {
            request.put("timeout", globals.get("timeout"));
        }

        Map<String, Object> resolvedAuth = ZeroFileAuthResolver.resolveAuthForRequest(auth, requestId, globals);
        if (resolvedAuth != null && !resolvedAuth.isEmpty()) {
            request.put("auth", resolvedAuth);
        }

        Map<String, Object> test = new LinkedHashMap<>();
        test.put("name", requestName);
        test.put("requestId", requestId.trim());
        test.put("request", request);
        if (!contract.isEmpty()) {
            test.put("contract", contract);
        }

        ApiTest parsed = TestFileLoader.fromMap(test);
        if (parsed.getRequestId() == null || parsed.getRequestId().isBlank()) {
            parsed.setRequestId(requestId.trim());
        }

        ZeroFileValidator.validateRequest(request, requestName);
        return new ZeroFileParser.RequestParseResult(parsed, i);
    }
}
