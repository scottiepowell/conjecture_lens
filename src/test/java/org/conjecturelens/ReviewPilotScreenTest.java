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

final class ReviewPilotScreenTest {
    @Test void fixedPilotSelectsSecondCaseAndKeepsStoresSeparate() throws Exception {
        Path root = Files.createTempDirectory("review-pilot-");
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Thread runner = new Thread(() -> Main.run(new String[]{"review-pilot", root.toString(), "0", "3000"}, new PrintStream(output), System.err));
        runner.start();
        String url = null;
        for (int i = 0; i < 100 && url == null; i++) { Thread.sleep(20); String printed = output.toString(StandardCharsets.UTF_8); if (printed.startsWith("http://")) url = printed.trim(); }
        assertNotNull(url);
        String base = url.substring(0, url.indexOf('?'));
        String noaa = get(base + "?case=noaa").body();
        assertTrue(noaa.contains("Case: <strong>NOAA</strong>"));
        assertTrue(noaa.contains("NOAA's January 2027 outlook"));
        assertTrue(noaa.contains("Source p1"));
        assertFalse(noaa.contains("answer-key"));
        String usgs = get(base + "?case=usgs").body();
        assertTrue(usgs.contains("Case: <strong>USGS</strong>"));
        assertTrue(usgs.contains("Magnitude measures earthquake size"));
        assertFalse(usgs.contains("NOAA's January 2027 outlook"));
        assertEquals(303, post(base, "case=usgs&claim=0&judgment=partly-supported&note=second-case-note"));
        String saved = get(base + "?case=usgs&saved=0").body();
        assertTrue(saved.contains("Review saved"));
        assertTrue(saved.contains("second-case-note"));
        assertFalse(get(base + "?case=noaa").body().contains("second-case-note"));
        assertTrue(Files.isRegularFile(root.resolve("usgs.tsv")));
        assertFalse(Files.exists(root.resolve("noaa.tsv")));
        assertEquals(404, get(base + "?case=not-allowed").statusCode());
        runner.join();
    }

    private static HttpResponse<String> get(String url) throws Exception {
        return HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(1)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }
    private static int post(String url, String body) throws Exception {
        return HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create(url + "review")).timeout(Duration.ofSeconds(1)).header("Content-Type", "application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString()).statusCode();
    }
}
