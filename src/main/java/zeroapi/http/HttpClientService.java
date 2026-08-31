package zeroapi.http;

import zeroapi.environment.VariableResolver;
import zeroapi.model.ApiRequest;
import zeroapi.model.TimeoutConfig;
import java.net.http.*;
import java.time.*;
import java.util.concurrent.*;

public class HttpClientService {
    private final HttpClient client;
    private final HttpRequestBuilder builder;

    public HttpClientService() {
        this(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(30)).followRedirects(HttpClient.Redirect.NORMAL)
                .build());
    }

    public HttpClientService(HttpClient c) {
        client = c;
        builder = new HttpRequestBuilder();
    }

    public HttpResponseData send(ApiRequest r) throws java.io.IOException, InterruptedException, TimeoutException {
        return send(r, new VariableResolver(), r.getTimeout() != null ? r.getTimeout() : TimeoutConfig.defaultTimeout());
    }

    public HttpResponseData send(ApiRequest r, VariableResolver v) throws java.io.IOException, InterruptedException, TimeoutException {
        return send(r, v, r.getTimeout() != null ? r.getTimeout() : TimeoutConfig.defaultTimeout());
    }

    public HttpResponseData send(ApiRequest r, VariableResolver v, TimeoutConfig timeout) throws java.io.IOException, InterruptedException, TimeoutException {
        long s = System.nanoTime();
        TimeoutConfig effective = timeout == null ? (r.getTimeout() != null ? r.getTimeout() : TimeoutConfig.defaultTimeout()) : timeout;
        try {
            HttpResponse<String> x = client.send(builder.build(r, v, effective), HttpResponse.BodyHandlers.ofString());
            return new HttpResponseData(x, (System.nanoTime() - s) / 1_000_000);
        } catch (HttpTimeoutException e) {
            throw new TimeoutException(effective.timeoutMessage());
        }
    }

    public CompletableFuture<HttpResponseData> sendAsync(ApiRequest r, VariableResolver v) {
        long s = System.nanoTime();
        return client.sendAsync(builder.build(r, v, r.getTimeout() != null ? r.getTimeout() : TimeoutConfig.defaultTimeout()), HttpResponse.BodyHandlers.ofString())
                .thenApply(x -> new HttpResponseData(x, (System.nanoTime() - s) / 1_000_000));
    }
}
