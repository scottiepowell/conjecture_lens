package org.conjecturelens;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import static org.conjecturelens.Fixtures.object;
import static org.conjecturelens.WireJson.*;

/** Stable source IDs and a deliberately conservative citation audit. */
final class CitationGrounding {
    private static final Pattern CITATION = Pattern.compile("\\[(?:ID:\\s*)?([A-Za-z0-9_.-]+)\\]");
    private static final Pattern PROSE_ID = Pattern.compile("^\\[([A-Za-z0-9_.-]+)(?:;[^]]+)?\\]\\s*(.*)$");
    private static final Pattern CLAIM_SEPARATOR = Pattern.compile(
        "(?<!U\\.S\\.)(?<=[.!?])\\h+|(?<=U\\.S\\.)\\h++(?!\\p{Ll})|\\R+");

    record Source(List<String> ids, Map<String, String> textById, boolean idsSupplied) {
        Map<String, Object> mapping() { return object("ids", ids, "textById", textById); }
    }

    static Source source(String text, String representation) {
        if (text == null || representation == null) throw new Failure(Failure.Code.INVALID_FIXTURE);
        if ("json".equals(representation)) return jsonSource(text);
        if (!"prose".equals(representation)) throw new Failure(Failure.Code.INVALID_FIXTURE);
        var ids = new ArrayList<String>(); var mapping = new LinkedHashMap<String, String>();
        for (String line : text.split("\\R", -1)) {
            if (line.isBlank()) continue;
            var match = PROSE_ID.matcher(line);
            if (!match.matches()) continue;
            String id = match.group(1), body = match.group(2);
            if (mapping.put(id, body) != null) throw new Failure(Failure.Code.INVALID_FIXTURE);
            ids.add(id);
        }
        return new Source(List.copyOf(ids), Collections.unmodifiableMap(new LinkedHashMap<>(mapping)), !ids.isEmpty());
    }

    private static Source jsonSource(String text) {
        JsonObject root = parse(text); JsonArray paragraphs = root.getAsJsonArray("paragraphs");
        if (paragraphs == null || paragraphs.isEmpty()) throw new Failure(Failure.Code.INVALID_FIXTURE);
        var ids = new ArrayList<String>(); var mapping = new LinkedHashMap<String, String>();
        for (var element : paragraphs) {
            if (!element.isJsonObject()) throw new Failure(Failure.Code.INVALID_FIXTURE);
            JsonObject paragraph = element.getAsJsonObject(); String id = str(paragraph, "id"); String body = str(paragraph, "text");
            if (!id.matches("[A-Za-z0-9_.-]{1,80}") || body.isBlank() || mapping.put(id, body) != null)
                throw new Failure(Failure.Code.INVALID_FIXTURE);
            ids.add(id);
        }
        return new Source(List.copyOf(ids), Collections.unmodifiableMap(new LinkedHashMap<>(mapping)), true);
    }

    static Map<String, Object> audit(String sourceText, String representation, String response) {
        Source source = source(sourceText, representation);
        var cited = new ArrayList<String>(); var unknown = new ArrayList<String>();
        var matcher = CITATION.matcher(response == null ? "" : response);
        while (matcher.find()) {
            String id = matcher.group(1);
            if (source.textById().containsKey(id)) cited.add(id); else unknown.add(id);
        }
        var bare = new ArrayList<String>(); var malformed = new ArrayList<String>();
        var bracketSpans = new ArrayList<int[]>();
        var brackets = Pattern.compile("\\[([^]]*)\\]").matcher(response == null ? "" : response);
        while (brackets.find()) { String token = brackets.group(1); bracketSpans.add(new int[]{brackets.start(), brackets.end()}); if (!token.matches("(?:ID:\\s*)?[A-Za-z0-9_.-]+")) malformed.add(token); }
        for (String id : source.ids()) {
            var occurrences = Pattern.compile("\\b" + Pattern.quote(id) + "\\b").matcher(response == null ? "" : response); boolean outside = false;
            while (occurrences.find()) {
                boolean inside = false; for (int[] span : bracketSpans) if (occurrences.start() >= span[0] && occurrences.end() <= span[1]) { inside = true; break; }
                if (!inside) { outside = true; break; }
            }
            if (outside) bare.add(id);
        }
        var uncited = new ArrayList<String>();
        if (source.idsSupplied()) {
            for (ClaimAttachment claim : claimAttachments(response == null ? "" : response))
                if (claim.ids().isEmpty()) uncited.add(claim.claim());
        }
        var valid = new LinkedHashSet<>(cited);
        return object("idsSupplied", source.idsSupplied(), "requestIds", source.ids(),
            "citedIds", List.copyOf(valid), "unknownIds", List.copyOf(new LinkedHashSet<>(unknown)),
            "bareIds", List.copyOf(new LinkedHashSet<>(bare)), "malformedCitations", List.copyOf(malformed),
            "uncitedClaims", List.copyOf(uncited), "citationValidity", unknown.isEmpty() && bare.isEmpty() && malformed.isEmpty(),
            "claimsRequireCitations", source.idsSupplied(),
            "claimSupport", "unverified; ID validity does not establish semantic support",
            "valid", unknown.isEmpty() && bare.isEmpty() && malformed.isEmpty() && uncited.isEmpty());
    }

    private static List<String> claims(String response) {
        var result = new ArrayList<String>();
        // A model may put a citation after a sentence terminator ("claim. [p1]")
        // even when another sentence follows on the same line. Move only a citation
        // separated by horizontal whitespace before the terminator. Because \h is
        // horizontal whitespace, line and paragraph boundaries remain hard stops.
        String normalized = response.replaceAll(
            "([.!?])\\h+((?:\\[(?:ID:\\h*)?[A-Za-z0-9_.-]+\\])(?:\\h*\\[(?:ID:\\h*)?[A-Za-z0-9_.-]+\\])*)",
            " $2$1");
        var separators = CLAIM_SEPARATOR.matcher(normalized);
        int start = 0; boolean previousHadCitation = false; boolean previousSeparatorWasLineBreak = false;
        while (separators.find()) {
            String claim = claimText(normalized.substring(start, separators.start()),
                previousHadCitation && previousSeparatorWasLineBreak);
            if (!claim.isEmpty() && !claim.matches("[-*•]?\\s*(?:\\[[^]]+\\]|[A-Za-z0-9_.-]+:)\\s*")) {
                result.add(claim);
                previousHadCitation = CITATION.matcher(claim).find();
            }
            previousSeparatorWasLineBreak = separators.group().matches("\\R+");
            start = separators.end();
        }
        String claim = claimText(normalized.substring(start), previousHadCitation && previousSeparatorWasLineBreak);
        if (!claim.isEmpty() && !claim.matches("[-*•]?\\s*(?:\\[[^]]+\\]|[A-Za-z0-9_.-]+:)\\s*")) {
            result.add(claim);
        }
        return result;
    }

    private static String claimText(String raw, boolean suppressLeadingContinuation) {
        String claim = raw.trim();
        // An explicit bullet plus horizontal whitespace starts a distinct list item;
        // its leading citation is intentional. Plain wrapped lines remain conservative.
        if (suppressLeadingContinuation && !claim.matches("^[-*•]\\h+.*")) {
            claim = claim.replaceFirst("^((?:[-*•]\\h*)?)(?:(?:\\[(?:ID:\\h*)?[A-Za-z0-9_.-]+\\])\\h*)+", "$1").trim();
        }
        return claim;
    }

    record ClaimAttachment(String claim, List<String> ids) {}

    static List<ClaimAttachment> claimAttachments(String response) {
        var result = new ArrayList<ClaimAttachment>();
        for (String claim : claims(response)) {
            var ids = new ArrayList<String>();
            var matcher = CITATION.matcher(claim);
            while (matcher.find()) ids.add(matcher.group(1));
            result.add(new ClaimAttachment(claim, List.copyOf(ids)));
        }
        return List.copyOf(result);
    }

    static Map<String, Object> canonicalViews(String labeledJson) {
        Source source = source(labeledJson, "json");
        String prose = source.ids().stream().map(id -> "[" + id + "] " + source.textById().get(id))
            .reduce((a, b) -> a + "\n" + b).orElse("") + "\n";
        var paragraphs = source.ids().stream().map(id -> object("id", id, "text", source.textById().get(id))).toList();
        return object("prose", prose, "json", Json.encode(object("paragraphs", paragraphs)) + "\n", "source", source.mapping());
    }
}
