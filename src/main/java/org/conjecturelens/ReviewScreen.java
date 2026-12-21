package org.conjecturelens;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.util.Base64;
import java.nio.charset.StandardCharsets;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/** Local-only evidence review screen. It never sends provider requests. */
final class ReviewScreen implements AutoCloseable {
    private static final List<String> JUDGMENTS = List.of("fully-supported", "partly-supported", "unsupported");
    private final Path store;
    private final ReviewCase reviewCase;
    private final HttpServer server;

    private ReviewScreen(Path sourcePath, Path responsePath, Path store, int port) throws IOException {
        this.store = store.toAbsolutePath().normalize();
        String sourceText = Files.readString(sourcePath);
        String responseText = Files.readString(responsePath);
        var source = CitationGrounding.source(sourceText, "json");
        this.reviewCase = new ReviewCase(answerId(sourceText, responseText), source, responseText,
            CitationGrounding.audit(sourceText, "json", responseText),
            CitationGrounding.claimAttachments(responseText));
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        server.createContext("/", this::index);
        server.createContext("/review", this::review);
        server.createContext("/health", e -> send(e, 200, "text/plain; charset=utf-8", "ok\n"));
        server.setExecutor(Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r, "conjecture-lens-review");
            t.setDaemon(true);
            return t;
        }));
    }

    static ReviewScreen open(Path source, Path response, Path store, int port) throws IOException {
        if (!Files.isRegularFile(source) || !Files.isRegularFile(response)) throw new IOException("fixture is not a regular file");
        return new ReviewScreen(source.toAbsolutePath().normalize(), response.toAbsolutePath().normalize(), store, port);
    }

    void start() { server.start(); }
    int port() { return server.getAddress().getPort(); }
    String url() { return "http://127.0.0.1:" + port() + "/"; }

    private void index(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equals("GET")) { send(exchange, 405, "text/plain; charset=utf-8", "method not allowed\n"); return; }
        StoreState state = readStore();
        send(exchange, 200, "text/html; charset=utf-8", render(state, savedIndex(exchange.getRequestURI().getRawQuery())));
    }

    private void review(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equals("POST")) { send(exchange, 405, "text/plain; charset=utf-8", "method not allowed\n"); return; }
        StoreState state = readStore();
        if (state.corrupt()) {
            send(exchange, 409, "text/plain; charset=utf-8", state.warning() + " Saves are disabled until the file is repaired.\n");
            return;
        }
        Map<String, String> form = form(exchange);
        String key = form.getOrDefault("claim", "");
        String judgment = form.getOrDefault("judgment", "");
        int index;
        try { index = Integer.parseInt(key); } catch (NumberFormatException e) { send(exchange, 400, "text/plain; charset=utf-8", "invalid claim\n"); return; }
        if (index < 0 || index >= reviewCase.claims.size() || !JUDGMENTS.contains(judgment)) {
            send(exchange, 400, "text/plain; charset=utf-8", "invalid review\n"); return;
        }
        String note = form.getOrDefault("note", "");
        if (note.length() > 1000) { send(exchange, 400, "text/plain; charset=utf-8", "note too long\n"); return; }
        saveReview(index, judgment, note);
        exchange.getResponseHeaders().set("Location", "/?saved=" + index);
        exchange.sendResponseHeaders(303, -1);
        exchange.close();
    }

    private synchronized StoreState readStore() {
        if (!Files.exists(store)) return new StoreState(new LinkedHashMap<>(), false, "");
        if (!Files.isRegularFile(store)) return new StoreState(new LinkedHashMap<>(), true, "Review store is not a regular file.");
        Map<String, Map<String, String>> all = new LinkedHashMap<>();
        try {
            String content;
            try {
                var decoder = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT);
                content = decoder.decode(java.nio.ByteBuffer.wrap(Files.readAllBytes(store))).toString();
            } catch (CharacterCodingException e) {
                return new StoreState(new LinkedHashMap<>(), true, "Review store is not valid UTF-8.");
            }
            int lineNumber = 0;
            for (String line : content.split("\\R", -1)) {
                lineNumber++;
                if (line.isBlank()) continue;
                String[] parts = line.split("\\t", -1);
                if (parts.length != 4 || !parts[0].matches("[0-9a-f]{64}") || !parts[1].matches("claim-[0-9]+")
                        || !JUDGMENTS.contains(parts[2])) return new StoreState(new LinkedHashMap<>(), true, "Review store has an invalid row at line " + lineNumber + ".");
                try { Base64.getUrlDecoder().decode(parts[3]); }
                catch (IllegalArgumentException e) { return new StoreState(new LinkedHashMap<>(), true, "Review store has invalid note encoding at line " + lineNumber + "."); }
                Map<String, String> answer = all.computeIfAbsent(parts[0], ignored -> new LinkedHashMap<>());
                answer.put(parts[1] + ".judgment", parts[2]);
                answer.put(parts[1] + ".note", new String(Base64.getUrlDecoder().decode(parts[3]), StandardCharsets.UTF_8));
            }
        } catch (IOException e) { return new StoreState(new LinkedHashMap<>(), true, "Review store could not be read."); }
        return new StoreState(all, false, "");
    }

    private synchronized void saveReview(int index, String judgment, String note) throws IOException {
        Map<String, Map<String, String>> all = readStore().reviews();
        Map<String, String> answer = all.computeIfAbsent(reviewCase.answerId, ignored -> new LinkedHashMap<>());
        answer.put("claim-" + index + ".judgment", judgment);
        answer.put("claim-" + index + ".note", note);
        Files.createDirectories(store.toAbsolutePath().getParent());
        Path temp = store.resolveSibling(store.getFileName() + ".tmp");
        StringBuilder text = new StringBuilder();
        all.forEach((answerId, claims) -> claims.forEach((key, value) -> {
            if (key.endsWith(".judgment")) {
                String claim = key.substring(0, key.length() - ".judgment".length());
                String savedNote = claims.getOrDefault(claim + ".note", "");
                text.append(answerId).append('\t').append(claim).append('\t').append(value).append('\t')
                    .append(Base64.getUrlEncoder().encodeToString(savedNote.getBytes(StandardCharsets.UTF_8))).append('\n');
            }
        }));
        Files.writeString(temp, text.toString(), StandardCharsets.UTF_8);
        Files.move(temp, store, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private String render(StoreState state, int savedIndex) {
        Map<String, Map<String, String>> reviews = state.reviews();
        StringBuilder html = new StringBuilder("<!doctype html><html><head><meta charset=\"utf-8\"><title>Conjecture Lens evidence review</title>")
            .append("<style>body{font:16px system-ui;max-width:1100px;margin:2rem auto;padding:0 1rem}article{border:1px solid #ccc;padding:1rem;margin:1rem 0}pre{white-space:pre-wrap;background:#f5f5f5;padding:.6rem}label{margin-right:.8rem}.status{color:#555}.warning{background:#fff3cd;border:1px solid #c9a227;padding:.8rem}</style></head><body>")
            .append("<h1>Evidence review</h1><p class=status>Answer <code>").append(esc(reviewCase.answerId)).append("</code>. Citation syntax/attachment and semantic evidence support are shown separately.</p>");
        if (state.corrupt()) html.append("<p class=warning><strong>Review store warning:</strong> ").append(esc(state.warning())).append(" Saves are disabled until the file is repaired.</p>");
        for (int i = 0; i < reviewCase.claims.size(); i++) {
            var claim = reviewCase.claims.get(i);
            List<String> ids = claim.ids();
            String attachmentState = ids.isEmpty() ? "missing citation" : "attached IDs: " + String.join(", ", ids);
            html.append("<article><h2>Claim ").append(i + 1).append("</h2><details><summary>Review ID</summary><code>").append(esc(reviewCase.answerId + ":claim-" + i)).append("</code></details>")
                .append("<p><strong>Claim:</strong> ").append(esc(claim.claim())).append("</p><p><strong>Attachment:</strong> ").append(esc(attachmentState)).append("</p>");
            if (savedIndex == i) html.append("<p role=status class=saved>Review saved</p>");
            if (ids.isEmpty()) html.append("<p><strong>Evidence:</strong> unresolved; no cited source excerpt.</p>");
            for (String id : ids) {
                String excerpt = reviewCase.source.textById().get(id);
                html.append("<p><strong>Source ").append(esc(id)).append("</strong> — ").append(excerpt == null ? "<em>unresolved unknown ID</em>" : esc(excerpt)).append("</p>");
            }
            html.append("<p><strong>Evidence support:</strong> unverified; citation validity does not establish semantic support.</p>");
            Map<String, String> saved = reviews.getOrDefault(reviewCase.answerId, Map.of());
            String judgment = saved.getOrDefault("claim-" + i + ".judgment", "unreviewed");
            String note = saved.getOrDefault("claim-" + i + ".note", "");
            html.append("<p><strong>Judgment:</strong> ").append(esc(judgment)).append("</p><form method=post action=/review><input type=hidden name=claim value=\"").append(i).append("\"><label>Decision <select name=judgment>");
            for (String option : JUDGMENTS) html.append("<option value=\"").append(option).append("\"").append(option.equals(judgment) ? " selected" : "").append(">" ).append(option).append("</option>");
            html.append("</select></label><label>Note <input name=note maxlength=1000 value=\"").append(escAttr(note)).append("\"></label><button type=submit>Save</button></form></article>");
        }
        return html.append("</body></html>").toString();
    }

    private static Map<String, String> form(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> result = new LinkedHashMap<>();
        for (String pair : body.split("&")) { if (pair.isEmpty()) continue; String[] parts = pair.split("=", 2); result.put(URLDecoder.decode(parts[0], StandardCharsets.UTF_8), URLDecoder.decode(parts.length == 1 ? "" : parts[1], StandardCharsets.UTF_8)); }
        return result;
    }

    private static int savedIndex(String query) {
        if (query == null) return -1;
        for (String part : query.split("&")) {
            String[] pair = part.split("=", 2);
            if (pair.length == 2 && pair[0].equals("saved")) {
                try { return Integer.parseInt(pair[1]); } catch (NumberFormatException ignored) { return -1; }
            }
        }
        return -1;
    }

    private static void send(HttpExchange exchange, int status, String type, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8); exchange.getResponseHeaders().set("Content-Type", type); exchange.sendResponseHeaders(status, bytes.length); try (var out = exchange.getResponseBody()) { out.write(bytes); }
    }

    private static String answerId(String source, String response) { return sha256(source + "\n---answer---\n" + response); }
    private static String sha256(String value) { try { byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)); StringBuilder out = new StringBuilder(); for (byte b : digest) out.append("%02x".formatted(b)); return out.toString(); } catch (Exception e) { throw new IllegalStateException(e); } }
    private static String esc(String value) { return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;"); }
    private static String escAttr(String value) { return esc(value).replace("'", "&#39;"); }
    @Override public void close() { server.stop(0); }

    private record ReviewCase(String answerId, CitationGrounding.Source source, String response, Map<String, Object> audit, List<CitationGrounding.ClaimAttachment> claims) {}
    private record StoreState(Map<String, Map<String, String>> reviews, boolean corrupt, String warning) {}
}
