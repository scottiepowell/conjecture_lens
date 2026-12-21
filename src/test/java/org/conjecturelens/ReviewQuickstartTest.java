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

/** Offline smoke test for docs/review-quickstart.md using manual demo answers. */
final class ReviewQuickstartTest {
    @Test void documentedNoaaAndUsgsWorkflowUsesFreshStoreAndReloadsJudgment() throws Exception {
        smoke(Path.of("fixtures/task0049/sources/01-noaa-outlook/labeled.json"), Path.of("fixtures/task0069/demo-answers/noaa-manual.txt"), "p1", "fully-supported");
        smoke(Path.of("fixtures/task0049/sources/02-usgs-magnitude/labeled.json"), Path.of("fixtures/task0069/demo-answers/usgs-manual.txt"), "p1", "partly-supported");
    }

    private static void smoke(Path source, Path answer, String id, String judgment) throws Exception {
        Path store = Files.createTempDirectory("review-quickstart-").resolve("reviews.tsv");
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Thread runner = new Thread(() -> Main.run(new String[]{"review-screen", source.toString(), answer.toString(), store.toString(), "0", "1800"}, new PrintStream(output), System.err));
        runner.start();
        String url = null;
        for (int i = 0; i < 100 && url == null; i++) { Thread.sleep(20); String printed = output.toString(StandardCharsets.UTF_8); if (printed.startsWith("http://")) url = printed.trim(); }
        assertNotNull(url);
        String page = get(url);
        assertTrue(page.contains("attached IDs: " + id));
        assertTrue(page.contains("Evidence support:</strong> unverified"));
        int status = post(url, "claim=0&judgment=" + judgment + "&note=quickstart");
        assertEquals(303, status);
        runner.join();
        String reloaded = runAgain(source, answer, store);
        assertTrue(reloaded.contains(judgment));
        assertTrue(reloaded.contains("quickstart"));
    }

    private static String runAgain(Path source, Path answer, Path store) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Thread runner = new Thread(() -> Main.run(new String[]{"review-screen", source.toString(), answer.toString(), store.toString(), "0", "1200"}, new PrintStream(output), System.err));
        runner.start();
        String url = null;
        for (int i = 0; i < 100 && url == null; i++) { Thread.sleep(20); String printed = output.toString(StandardCharsets.UTF_8); if (printed.startsWith("http://")) url = printed.trim(); }
        assertNotNull(url);
        String page = get(url);
        runner.join();
        return page;
    }

    private static String get(String url) throws Exception {
        var response = HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(1)).GET().build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        return response.body();
    }

    private static int post(String url, String body) throws Exception {
        return HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create(url + "review")).timeout(Duration.ofSeconds(1))
            .header("Content-Type", "application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString()).statusCode();
    }
}
