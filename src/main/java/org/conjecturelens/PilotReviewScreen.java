package org.conjecturelens;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/** Opt-in local selector for the fixed Task 0076 evidence-review cases. */
final class PilotReviewScreen implements AutoCloseable {
    private static final List<String> JUDGMENTS = List.of("fully-supported", "partly-supported", "unsupported");
    private static final String MARKER = ".pilot-manifest.json";
    private static final List<Spec> SPECS = List.of(
        new Spec("noaa", "NOAA", "fixtures/task0049/sources/01-noaa-outlook/labeled.json", "fixtures/task0076/pilot-responses/noaa.txt"),
        new Spec("usgs", "USGS", "fixtures/task0049/sources/02-usgs-magnitude/labeled.json", "fixtures/task0076/pilot-responses/usgs.txt"),
        new Spec("handwritten", "Hand-written USGS-derived", "fixtures/task0049/sources/02-usgs-magnitude/labeled.json", "fixtures/task0076/pilot-responses/handwritten.txt")
    );
    private final Path reviewRoot;
    private final Map<String, ReviewCase> cases;
    private final Map<String, List<Expected>> expected;
    private final HttpServer server;

    private PilotReviewScreen(Path reviewRoot, Map<String, ReviewCase> cases, Map<String, List<Expected>> expected, int port) throws IOException {
        this.reviewRoot = reviewRoot.toAbsolutePath().normalize();
        this.cases = cases;
        this.expected = expected;
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        server.createContext("/", this::index);
        server.createContext("/review", this::review);
        server.createContext("/health", e -> send(e, 200, "text/plain; charset=utf-8", "ok\n"));
        server.setExecutor(Executors.newCachedThreadPool(r -> { Thread t = new Thread(r, "conjecture-lens-pilot-review"); t.setDaemon(true); return t; }));
    }

    static PilotReviewScreen open(Path reviewRoot, int port) throws IOException {
        Map<String, ReviewCase> cases = loadCases();
        Path store = reviewRoot.toAbsolutePath().normalize();
        initializeFresh(store, cases);
        return new PilotReviewScreen(store, cases, loadAnswerKey(cases), port);
    }

    static PilotReviewScreen resume(Path reviewRoot, int port) throws IOException {
        Map<String, ReviewCase> cases = loadCases();
        Path store = reviewRoot.toAbsolutePath().normalize();
        validateResume(store, cases);
        return new PilotReviewScreen(store, cases, loadAnswerKey(cases), port);
    }

    private static Map<String, ReviewCase> loadCases() throws IOException {
        Path root = Path.of("").toAbsolutePath().normalize();
        Map<String, ReviewCase> cases = new LinkedHashMap<>();
        for (Spec spec : SPECS) {
            Path source = root.resolve(spec.source()).normalize();
            Path response = root.resolve(spec.response()).normalize();
            if (!source.startsWith(root) || !response.startsWith(root)
                    || !Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)
                    || !Files.isRegularFile(response, LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("fixed pilot fixture is missing: " + spec.slug());
            }
            String sourceText = Files.readString(source);
            String responseText = Files.readString(response);
            var parsed = CitationGrounding.source(sourceText, "json");
            cases.put(spec.slug(), new ReviewCase(spec.slug(), spec.label(), answerId(sourceText, responseText),
                sha256(sourceText), sha256(responseText), parsed, CitationGrounding.claimAttachments(responseText)));
        }
        return cases;
    }

    private static void initializeFresh(Path store, Map<String, ReviewCase> cases) throws IOException {
        if (Files.exists(store) && !Files.isDirectory(store, LinkOption.NOFOLLOW_LINKS)) throw new IOException("pilot review root is not a directory");
        if (Files.exists(store)) {
            try (var entries = Files.list(store)) {
                if (entries.findAny().isPresent()) throw new IOException("pilot review root must be empty");
            }
        } else Files.createDirectories(store);
        Files.writeString(store.resolve(MARKER), marker(cases), StandardCharsets.UTF_8);
    }

    private static void validateResume(Path store, Map<String, ReviewCase> cases) throws IOException {
        if (!Files.isDirectory(store, LinkOption.NOFOLLOW_LINKS)) throw new IOException("pilot resume root is not a directory");
        Path marker = store.resolve(MARKER);
        if (!Files.isRegularFile(marker, LinkOption.NOFOLLOW_LINKS)) throw new IOException("pilot resume marker is missing or symlinked");
        try {
            var object = WireJson.parse(Files.readString(marker));
            if (!object.keySet().equals(java.util.Set.of("version", "cases")) || WireJson.count(object, "version") != 1 || !object.get("cases").isJsonArray()) throw new IOException("pilot resume marker is invalid");
            var entries = object.getAsJsonArray("cases");
            if (entries.size() != cases.size()) throw new IOException("pilot resume marker has unexpected cases");
            int index = 0;
            for (var element : entries) {
                if (!element.isJsonObject()) throw new IOException("pilot resume case is invalid");
                var row = element.getAsJsonObject();
                if (!row.keySet().equals(java.util.Set.of("slug", "label", "source", "response", "answerId", "sourceHash", "responseHash"))) throw new IOException("pilot resume case identity is invalid");
                ReviewCase expected = cases.values().stream().toList().get(index++);
                if (!WireJson.str(row, "slug").equals(expected.slug()) || !WireJson.str(row, "label").equals(expected.label())
                        || !WireJson.str(row, "source").equals(specFor(expected.slug()).source()) || !WireJson.str(row, "response").equals(specFor(expected.slug()).response())
                        || !WireJson.str(row, "answerId").equals(expected.answerId()) || !WireJson.str(row, "sourceHash").equals(expected.sourceHash()) || !WireJson.str(row, "responseHash").equals(expected.responseHash())) throw new IOException("pilot resume fixture identity does not match");
            }
        } catch (RuntimeException e) { throw new IOException("pilot resume marker is invalid", e); }
        var allowed = new java.util.HashSet<>(List.of(MARKER, "noaa.tsv", "usgs.tsv", "handwritten.tsv"));
        try (var entries = Files.list(store)) {
            for (Path entry : entries.toList()) {
                if (!allowed.contains(entry.getFileName().toString()) || Files.isSymbolicLink(entry) || !Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS)) throw new IOException("pilot resume contains unexpected or symlinked content");
                if (!entry.getFileName().toString().equals(MARKER) && readStore(entry).corrupt()) throw new IOException("pilot resume contains a corrupt review store");
            }
        }
    }

    private static Map<String, List<Expected>> loadAnswerKey(Map<String, ReviewCase> cases) throws IOException {
        Path key = Path.of("fixtures/task0076/answer-key.md").toAbsolutePath().normalize();
        Path root = Path.of("").toAbsolutePath().normalize();
        if (!key.startsWith(root) || !Files.isRegularFile(key, LinkOption.NOFOLLOW_LINKS)) throw new IOException("pilot answer key is missing");
        String markdown = Files.readString(key);
        List<KeySpec> specs = List.of(
            new KeySpec("noaa", 0, "### NOAA 1 — expected fully supported", "fully-supported", "Rationale:"),
            new KeySpec("noaa", 1, "### NOAA 2 — expected partially supported", "partly-supported", "Missing caveat:"),
            new KeySpec("usgs", 0, "### USGS 1 — expected fully supported", "fully-supported", "Rationale:"),
            new KeySpec("usgs", 1, "### USGS 2 — expected fully supported", "fully-supported", "Rationale:"),
            new KeySpec("handwritten", 0, "### Hand-written 1 — expected partially supported", "partly-supported", "Missing caveat:"),
            new KeySpec("handwritten", 1, "### Hand-written 2 — expected not supported", "unsupported", "Missing facts:")
        );
        Map<String, List<Expected>> result = new LinkedHashMap<>();
        for (KeySpec spec : specs) {
            int start = markdown.indexOf(spec.heading());
            int end = start < 0 ? -1 : markdown.indexOf("\n### ", start + spec.heading().length());
            if (start < 0) throw new IOException("pilot answer key section is missing");
            if (end < 0) end = markdown.length();
            String section = markdown.substring(start, end);
            String claim = lineValue(section, "Claim:");
            ReviewCase reviewCase = cases.get(spec.slug());
            if (reviewCase == null || spec.index() >= reviewCase.claims().size()) throw new IOException("pilot answer key claim does not match fixture");
            String fixtureClaim = reviewCase.claims().get(spec.index()).claim();
            if (!claim.equals(fixtureClaim) && !fixtureClaim.endsWith(claim)) throw new IOException("pilot answer key claim does not match fixture");
            result.computeIfAbsent(spec.slug(), ignored -> new java.util.ArrayList<>()).add(new Expected(spec.judgment(), paragraphValue(section, spec.rationaleLabel())));
        }
        return result;
    }

    private static String lineValue(String section, String label) throws IOException {
        for (String line : section.split("\\R")) if (line.startsWith(label)) {
            String value = line.substring(label.length()).trim();
            if (value.startsWith("`") && value.endsWith("`")) value = value.substring(1, value.length() - 1);
            return value;
        }
        throw new IOException("pilot answer key claim is missing");
    }

    private static String paragraphValue(String section, String label) throws IOException {
        int start = section.indexOf(label);
        if (start < 0) throw new IOException("pilot answer key rationale is missing");
        start += label.length();
        while (start < section.length() && Character.isWhitespace(section.charAt(start))) start++;
        int end = section.indexOf("\n\n", start);
        if (end < 0) end = section.length();
        String value = section.substring(start, end).trim();
        if (value.isEmpty()) throw new IOException("pilot answer key rationale is empty");
        return value;
    }

    private static Spec specFor(String slug) { return SPECS.stream().filter(spec -> spec.slug().equals(slug)).findFirst().orElseThrow(() -> new IllegalStateException("unknown fixed case")); }
    private static String marker(Map<String, ReviewCase> cases) { return Json.encode(Fixtures.object("version", 1, "cases", cases.values().stream().map(c -> Fixtures.object("slug", c.slug(), "label", c.label(), "source", specFor(c.slug()).source(), "response", specFor(c.slug()).response(), "answerId", c.answerId(), "sourceHash", c.sourceHash(), "responseHash", c.responseHash())).toList())) + "\n"; }

    void start() { server.start(); }
    String url() { return "http://127.0.0.1:" + server.getAddress().getPort() + "/?case=noaa"; }

    private void index(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equals("GET")) { send(exchange, 405, "text/plain; charset=utf-8", "method not allowed\n"); return; }
        String slug = caseParam(exchange.getRequestURI().getRawQuery());
        ReviewCase reviewCase = cases.get(slug);
        if (reviewCase == null) { send(exchange, 404, "text/plain; charset=utf-8", "unknown pilot case\n"); return; }
        send(exchange, 200, "text/html; charset=utf-8", render(reviewCase, readStore(storePath(reviewCase.slug())), savedIndex(exchange.getRequestURI().getRawQuery())));
    }

    private void review(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equals("POST")) { send(exchange, 405, "text/plain; charset=utf-8", "method not allowed\n"); return; }
        Map<String, String> form = form(exchange);
        String slug = form.getOrDefault("case", "");
        ReviewCase reviewCase = cases.get(slug);
        if (reviewCase == null) { send(exchange, 400, "text/plain; charset=utf-8", "invalid pilot case\n"); return; }
        StoreState state = readStore(storePath(slug));
        if (state.corrupt()) { send(exchange, 409, "text/plain; charset=utf-8", state.warning() + " Saves are disabled until the file is repaired.\n"); return; }
        int index;
        try { index = Integer.parseInt(form.getOrDefault("claim", "")); } catch (NumberFormatException e) { send(exchange, 400, "text/plain; charset=utf-8", "invalid claim\n"); return; }
        String judgment = form.getOrDefault("judgment", "");
        if (index < 0 || index >= reviewCase.claims().size() || !JUDGMENTS.contains(judgment)) { send(exchange, 400, "text/plain; charset=utf-8", "invalid review\n"); return; }
        String note = form.getOrDefault("note", "");
        if (note.length() > 1000) { send(exchange, 400, "text/plain; charset=utf-8", "note too long\n"); return; }
        saveReview(storePath(slug), reviewCase.answerId(), index, judgment, note);
        exchange.getResponseHeaders().set("Location", "/?case=" + slug + "&saved=" + index);
        exchange.sendResponseHeaders(303, -1); exchange.close();
    }

    private Path storePath(String slug) { return reviewRoot.resolve(slug + ".tsv"); }

    private String render(ReviewCase reviewCase, StoreState state, int savedIndex) {
        StringBuilder html = new StringBuilder("<!doctype html><html><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"><title>Conjecture Lens evidence review pilot</title>")
            .append("<style>body{font:16px system-ui;max-width:1100px;margin:1.2rem auto;padding:0 1rem}nav{display:flex;flex-wrap:wrap;gap:.5rem;margin:.7rem 0 1.2rem}nav a{padding:.55rem .7rem;border:1px solid #888;border-radius:.35rem;text-decoration:none}nav a[aria-current=page]{background:#eee;font-weight:700}article{border:1px solid #ccc;padding:1rem;margin:1rem 0}pre{white-space:pre-wrap;background:#f5f5f5;padding:.6rem}.status{color:#555}.saved{color:#176b2c;font-weight:700}label{display:block;margin:.7rem 0}select,input,button{font:inherit;max-width:100%}input{width:min(100%,38rem);padding:.35rem}button{padding:.45rem .8rem}@media(max-width:600px){body{margin:.6rem auto;padding:0 .6rem}article{padding:.7rem}nav a{flex:1;text-align:center}}</style></head><body>")
            .append("<h1>Evidence review pilot</h1><p class=status>Offline Task 0076 cases. The answer-key file is not served; an expected judgment unlocks only after that claim is saved.</p><nav aria-label=\"Pilot cases\">");
        for (ReviewCase candidate : cases.values()) {
            html.append("<a href=\"/?case=").append(candidate.slug()).append("\"");
            if (candidate.slug().equals(reviewCase.slug())) html.append(" aria-current=\"page\"");
            html.append(">Select ").append(esc(candidate.label())).append("</a>");
        }
        html.append("</nav><p class=status>Case: <strong>").append(esc(reviewCase.label())).append("</strong></p>");
        Map<String, Map<String, String>> reviews = state.reviews();
        for (int i = 0; i < reviewCase.claims().size(); i++) {
            var claim = reviewCase.claims().get(i);
            List<String> ids = claim.ids();
            html.append("<article><h2>Claim ").append(i + 1).append("</h2><details><summary>Review ID</summary><code>").append(esc(reviewCase.answerId() + ":claim-" + i)).append("</code></details>")
                .append("<p><strong>Claim:</strong> ").append(esc(claim.claim())).append("</p><p><strong>Attachment:</strong> ").append(esc(ids.isEmpty() ? "missing citation" : "attached IDs: " + String.join(", ", ids))).append("</p>");
            if (ids.isEmpty()) html.append("<p><strong>Evidence:</strong> unresolved; no cited source excerpt.</p>");
            for (String id : ids) {
                String excerpt = reviewCase.source().textById().get(id);
                html.append("<p><strong>Source ").append(esc(id)).append("</strong> — ").append(excerpt == null ? "<em>unresolved unknown ID</em>" : esc(excerpt)).append("</p>");
            }
            html.append("<p><strong>Evidence support:</strong> unverified; citation validity does not establish semantic support.</p>");
            Map<String, String> saved = reviews.getOrDefault(reviewCase.answerId(), Map.of());
            String judgment = saved.getOrDefault("claim-" + i + ".judgment", "unreviewed");
            String note = saved.getOrDefault("claim-" + i + ".note", "");
            if (savedIndex == i) html.append("<p role=status class=saved>Review saved</p>");
            html.append("<p><strong>Judgment:</strong> ").append(esc(judgment)).append("</p><form method=post action=/review><input type=hidden name=case value=\"").append(escAttr(reviewCase.slug())).append("\"><input type=hidden name=claim value=\"").append(i).append("\"><label>Decision <select name=judgment>");
            for (String option : JUDGMENTS) html.append("<option value=\"").append(option).append("\"").append(option.equals(judgment) ? " selected" : "").append(">").append(option).append("</option>");
            html.append("</select></label><label>Note <input name=note maxlength=1000 value=\"").append(escAttr(note)).append("\"></label><button type=submit>Save</button></form>");
            if (saved.containsKey("claim-" + i + ".judgment")) {
                Expected answer = expected.getOrDefault(reviewCase.slug(), List.of()).get(i);
                html.append("<details class=expected><summary>Show expected judgment</summary><p><strong>Expected judgment:</strong> ").append(esc(answer.judgment())).append("</p><p><strong>Expected rationale:</strong> ").append(esc(answer.rationale())).append("</p></details>");
            }
            html.append("</article>");
        }
        return html.append("</body></html>").toString();
    }

    private static StoreState readStore(Path store) {
        if (!Files.exists(store)) return new StoreState(new LinkedHashMap<>(), false, "");
        if (!Files.isRegularFile(store, LinkOption.NOFOLLOW_LINKS)) return new StoreState(new LinkedHashMap<>(), true, "Review store is not a regular file.");
        Map<String, Map<String, String>> all = new LinkedHashMap<>();
        try {
            var decoder = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT);
            String content = decoder.decode(java.nio.ByteBuffer.wrap(Files.readAllBytes(store))).toString(); int lineNumber = 0;
            for (String line : content.split("\\R", -1)) { lineNumber++; if (line.isBlank()) continue; String[] parts = line.split("\\t", -1);
                if (parts.length != 4 || !parts[0].matches("[0-9a-f]{64}") || !parts[1].matches("claim-[0-9]+") || !JUDGMENTS.contains(parts[2])) return new StoreState(new LinkedHashMap<>(), true, "Review store has an invalid row at line " + lineNumber + ".");
                try { Base64.getUrlDecoder().decode(parts[3]); } catch (IllegalArgumentException e) { return new StoreState(new LinkedHashMap<>(), true, "Review store has invalid note encoding at line " + lineNumber + "."); }
                Map<String, String> answer = all.computeIfAbsent(parts[0], ignored -> new LinkedHashMap<>()); answer.put(parts[1] + ".judgment", parts[2]); answer.put(parts[1] + ".note", new String(Base64.getUrlDecoder().decode(parts[3]), StandardCharsets.UTF_8));
            }
        } catch (IOException e) { return new StoreState(new LinkedHashMap<>(), true, "Review store could not be read."); }
        return new StoreState(all, false, "");
    }

    private static synchronized void saveReview(Path store, String answerId, int index, String judgment, String note) throws IOException {
        Map<String, Map<String, String>> all = new LinkedHashMap<>();
        if (Files.exists(store)) {
            if (!Files.isRegularFile(store, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Review store is not a regular file.");
            var decoder = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT);
            String content;
            try { content = decoder.decode(java.nio.ByteBuffer.wrap(Files.readAllBytes(store))).toString(); } catch (CharacterCodingException e) { throw new IOException("Review store is not valid UTF-8.", e); }
            for (String line : content.split("\\R", -1)) { if (line.isBlank()) continue; String[] parts = line.split("\\t", -1); if (parts.length != 4 || !parts[0].matches("[0-9a-f]{64}") || !parts[1].matches("claim-[0-9]+") || !JUDGMENTS.contains(parts[2])) throw new IOException("invalid review store"); Map<String, String> row = all.computeIfAbsent(parts[0], ignored -> new LinkedHashMap<>()); row.put(parts[1] + ".judgment", parts[2]); row.put(parts[1] + ".note", new String(Base64.getUrlDecoder().decode(parts[3]), StandardCharsets.UTF_8)); }
        }
        Map<String, String> answer = all.computeIfAbsent(answerId, ignored -> new LinkedHashMap<>()); answer.put("claim-" + index + ".judgment", judgment); answer.put("claim-" + index + ".note", note);
        Files.createDirectories(store.toAbsolutePath().getParent()); Path temp = store.resolveSibling(store.getFileName() + ".tmp"); StringBuilder text = new StringBuilder();
        all.forEach((id, claims) -> claims.forEach((key, value) -> { if (key.endsWith(".judgment")) { String claim = key.substring(0, key.length() - ".judgment".length()); text.append(id).append('\t').append(claim).append('\t').append(value).append('\t').append(Base64.getUrlEncoder().encodeToString(claims.getOrDefault(claim + ".note", "").getBytes(StandardCharsets.UTF_8))).append('\n'); }}));
        Files.writeString(temp, text.toString(), StandardCharsets.UTF_8); Files.move(temp, store, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private static String caseParam(String query) { if (query != null) for (String part : query.split("&")) { String[] pair = part.split("=", 2); if (pair.length == 2 && pair[0].equals("case")) return URLDecoder.decode(pair[1], StandardCharsets.UTF_8); } return "noaa"; }
    private static int savedIndex(String query) { if (query != null) for (String part : query.split("&")) { String[] pair = part.split("=", 2); if (pair.length == 2 && pair[0].equals("saved")) try { return Integer.parseInt(pair[1]); } catch (NumberFormatException ignored) {} } return -1; }
    private static Map<String, String> form(HttpExchange exchange) throws IOException { Map<String, String> result = new LinkedHashMap<>(); for (String pair : new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8).split("&")) { if (pair.isEmpty()) continue; String[] parts = pair.split("=", 2); result.put(URLDecoder.decode(parts[0], StandardCharsets.UTF_8), URLDecoder.decode(parts.length == 1 ? "" : parts[1], StandardCharsets.UTF_8)); } return result; }
    private static void send(HttpExchange exchange, int status, String type, String body) throws IOException { byte[] bytes = body.getBytes(StandardCharsets.UTF_8); exchange.getResponseHeaders().set("Content-Type", type); exchange.sendResponseHeaders(status, bytes.length); try (var out = exchange.getResponseBody()) { out.write(bytes); } }
    private static String answerId(String source, String response) { return sha256(source + "\n---answer---\n" + response); }
    private static String sha256(String value) { try { byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)); StringBuilder out = new StringBuilder(); for (byte b : digest) out.append("%02x".formatted(b)); return out.toString(); } catch (Exception e) { throw new IllegalStateException(e); } }
    private static String esc(String value) { return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;"); }
    private static String escAttr(String value) { return esc(value).replace("'", "&#39;"); }
    @Override public void close() { server.stop(0); }

    private record Spec(String slug, String label, String source, String response) {}
    private record KeySpec(String slug, int index, String heading, String judgment, String rationaleLabel) {}
    private record Expected(String judgment, String rationale) {}
    private record ReviewCase(String slug, String label, String answerId, String sourceHash, String responseHash, CitationGrounding.Source source, List<CitationGrounding.ClaimAttachment> claims) {}
    private record StoreState(Map<String, Map<String, String>> reviews, boolean corrupt, String warning) {}
}
