package zeroapi.http;

import zeroapi.environment.VariableResolver;
import zeroapi.model.ApiRequest;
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

    public HttpResponseData send(ApiRequest r) throws java.io.IOException, InterruptedException {
        return send(r, new VariableResolver());
    }

    public HttpResponseData send(ApiRequest r, VariableResolver v) throws java.io.IOException, InterruptedException {
        long s = System.nanoTime();
        HttpResponse<String> x = client.send(builder.build(r, v), HttpResponse.BodyHandlers.ofString());
        return new HttpResponseData(x, (System.nanoTime() - s) / 1_000_000);
    }

    public CompletableFuture<HttpResponseData> sendAsync(ApiRequest r, VariableResolver v) {
        long s = System.nanoTime();
        return client.sendAsync(builder.build(r, v), HttpResponse.BodyHandlers.ofString())
                .thenApply(x -> new HttpResponseData(x, (System.nanoTime() - s) / 1_000_000));
    }
}
