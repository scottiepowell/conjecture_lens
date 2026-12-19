package org.conjecturelens;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class Fixtures {
    static final List<String> IDS = List.of("library", "bus", "inventory", "museum", "reading");
    static final String PROVENANCE = "Original synthetic text authored for Task 0002; no people or external sources.";
    record Statement(String id, String kind, String text) {
        Map<String, Object> fields() { return object("id", id, "kind", kind, "text", text); }
    }
    record Fixture(String id, String hash, List<Statement> statements, String prose, String json) {}

    static List<Fixture> load() throws IOException {
        var fixtures = new java.util.ArrayList<Fixture>();
        for (String id : IDS) {
            byte[] canonical = resource(id + ".properties");
            var f = Fields.read(new InputStreamReader(new java.io.ByteArrayInputStream(canonical),
                StandardCharsets.UTF_8), Failure.Code.INVALID_FIXTURE);
            Set<String> expected = Set.of("id", "approval", "provenance", "s1.kind", "s1.text",
                "s2.kind", "s2.text", "s3.kind", "s3.text");
            if (!f.keySet().equals(expected) || !id.equals(f.get("id"))
                || !"pending-human-approval".equals(f.get("approval")) || !PROVENANCE.equals(f.get("provenance")))
                throw new Failure(Failure.Code.INVALID_FIXTURE);
            var statements = new java.util.ArrayList<Statement>();
            for (int i = 1; i <= 3; i++) {
                String kind = f.get("s" + i + ".kind");
                String body = f.get("s" + i + ".text");
                if (!(i == 3 ? "qualification" : "observation").equals(kind)
                    || body.isBlank() || body.length() > 1000 || body.chars().anyMatch(Character::isISOControl))
                    throw new Failure(Failure.Code.INVALID_FIXTURE);
                statements.add(new Statement(id + "-s" + i, kind, body));
            }
            String prose = statements.stream().map(s -> "[" + s.id() + "; " + s.kind() + "] " + s.text())
                .collect(java.util.stream.Collectors.joining("\n")) + "\n";
            String json = Json.encode(object("statements", statements.stream().map(Statement::fields).toList())) + "\n";
            if (!prose.equals(new String(resource(id + ".txt"), StandardCharsets.UTF_8))
                || !json.equals(new String(resource(id + ".json"), StandardCharsets.UTF_8)))
                throw new Failure(Failure.Code.INVALID_FIXTURE);
            fixtures.add(new Fixture(id, hash(canonical), List.copyOf(statements), prose, json));
        }
        return List.copyOf(fixtures);
    }
    private static byte[] resource(String name) throws IOException {
        try (var stream = Fixtures.class.getResourceAsStream("/fixtures/" + name)) {
            if (stream == null) throw new Failure(Failure.Code.INVALID_FIXTURE);
            return stream.readAllBytes();
        }
    }
    static String hash(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    static Map<String, Object> object(Object... pairs) {
        var result = new LinkedHashMap<String, Object>();
        for (int i = 0; i < pairs.length; i += 2) result.put((String)pairs[i], pairs[i + 1]);
        return result;
    }
}
