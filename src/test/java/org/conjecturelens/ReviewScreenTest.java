package org.conjecturelens;

import static org.junit.jupiter.api.Assertions.*;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.Test;

final class ReviewScreenTest {
    private static final Path NOAA = Path.of("fixtures/task0049/sources/01-noaa-outlook/labeled.json");
    private static final Path USGS = Path.of("fixtures/task0049/sources/02-usgs-magnitude/labeled.json");

    @Test void packagedEntryPointReviewsNoaaAndPersistsReloadableJudgment() throws Exception {
        Path dir = Files.createTempDirectory("review-screen-noaa-");
        Path response = dir.resolve("answer.txt");
        Files.writeString(response, "<script>alert(1)</script> [p1]. The context [p2].");
        Path store = dir.resolve("reviews.tsv");
        Session session = start(NOAA, response, store);
        String url = session.url;
        HttpResponse<String> page = get(url);
        String html = page.body();
        assertTrue(html.contains("Evidence review"));
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
        assertFalse(html.contains("<script>alert"));
        assertTrue(html.contains("Evidence support:</strong> unverified"));
        assertTrue(html.contains("Unreviewed") || html.contains("unreviewed"));
        assertTrue(html.contains("<h2>Claim 1</h2>"));
        assertTrue(html.contains("<summary>Review ID</summary>"));
        assertFalse(html.contains("<h2>Claim 1 <code>"));

        String answerId = html.substring(html.indexOf("Answer <code>") + 13, html.indexOf("</code>", html.indexOf("Answer <code>")));
        String body = "claim=0&judgment=fully-supported&note=" + java.net.URLEncoder.encode("checked source", StandardCharsets.UTF_8);
        HttpResponse<String> saved = HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create(url + "review"))
            .timeout(Duration.ofSeconds(1)).header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(303, saved.statusCode());
        assertEquals("/?saved=0", saved.headers().firstValue("Location").orElseThrow());
        assertTrue(get(url + "?saved=0").body().contains("Review saved"));
        session.thread.join();
        String reloaded = runAndGet(NOAA, response, store);
        assertTrue(reloaded.contains("fully-supported"));
        assertTrue(Files.readString(store).contains(answerId + "\tclaim-0\tfully-supported"));
    }

    @Test void packagedEntryPointShowsMissingAndUnknownCitationsForUsgs() throws Exception {
        Path dir = Files.createTempDirectory("review-screen-usgs-");
        Path missing = dir.resolve("missing.txt");
        Files.writeString(missing, "A finding without a citation.");
        String missingHtml = runAndGet(USGS, missing, dir.resolve("missing.tsv"));
        assertTrue(missingHtml.contains("missing citation"));
        assertTrue(missingHtml.contains("unresolved; no cited source excerpt"));

        Path unknown = dir.resolve("unknown.txt");
        Files.writeString(unknown, "A finding [unknown].");
        String unknownHtml = runAndGet(USGS, unknown, dir.resolve("unknown.tsv"));
        assertTrue(unknownHtml.contains("unresolved unknown ID"));
        assertTrue(unknownHtml.contains("attached IDs: unknown"));

        Path rated = dir.resolve("rated.txt");
        Files.writeString(rated, "A finding [p1].");
        Path ratedStore = dir.resolve("rated.tsv");
        Session session = start(USGS, rated, ratedStore);
        assertEquals(303, post(session.url, "claim=0&judgment=unsupported&note=USGS+checked"));
        session.thread.join();
        String reloaded = runAndGet(USGS, rated, ratedStore);
        assertTrue(reloaded.contains("unsupported"));
        assertTrue(reloaded.contains("USGS checked"));
    }

    @Test void malformedStoreWarnsAndRemainsByteForByteUnchangedOnEdit() throws Exception {
        Path dir = Files.createTempDirectory("review-screen-corrupt-");
        Path store = dir.resolve("reviews.tsv");
        byte[] original = "not-a-valid-review-row\n".getBytes(StandardCharsets.UTF_8);
        Files.write(store, original);
        Path response = dir.resolve("answer.txt");
        Files.writeString(response, "A finding [p1].");
        Session session = start(NOAA, response, store);
        String page = get(session.url).body();
        assertTrue(page.contains("Review store warning"));
        assertTrue(page.contains("Saves are disabled"));
        assertEquals(409, post(session.url, "claim=0&judgment=fully-supported&note=must+not+write"));
        session.thread.join();
        assertArrayEquals(original, Files.readAllBytes(store));
    }

    private static String runAndGet(Path source, Path response, Path store) throws Exception {
        Session session = start(source, response, store);
        String html = get(session.url).body();
        session.thread.join();
        return html;
    }

    private static Session start(Path source, Path response, Path store) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Thread runner = new Thread(() -> Main.run(new String[]{"review-screen", source.toString(), response.toString(), store.toString(), "0", "3000"},
            new PrintStream(out), System.err));
        runner.start();
        String url = null;
        for (int i = 0; i < 100 && url == null; i++) {
            Thread.sleep(20);
            String printed = out.toString(StandardCharsets.UTF_8);
            if (printed.startsWith("http://")) url = printed.trim();
        }
        assertNotNull(url, "review URL was not printed");
        return new Session(url, runner);
    }

    private static HttpResponse<String> get(String url) throws Exception {
        HttpResponse<String> response = HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(1)).GET().build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        return response;
    }

    private static int post(String url, String body) throws Exception {
        return HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create(url + "review"))
            .timeout(Duration.ofSeconds(1)).header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString()).statusCode();
    }

    private record Session(String url, Thread thread) {}
}
