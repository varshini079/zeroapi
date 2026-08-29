package zeroapi.config;

import zeroapi.json.JsonParser;
import zeroapi.model.ApiRequest;
import zeroapi.model.ApiTest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CurlFileLoader {
    private CurlFileLoader() {
    }

    public static List<ApiTest> load(String file) throws IOException {
        return load(Path.of(file));
    }

    public static List<ApiTest> load(Path p) throws IOException {
        return parse(Files.readString(p, StandardCharsets.UTF_8));
    }

    public static List<ApiTest> parse(String text) {
        if (text == null || text.isBlank())
            return List.of();
        List<String> commands = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String raw : text.split("\\R")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#"))
                continue;
            if (current.length() > 0)
                current.append(' ');
            current.append(line);
            if (line.endsWith("\\")) {
                current.setLength(current.length() - 1);
                continue;
            }
            commands.add(current.toString());
            current.setLength(0);
        }
        if (current.length() > 0)
            commands.add(current.toString());

        List<ApiTest> tests = new ArrayList<>();
        for (String command : commands) {
            if (!command.toLowerCase(java.util.Locale.ROOT).startsWith("curl"))
                continue;
            tests.add(parseCommand(command));
        }
        if (tests.isEmpty())
            throw new IllegalArgumentException("No curl commands found");
        return tests;
    }

    static ApiTest parseCommand(String command) {
        List<String> tokens = tokenize(command);
        if (tokens.isEmpty())
            throw new IllegalArgumentException("Empty curl command");

        String method = "GET";
        String url = null;
        Map<String, String> headers = new LinkedHashMap<>();
        StringBuilder bodyBuilder = new StringBuilder();
        boolean bodyStarted = false;

        for (int i = 1; i < tokens.size(); i++) {
            String token = tokens.get(i);
            if (token.equals("-X") || token.equals("--request")) {
                if (i + 1 < tokens.size())
                    method = tokens.get(++i).toUpperCase(java.util.Locale.ROOT);
                continue;
            }
            if (token.equals("-H") || token.equals("--header")) {
                if (i + 1 < tokens.size()) {
                    String header = tokens.get(++i);
                    int idx = header.indexOf(':');
                    if (idx > 0) {
                        headers.put(header.substring(0, idx).trim(), header.substring(idx + 1).trim());
                    }
                }
                continue;
            }
            if (token.equals("-d") || token.equals("--data") || token.equals("--data-raw") || token.equals("--data-binary")) {
                if (i + 1 < tokens.size()) {
                    bodyBuilder.append(tokens.get(++i));
                    bodyStarted = true;
                }
                continue;
            }
            if (token.equals("--url")) {
                if (i + 1 < tokens.size())
                    url = tokens.get(++i);
                continue;
            }
            if (token.startsWith("http://") || token.startsWith("https://")) {
                if (url == null)
                    url = token;
                continue;
            }
            if (token.equals("-I") || token.equals("--head")) {
                method = "HEAD";
            }
        }

        if (url == null)
            throw new IllegalArgumentException("curl command is missing a URL");

        ApiRequest request = new ApiRequest(method, url, headers, parseBody(bodyBuilder.toString()));
        if (!bodyBuilder.isEmpty() && !bodyStarted && request.getBody() == null)
            request.setBody(bodyBuilder.toString());

        return new ApiTest("curl request", request);
    }

    private static Object parseBody(String raw) {
        if (raw == null || raw.isBlank())
            return null;
        String trimmed = raw.trim();
        try {
            return JsonParser.parse(trimmed);
        } catch (Exception e) {
            return trimmed;
        }
    }

    static List<String> tokenize(String input) {
        List<String> out = new ArrayList<>();
        StringBuilder token = new StringBuilder();
        boolean inSingle = false;
        boolean inDouble = false;
        boolean escaped = false;
        for (int i = 0; i < input.length(); i++) {
            char ch = input.charAt(i);
            if (escaped) {
                token.append(ch);
                escaped = false;
                continue;
            }
            if (ch == '\\') {
                escaped = true;
                continue;
            }
            if (ch == '\'') {
                inSingle = !inSingle;
                continue;
            }
            if (ch == '"') {
                inDouble = !inDouble;
                continue;
            }
            if (Character.isWhitespace(ch) && !inSingle && !inDouble) {
                if (token.length() > 0) {
                    out.add(token.toString());
                    token.setLength(0);
                }
                continue;
            }
            token.append(ch);
        }
        if (token.length() > 0)
            out.add(token.toString());
        return out;
    }
}
