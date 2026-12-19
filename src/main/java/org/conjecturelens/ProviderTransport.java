package org.conjecturelens;

import java.io.ByteArrayOutputStream;
import java.net.Proxy;
import java.net.ProxySelector;
import java.net.SocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;
import java.util.concurrent.TimeUnit;

interface ProviderTransport extends AutoCloseable {
    enum Endpoint {
        JEV("https://jev-ai.org/api/v1/systemone/"),
        COUNT("https://api.openai.com/v1/responses/input_tokens"),
        NANO("https://api.openai.com/v1/responses");
        final URI uri;
        Endpoint(String uri) { this.uri = URI.create(uri); }
    }
    String post(Endpoint endpoint, String credential, String id, String body, int timeoutSeconds);
    @Override default void close() { }

    /** Only this implementation can reach the network. No caller-supplied URLs or redirects. */
    final class Https implements ProviderTransport {
        private final HttpClient client;
        Https(int timeoutSeconds) {
            System.setProperty("jdk.httpclient.disableRetryConnect", "true");
            System.setProperty("jdk.httpclient.enableAllMethodRetry", "false");
            client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(Duration.ofSeconds(timeoutSeconds))
                .proxy(new ProxySelector() {
                    public List<Proxy> select(URI uri) { return List.of(Proxy.NO_PROXY); }
                    public void connectFailed(URI uri, SocketAddress sa, java.io.IOException e) { }
                }).build();
        }
        Https(HttpClient client) { this.client = client; } // Package-private transport test seam.
        public String post(Endpoint endpoint, String credential, String id, String body, int timeoutSeconds) {
            var builder = HttpRequest.newBuilder(endpoint.uri).timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Authorization", "Bearer " + credential).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
            if (endpoint == Endpoint.JEV) builder.header("Idempotency-Key", id);
            var future = client.sendAsync(builder.build(), info -> new LimitedBody());
            try {
                var response = future.get(timeoutSeconds, TimeUnit.SECONDS);
                if (response.statusCode() != 200) throw new Failure(Failure.Code.PROVIDER_IO);
                return new String(response.body(), StandardCharsets.UTF_8);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt(); throw new Failure(Failure.Code.PROVIDER_IO);
            } catch (Exception e) { throw new Failure(Failure.Code.PROVIDER_IO); }
            finally { if (!future.isDone()) future.cancel(true); }
        }
        public void close() { client.shutdownNow(); }
    }
    /** Bound allocation before reading a provider body, including error responses. */
    final class LimitedBody implements HttpResponse.BodySubscriber<byte[]> {
        private final CompletableFuture<byte[]> result = new CompletableFuture<>();
        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        private Flow.Subscription subscription;
        public CompletionStage<byte[]> getBody() { return result; }
        public void onSubscribe(Flow.Subscription s) { subscription = s; s.request(1); }
        public void onNext(List<ByteBuffer> buffers) {
            for (ByteBuffer buffer : buffers) {
                if (bytes.size() + (long) buffer.remaining() > 2_000_000) {
                    subscription.cancel(); result.completeExceptionally(new Failure(Failure.Code.PROVIDER_RESPONSE)); return;
                }
                byte[] next = new byte[buffer.remaining()]; buffer.get(next); bytes.writeBytes(next);
            }
            subscription.request(1);
        }
        public void onError(Throwable t) { result.completeExceptionally(new Failure(Failure.Code.PROVIDER_IO)); }
        public void onComplete() { result.complete(bytes.toByteArray()); }
    }
}
