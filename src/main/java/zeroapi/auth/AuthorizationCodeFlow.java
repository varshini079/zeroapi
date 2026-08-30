package zeroapi.auth;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import zeroapi.environment.VariableResolver;
import java.awt.Desktop;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class AuthorizationCodeFlow {
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();

    private AuthorizationCodeFlow() {
    }

    public static OAuthToken exchange(Map<String, Object> config, VariableResolver resolver) {
        String tokenUrl = OAuthTokenProvider.resolveString(config, resolver, "tokenUrl");
        if (tokenUrl == null || tokenUrl.isBlank())
            throw new IllegalArgumentException("Missing tokenUrl.");

        String clientId = OAuthTokenProvider.resolveString(config, resolver, "clientId");
        if (clientId == null || clientId.isBlank())
            throw new IllegalArgumentException("Missing clientId.");

        String redirectUri = OAuthTokenProvider.resolveString(config, resolver, "redirectUri", "redirect_uri", "redirectUrl", "redirect_url");
        if (redirectUri == null || redirectUri.isBlank())
            redirectUri = "http://localhost:8080/callback";

        String code = OAuthTokenProvider.resolveString(config, resolver, "code", "authorizationCode", "authCode");
        if (code == null || code.isBlank())
            code = acquireCodeFromBrowser(config, resolver, redirectUri, clientId);

        String codeVerifier = PkceHelper.resolveCodeVerifier(config, resolver);
        boolean usePkce = Boolean.TRUE.equals(config.get("usePkce")) || Boolean.TRUE.equals(config.get("pkce"));
        if (usePkce && (codeVerifier == null || codeVerifier.isBlank())) {
            codeVerifier = PkceHelper.createCodeVerifier();
            config.put("codeVerifier", codeVerifier);
        }

        Map<String, String> form = new LinkedHashMap<>();
        form.put("grant_type", "authorization_code");
        form.put("code", code);
        if (redirectUri != null && !redirectUri.isBlank())
            form.put("redirect_uri", redirectUri);
        if (usePkce && codeVerifier != null && !codeVerifier.isBlank())
            form.put("code_verifier", codeVerifier);
        form.put("client_id", clientId);

        String clientSecret = OAuthTokenProvider.resolveString(config, resolver, "clientSecret");
        if (clientSecret != null && !clientSecret.isBlank())
            form.put("client_secret", clientSecret);

        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(tokenUrl))
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(OAuthTokenProvider.buildFormBody(form), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            return OAuthTokenProvider.parseTokenResponse(response);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("OAuth authorization code flow was interrupted.", e);
        } catch (Exception e) {
            throw new IllegalStateException("Invalid OAuth token endpoint response.", e);
        }
    }

    private static String acquireCodeFromBrowser(Map<String, Object> config, VariableResolver resolver, String redirectUri, String clientId) {
        String authorizationUrl = OAuthTokenProvider.resolveString(config, resolver, "authorizationUrl", "authorizeUrl", "authUrl", "authorization_url", "authorize_url");
        if (authorizationUrl == null || authorizationUrl.isBlank())
            throw new IllegalArgumentException("Missing authorizationUrl.");

        String state = OAuthTokenProvider.resolveString(config, resolver, "state");
        if (state == null || state.isBlank())
            state = UUID.randomUUID().toString();

        String scope = OAuthTokenProvider.resolveString(config, resolver, "scope");
        StringBuilder authUrl = new StringBuilder(authorizationUrl);
        authUrl.append(authUrl.indexOf("?") >= 0 ? '&' : '?')
                .append("response_type=code")
                .append("&client_id=").append(URLEncoder.encode(clientId, StandardCharsets.UTF_8))
                .append("&redirect_uri=").append(URLEncoder.encode(redirectUri, StandardCharsets.UTF_8))
                .append("&state=").append(URLEncoder.encode(state, StandardCharsets.UTF_8));
        if (scope != null && !scope.isBlank())
            authUrl.append("&scope=").append(URLEncoder.encode(scope, StandardCharsets.UTF_8));

        boolean usePkce = Boolean.TRUE.equals(config.get("usePkce")) || Boolean.TRUE.equals(config.get("pkce"));
        String codeVerifier = PkceHelper.resolveCodeVerifier(config, resolver);
        if (usePkce && (codeVerifier == null || codeVerifier.isBlank())) {
            codeVerifier = PkceHelper.createCodeVerifier();
            config.put("codeVerifier", codeVerifier);
        }
        if (usePkce && codeVerifier != null && !codeVerifier.isBlank()) {
            String challenge = PkceHelper.createCodeChallenge(codeVerifier);
            authUrl.append("&code_challenge=").append(URLEncoder.encode(challenge, StandardCharsets.UTF_8));
            authUrl.append("&code_challenge_method=S256");
        }

        return waitForAuthorizationCode(redirectUri, state, authUrl.toString());
    }

    // private static void openBrowser(String url) {
    //     try {
    //         if (Desktop.isDesktopSupported()) {
    //             Desktop.getDesktop().browse(URI.create(url));
    //             return;
    //         }
    //         throw new IllegalStateException("Desktop browser support is unavailable on this platform.");
    //     } catch (Exception e) {
    //         throw new IllegalStateException("Unable to open the browser for OAuth authorization. Open the URL manually: " + url, e);
    //     }
    // }
    private static void openBrowser(String url) {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI.create(url));
                return;
            }
            throw new IllegalStateException("Desktop browser support is unavailable on this platform.");
        } catch (Exception e) {
            throw new IllegalStateException("Unable to open the browser for OAuth authorization. Open the URL manually: " + url, e);
        }
    }

    private static String waitForAuthorizationCode(String redirectUri, String state, String authorizationUrl) {
        URI redirect = URI.create(redirectUri);
        String host = redirect.getHost() == null ? "localhost" : redirect.getHost();
        int port = redirect.getPort() >= 0 ? redirect.getPort() : ("https".equalsIgnoreCase(redirect.getScheme()) ? 443 : 80);
        String path = redirect.getPath() == null || redirect.getPath().isBlank() ? "/" : redirect.getPath();

        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(host, port), 0);
            final String[] codeHolder = new String[1];
            final String[] errorHolder = new String[1];

            server.createContext(path, exchange -> {
                String query = exchange.getRequestURI().getRawQuery();
                String code = null;
                String receivedState = null;
                String error = null;
                if (query != null && !query.isBlank()) {
                    for (String part : query.split("&")) {
                        if (part == null || part.isBlank())
                            continue;
                        String[] pair = part.split("=", 2);
                        String name = pair[0];
                        String value = pair.length > 1 ? java.net.URLDecoder.decode(pair[1], StandardCharsets.UTF_8) : "";
                        if ("code".equals(name))
                            code = value;
                        else if ("state".equals(name))
                            receivedState = value;
                        else if ("error".equals(name))
                            error = value;
                    }
                }
                if (code != null && (state == null || state.isBlank() || state.equals(receivedState))) {
                    codeHolder[0] = code;
                } else if (error != null) {
                    errorHolder[0] = error;
                }

                byte[] response = "Authorization complete. You may close this window.".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=UTF-8");
                exchange.sendResponseHeaders(200, response.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response);
                }
            });

            server.start();
            openBrowser(authorizationUrl);
            for (int i = 0; i < 300; i++) {
                if (codeHolder[0] != null || errorHolder[0] != null) {
                    server.stop(0);
                    break;
                }
                Thread.sleep(100L);
            }
            server.stop(0);

            if (errorHolder[0] != null)
                throw new IllegalStateException("OAuth authorization was denied: " + errorHolder[0]);
            if (codeHolder[0] == null || codeHolder[0].isBlank())
                throw new IllegalStateException("No authorization code was received before the browser callback timed out.");
            return codeHolder[0];
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("OAuth authorization flow was interrupted while waiting for the browser callback.", e);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Unable to capture the OAuth callback from the browser.", e);
        }
    }
}
