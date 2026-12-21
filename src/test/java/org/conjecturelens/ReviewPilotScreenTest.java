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
        Session first = start("review-pilot", root);
        String base = first.url().substring(0, first.url().indexOf('?'));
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
        assertTrue(get(base + "?case=usgs&saved=0").body().contains("Review saved"));
        assertTrue(get(base + "?case=usgs").body().contains("second-case-note"));
        assertFalse(get(base + "?case=noaa").body().contains("second-case-note"));
        assertTrue(Files.isRegularFile(root.resolve(".pilot-manifest.json")));
        assertTrue(Files.readString(root.resolve(".pilot-manifest.json")).contains("\"version\":1"));
        assertTrue(Files.isRegularFile(root.resolve("usgs.tsv")));
        assertFalse(Files.exists(root.resolve("noaa.tsv")));
        first.thread().join();

        byte[] markerBefore = Files.readAllBytes(root.resolve(".pilot-manifest.json"));
        byte[] storeBefore = Files.readAllBytes(root.resolve("usgs.tsv"));
        assertEquals(2, Main.run(new String[]{"review-pilot", root.toString(), "0", "1"}, silent(), silent()));
        assertArrayEquals(markerBefore, Files.readAllBytes(root.resolve(".pilot-manifest.json")));
        assertArrayEquals(storeBefore, Files.readAllBytes(root.resolve("usgs.tsv")));

        Session resumed = start("review-pilot-resume", root);
        String resumedBase = resumed.url().substring(0, resumed.url().indexOf('?'));
        String resumedUsgs = get(resumedBase + "?case=usgs").body();
        assertTrue(resumedUsgs.contains("partly-supported"));
        assertTrue(resumedUsgs.contains("second-case-note"));
        assertFalse(get(resumedBase + "?case=noaa").body().contains("second-case-note"));
        resumed.thread().join();
    }

    @Test void resumeRejectsForeignUnexpectedCorruptAndSymlinkedContentWithoutMutation() throws Exception {
        Path valid = Files.createTempDirectory("review-pilot-valid-");
        Session session = start("review-pilot", valid);
        session.thread().join();
        byte[] marker = Files.readAllBytes(valid.resolve(".pilot-manifest.json"));

        Path foreign = Files.createTempDirectory("review-pilot-foreign-");
        Files.writeString(foreign.resolve(".pilot-manifest.json"), new String(marker, StandardCharsets.UTF_8).replace("\"slug\":\"noaa\"", "\"slug\":\"foreign\""));
        Files.writeString(foreign.resolve("extra.txt"), "foreign");
        assertRejectedUnchanged(foreign);

        Path corrupt = Files.createTempDirectory("review-pilot-corrupt-");
        Files.write(corrupt.resolve(".pilot-manifest.json"), marker);
        Files.writeString(corrupt.resolve("usgs.tsv"), "not-a-review-row\n");
        assertRejectedUnchanged(corrupt);

        Path symlinked = Files.createTempDirectory("review-pilot-symlink-");
        Files.write(symlinked.resolve(".pilot-manifest.json"), marker);
        Path outside = Files.createTempFile("review-pilot-outside-", ".tsv");
        Files.writeString(outside, "keep-me\n");
        Files.createSymbolicLink(symlinked.resolve("usgs.tsv"), outside);
        assertRejectedUnchanged(symlinked);
        assertEquals("keep-me\n", Files.readString(outside));
    }

    private static void assertRejectedUnchanged(Path root) throws Exception {
        byte[] marker = Files.readAllBytes(root.resolve(".pilot-manifest.json"));
        byte[] extra = Files.exists(root.resolve("extra.txt")) ? Files.readAllBytes(root.resolve("extra.txt")) : null;
        byte[] store = Files.exists(root.resolve("usgs.tsv"), java.nio.file.LinkOption.NOFOLLOW_LINKS) ? Files.readAttributes(root.resolve("usgs.tsv"), java.nio.file.attribute.BasicFileAttributes.class, java.nio.file.LinkOption.NOFOLLOW_LINKS).isSymbolicLink() ? null : Files.readAllBytes(root.resolve("usgs.tsv")) : null;
        assertEquals(2, Main.run(new String[]{"review-pilot-resume", root.toString(), "0", "1"}, silent(), silent()));
        assertArrayEquals(marker, Files.readAllBytes(root.resolve(".pilot-manifest.json")));
        if (extra != null) assertArrayEquals(extra, Files.readAllBytes(root.resolve("extra.txt")));
        if (store != null) assertArrayEquals(store, Files.readAllBytes(root.resolve("usgs.tsv")));
    }

    private static Session start(String command, Path root) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ByteArrayOutputStream errors = new ByteArrayOutputStream();
        Thread runner = new Thread(() -> Main.run(new String[]{command, root.toString(), "0", "3000"}, new PrintStream(output), new PrintStream(errors)));
        runner.start();
        String url = null;
        for (int i = 0; i < 100 && url == null; i++) { Thread.sleep(20); String printed = output.toString(StandardCharsets.UTF_8); if (printed.startsWith("http://")) url = printed.trim(); }
        assertNotNull(url, errors.toString(StandardCharsets.UTF_8));
        return new Session(url, runner);
    }
    private static PrintStream silent() { return new PrintStream(new ByteArrayOutputStream()); }
    private static HttpResponse<String> get(String url) throws Exception { return HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(1)).GET().build(), HttpResponse.BodyHandlers.ofString()); }
    private static int post(String url, String body) throws Exception { return HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create(url + "review")).timeout(Duration.ofSeconds(1)).header("Content-Type", "application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString()).statusCode(); }
    private record Session(String url, Thread thread) {}
}
