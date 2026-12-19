package org.conjecturelens;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.net.Authenticator;
import java.net.CookieHandler;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Flow;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSession;
import static org.junit.jupiter.api.Assertions.*;
import static org.conjecturelens.FoundationTest.fails;

class TransportTest {
    /** Captures requests at the HttpClient boundary. No socket, TLS session or real key. */
    static class Client extends HttpClient {
        int attempts, status = 200;
        boolean stall;
        HttpRequest request;
        CompletableFuture<HttpResponse<byte[]>> pending;
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest r, HttpResponse.BodyHandler<T> handler) {
            request = r; attempts++;
            pending = new CompletableFuture<>();
            if (!stall) pending.complete(new HttpResponse<byte[]>() {
                public int statusCode() { return status; }
                public HttpRequest request() { return r; }
                public Optional<HttpResponse<byte[]>> previousResponse() { return Optional.empty(); }
                public HttpHeaders headers() { return HttpHeaders.of(Map.of(), (a,b) -> true); }
                public byte[] body() { return "{}".getBytes(java.nio.charset.StandardCharsets.UTF_8); }
                public Optional<SSLSession> sslSession() { return Optional.empty(); }
                public URI uri() { return r.uri(); }
                public Version version() { return Version.HTTP_1_1; }
            });
            @SuppressWarnings("unchecked") CompletableFuture<HttpResponse<T>> typed = (CompletableFuture<HttpResponse<T>>) (CompletableFuture<?>) pending;
            return typed;
        }
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest r, HttpResponse.BodyHandler<T> h, HttpResponse.PushPromiseHandler<T> p) { return sendAsync(r, h); }
        public <T> HttpResponse<T> send(HttpRequest r, HttpResponse.BodyHandler<T> h) { throw new AssertionError("No blocking send"); }
        public Optional<CookieHandler> cookieHandler() { return Optional.empty(); }
        public Optional<Duration> connectTimeout() { return Optional.of(Duration.ofSeconds(1)); }
        public Redirect followRedirects() { return Redirect.NEVER; }
        public Optional<ProxySelector> proxy() { return Optional.empty(); }
        public SSLContext sslContext() { throw new UnsupportedOperationException(); }
        public SSLParameters sslParameters() { return new SSLParameters(); }
        public Optional<Authenticator> authenticator() { return Optional.empty(); }
        public Version version() { return Version.HTTP_1_1; }
        public Optional<Executor> executor() { return Optional.empty(); }
        public void shutdownNow() { }
    }
    @Test void endpointsAndCredentialsStaySeparated() {
        Client client = new Client();
        try (var transport = new ProviderTransport.Https(client)) {
            for (var endpoint : ProviderTransport.Endpoint.values()) {
                assertEquals("{}", transport.post(endpoint, "SYNTHETIC_TEST_CREDENTIAL", "test-request-id", "{}", 1));
                assertEquals(endpoint.uri, client.request.uri());
                assertEquals("https", client.request.uri().getScheme());
                assertEquals("POST", client.request.method());
                assertEquals(Optional.of("Bearer SYNTHETIC_TEST_CREDENTIAL"), client.request.headers().firstValue("Authorization"));
                assertEquals(Optional.of("application/json"), client.request.headers().firstValue("Content-Type"));
                assertEquals(endpoint == ProviderTransport.Endpoint.JEV, client.request.headers().firstValue("Idempotency-Key").isPresent());
            }
        }
        assertEquals(3, client.attempts);
        assertEquals("https://jev-ai.org/api/v1/systemone/", ProviderTransport.Endpoint.JEV.uri.toString());
    }
    @ParameterizedTest @ValueSource(ints={301, 308, 400, 401, 409, 422, 429, 500, 503})
    void httpFailuresAreFixedErrorsWithoutRetry(int status) {
        Client client = new Client(); client.status = status;
        try (var transport = new ProviderTransport.Https(client)) {
            fails(Failure.Code.PROVIDER_IO, () -> transport.post(ProviderTransport.Endpoint.JEV, "SYNTHETIC_TEST_CREDENTIAL", "test-request-id", "{}", 1));
            assertEquals(1, client.attempts);
        }
    }
    @Test void fullResponseDeadlineCancelsAndNeverRetries() {
        Client client = new Client(); client.stall = true;
        try (var transport = new ProviderTransport.Https(client)) {
            assertTimeoutPreemptively(Duration.ofSeconds(3), () ->
                fails(Failure.Code.PROVIDER_IO, () -> transport.post(ProviderTransport.Endpoint.NANO, "SYNTHETIC_TEST_CREDENTIAL", "test-request-id", "{}", 1)));
            assertTrue(client.pending.isCancelled()); assertEquals(1, client.attempts);
        }
    }
    @Test void responseBodyLimitCancelsBeforeAllocatingOversizedBody() {
        var body = new ProviderTransport.LimitedBody();
        var cancelled = new java.util.concurrent.atomic.AtomicBoolean();
        body.onSubscribe(new Flow.Subscription() {
            public void request(long n) { }
            public void cancel() { cancelled.set(true); }
        });
        body.onNext(List.of(ByteBuffer.wrap(new byte[2_000_001])));
        assertTrue(cancelled.get()); assertTrue(body.getBody().toCompletableFuture().isCompletedExceptionally());
    }
}
