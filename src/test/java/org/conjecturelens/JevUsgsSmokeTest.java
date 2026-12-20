package org.conjecturelens;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.HashMap;
import static org.junit.jupiter.api.Assertions.*;
import static org.conjecturelens.Fixtures.object;
import static org.conjecturelens.ProviderTransport.Endpoint;

class JevUsgsSmokeTest {
    @TempDir Path temp;
        static final String LEGACY_SHA = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
    Path source() throws Exception { Path p = temp.resolve("usgs.json"); Files.writeString(p, "{\"paragraphs\":[{\"id\":\"p1\",\"text\":\"Magnitude describes earthquake size.\"},{\"id\":\"p2\",\"text\":\"Intensity measures shaking at a location.\"},{\"id\":\"p3\",\"text\":\"One magnitude can produce many intensities.\"}]}\n"); return p; }
    Path legacy() throws Exception { Path p = temp.resolve("legacy.jsonl"); Files.writeString(p, Json.encode(object("event","header","schemaVersion",1,"maxDecisions",2,"maxCredits",2))+"\n"+Json.encode(object("event","reserve","sequence",1))+"\n"); return p; }
    LiveConfig config(boolean billing) throws Exception {
        var fields = new HashMap<>(LiveConfig.read(Path.of("config/live.properties.example")).fields);
        fields.put("liveEnabled", "true"); fields.put("fixturesApproved", "true"); fields.put("ratesConfirmed", "true"); fields.put("measurementMode", "false");
        fields.put("ledgerDirectory", temp.resolve("ledger").toString()); fields.put("jevMaxCalls", "1"); fields.put("jevMaxInputTokens", "32000"); fields.put("jevMaxCredits", "1"); fields.put("jevMaxInputTokensPerRun", "32000");
        fields.put("maxSpendUsd", "1"); fields.put("nanoMaxSpendUsd", "1"); fields.put("nanoCountUsdPerCall", "0"); fields.put("jevInputUsdPerMillion", billing ? "0.042" : "UNSET"); fields.put("jevCreditUsd", billing ? "0.01" : "UNSET");
        Path nano=temp.resolve("nano.key"), jev=temp.resolve("jev.key"); Files.writeString(nano,"sk-SYNTHETIC_NANO_VALUE_ONLY"); Files.writeString(jev,"sk-jev-SYNTHETIC_JEV_VALUE_ONLY"); Files.setPosixFilePermissions(nano, PosixFilePermissions.fromString("rw-------")); Files.setPosixFilePermissions(jev, PosixFilePermissions.fromString("rw-------")); fields.put("nanoKeyFile",nano.toString()); fields.put("jevKeyFile",jev.toString());
        return new LiveConfig(fields);
    }
    String sourceHash(Path p) throws Exception { return Fixtures.hash(Files.readAllBytes(p)); }
    String fp(Path src, Path legacy) throws Exception { return JevUsgsSmoke.scopeFingerprint(sourceHash(src), Fixtures.hash(Files.readAllBytes(legacy)), "jev-1.14"); }
    @Test void missingBillingEvidenceStopsBeforeScopeOrTransport() throws Exception {
        Path src=source(), legacy=legacy(), scope=temp.resolve("scope.jsonl"), attempt=temp.resolve("attempt.jsonl");
        assertThrows(Failure.class, () -> JevUsgsSmoke.run(tempConfig(false), src, scope, legacy, fp(src, legacy), Fixtures.hash(Files.readAllBytes(legacy)), attempt, sourceHash(src), JevUsgsSmoke.fakeTransport(), true));
        assertFalse(Files.exists(scope)); assertFalse(Files.exists(attempt));
    }
    @Test void fakeCommandUsesOneScopeAndRestartCannotDispatchAgain() throws Exception {
        Path src=source(), legacy=legacy(), scope=temp.resolve("scope.jsonl"), attempt=temp.resolve("attempt.jsonl");
        var result=JevUsgsSmoke.run(tempConfig(true), src, scope, legacy, fp(src, legacy), Fixtures.hash(Files.readAllBytes(legacy)), attempt, sourceHash(src), JevUsgsSmoke.fakeTransport(), true);
        assertEquals(1, result.get("networkCalls")); assertEquals(true, result.get("validLabels"));
        assertThrows(Failure.class, () -> JevUsgsSmoke.run(tempConfig(true), src, scope, legacy, fp(src, legacy), Fixtures.hash(Files.readAllBytes(legacy)), attempt, sourceHash(src), JevUsgsSmoke.fakeTransport(), true));
        assertEquals(2, Files.readAllLines(legacy).size());
    }
    @Test void disconnectLeavesBothJournalsPendingAndRestartCannotDispatch() throws Exception {
        Path src=source(), legacy=legacy(), scope=temp.resolve("scope-disconnect.jsonl"), attempt=temp.resolve("attempt-disconnect.jsonl");
        var calls = new int[1];
        ProviderTransport disconnect = new ProviderTransport() {
            public String post(Endpoint endpoint, String credential, String id, String body, int timeoutSeconds) {
                calls[0]++; throw new Failure(Failure.Code.PROVIDER_IO);
            }
        };
        assertThrows(Failure.class, () -> JevUsgsSmoke.run(tempConfig(true), src, scope, legacy, fp(src, legacy), Fixtures.hash(Files.readAllBytes(legacy)), attempt, sourceHash(src), disconnect, true));
        assertEquals(1, calls[0]);
        assertThrows(Failure.class, () -> JevUsgsSmoke.run(tempConfig(true), src, scope, legacy, fp(src, legacy), Fixtures.hash(Files.readAllBytes(legacy)), attempt, sourceHash(src), JevUsgsSmoke.fakeTransport(), true));
        assertEquals(1, calls[0]);
    }
    @Test void wrongScopeAndAmbiguousPendingAttemptFailClosed() throws Exception {
        Path src=source(), legacy=legacy(), scope=temp.resolve("scope.jsonl"), attempt=temp.resolve("attempt.jsonl");
        assertThrows(Failure.class, () -> JevUsgsSmoke.run(tempConfig(true), src, scope, legacy, "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb", Fixtures.hash(Files.readAllBytes(legacy)), attempt, sourceHash(src), JevUsgsSmoke.fakeTransport(), true));
        try (var j=JevRecoverableAttempt.open(attempt)) { j.reserve(new JevRecoverableAttempt.Intent("a","2026-12-20T12:00:00Z",fp(src, legacy),"conjecture-lens","jev-1.14", "cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc", "corr")); }
        assertThrows(Failure.class, () -> JevUsgsSmoke.run(tempConfig(true), src, scope, legacy, fp(src, legacy), Fixtures.hash(Files.readAllBytes(legacy)), attempt, sourceHash(src), JevUsgsSmoke.fakeTransport(), true));
    }
    Path tempConfig(boolean billing) throws Exception { Path p=temp.resolve(billing?"live-good.properties":"live-missing.properties"); var c=config(billing); StringBuilder b=new StringBuilder(); for(var e:c.fields.entrySet()) b.append(e.getKey()).append('=').append(e.getValue()).append('\n'); Files.writeString(p,b); Files.setPosixFilePermissions(p,PosixFilePermissions.fromString("rw-------")); return p; }
}
