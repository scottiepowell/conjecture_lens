package org.conjecturelens;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static org.conjecturelens.ProviderTransport.Endpoint;
import static org.conjecturelens.WireJson.*;
import static org.conjecturelens.Fixtures.object;

/** Exact remaining-216 monitored seam; Task 0113 cases are excluded before dispatch. */
final class JevRemainingPilot {
    private static final String RUN_ID = "task0114-jev-remaining-v1";
    private static final String ENDPOINT = "https://jev-ai.org/api/v1/systemone/";
    private static final Set<String> BINDING_FIELDS = Set.of("runId", "fixturePath", "fixtureSha256", "priorPlanPath",
        "priorPlanSha256", "priorJournalPath", "priorJournalSha256", "priorPinnedModelVersion", "priorCaseIdsSha256",
        "priorKeysSha256", "remainingCaseIdsSha256", "remainingRowsSha256", "canaryCaseId", "baselineModelRevision",
        "baselineArtifactSha256", "approvalReceiptSha256", "monitoredApproval", "providerBoundVerified");
    private static final String[] LABELS = {"CONTRADICT", "NEI", "SUPPORT"};
    private JevRemainingPilot() {}

    static java.util.Map<String,Object> runFake(Path bindingPath, Path responsesPath, Path journal) throws IOException {
        Verified v = verify(bindingPath);
        if (!v.binding().get("monitoredApproval").getAsBoolean() || v.binding().get("providerBoundVerified").getAsBoolean())
            throw new Failure(Failure.Code.LIVE_DISABLED);
        JsonArray rows = parse(Files.readString(responsesPath)).getAsJsonArray("responses");
        if (rows == null || rows.size() != 216) throw new Failure(Failure.Code.INVALID_FIXTURE);
        var responses = new ArrayList<JsonObject>(); for (var x : rows) { if (!x.isJsonObject()) throw new Failure(Failure.Code.INVALID_FIXTURE); responses.add(x.getAsJsonObject()); }
        var fake = new FakeTransport(responses);
        var approval = new JevBoundedPilot.ApprovalManifest(false, false, false, false, 216, 500000, 32000, 0);
        var result = JevBoundedPilot.run(v.remaining(), approval, journal, fake, "offline-remaining-fake", 30, true);
        var out = new LinkedHashMap<String,Object>(result); out.put("runId", RUN_ID); out.put("mode", "monitored-billing");
        out.put("fakeTransport", true); out.put("liveDispatch", false); out.put("providerCalls", 0);
        out.put("providerBoundVerified", false); out.put("excludedSettledCases", 24); out.put("remainingCases", 216); out.put("canaryCaseId", v.remaining().getFirst().id());
        return out;
    }

    static java.util.Map<String,Object> runLive(Path bindingPath, Path journal, Path keyPath, ProviderTransport transport) throws IOException {
        Verified v = verify(bindingPath); JsonObject b = v.binding();
        if (!b.get("monitoredApproval").getAsBoolean() || b.get("providerBoundVerified").getAsBoolean()) throw new Failure(Failure.Code.LIVE_DISABLED);
        String credential = LiveKeys.readJev(keyPath);
        var approval = new JevBoundedPilot.ApprovalManifest(true, true, true, true, 216, 500000, 32000, 0);
        var result = JevBoundedPilot.run(v.remaining(), approval, journal, transport, credential, 30, false, true);
        var out = new LinkedHashMap<String,Object>(result); out.put("runId", RUN_ID); out.put("mode", "monitored-billing");
        out.put("fakeTransport", false); out.put("liveDispatch", true); out.put("providerBoundVerified", false);
        out.put("excludedSettledCases", 24); out.put("remainingCases", 216); out.put("canaryCaseId", v.remaining().getFirst().id()); return out;
    }

    private record Verified(JsonObject binding, List<JevBoundedPilot.Case> remaining) {}

    private static Verified verify(Path bindingPath) throws IOException {
        JsonObject b = read(bindingPath);
        if (!b.keySet().equals(BINDING_FIELDS) || !RUN_ID.equals(str(b,"runId")) || !b.get("monitoredApproval").getAsBoolean()
            || b.get("providerBoundVerified").getAsBoolean() || !str(b,"priorPinnedModelVersion").startsWith("jev-1.14-")
            || !str(b,"approvalReceiptSha256").matches("[0-9a-fA-F]{64}") || !str(b,"baselineArtifactSha256").matches("[0-9a-fA-F]{64}")
            || str(b,"baselineModelRevision").isBlank()) throw new Failure(Failure.Code.INVALID_CONFIG);
        Path fixture=Path.of(str(b,"fixturePath")), plan=Path.of(str(b,"priorPlanPath")), journal=Path.of(str(b,"priorJournalPath"));
        byte[] fixtureBytes=Files.readAllBytes(fixture), planBytes=Files.readAllBytes(plan), journalBytes=Files.readAllBytes(journal);
        if (!Fixtures.hash(fixtureBytes).equalsIgnoreCase(str(b,"fixtureSha256")) || !Fixtures.hash(planBytes).equalsIgnoreCase(str(b,"priorPlanSha256"))
            || !Fixtures.hash(journalBytes).equalsIgnoreCase(str(b,"priorJournalSha256"))) throw new Failure(Failure.Code.INVALID_FIXTURE);
        List<JevBoundedPilot.Case> all=fromFixture(parse(new String(fixtureBytes,StandardCharsets.UTF_8)).getAsJsonArray("cases"));
        List<JevBoundedPilot.Case> first=fromPlan(parse(new String(planBytes,StandardCharsets.UTF_8)).getAsJsonArray("cases"));
        if (all.size()!=240 || first.size()!=24 || !same(all.subList(0,24),first)) throw new Failure(Failure.Code.INVALID_FIXTURE);
        JournalMeta prior=priorJournal(new String(journalBytes,StandardCharsets.UTF_8), first);
        if (!str(b,"priorCaseIdsSha256").equalsIgnoreCase(caseIdsHash(first)) || !str(b,"priorKeysSha256").equalsIgnoreCase(keysHash(first))) throw new Failure(Failure.Code.INVALID_FIXTURE);
        List<JevBoundedPilot.Case> remaining=new ArrayList<>(all.subList(24,all.size()));
        if (!str(b,"remainingCaseIdsSha256").equalsIgnoreCase(caseIdsHash(remaining)) || !str(b,"remainingRowsSha256").equalsIgnoreCase(rowsHash(remaining))
            || !str(b,"canaryCaseId").equals(remaining.getFirst().id()) || prior.settled()!=24) throw new Failure(Failure.Code.INVALID_FIXTURE);
        return new Verified(b,List.copyOf(remaining));
    }

    private record JournalMeta(int settled) {}
    private static JournalMeta priorJournal(String text,List<JevBoundedPilot.Case> first) {
        Set<String> ids=new HashSet<>(),keys=new HashSet<>(); int settled=0;
        for(String line:text.split("\\R")){if(line.isBlank())continue;JsonObject e=parse(line);String kind=str(e,"event");if(kind.equals("reserve")){ids.add(str(e,"caseId"));keys.add(str(e,"idempotencyKey"));} if(kind.equals("settle")) settled++;}
        Set<String> expected=new HashSet<>();for(var c:first)expected.add(c.id());if(!ids.equals(expected)||settled!=24||keys.size()!=24)throw new Failure(Failure.Code.INVALID_FIXTURE);return new JournalMeta(settled);
    }

    private static List<JevBoundedPilot.Case> fromFixture(JsonArray rows){List<JevBoundedPilot.Case> out=new ArrayList<>();for(var x:rows){JsonObject r=x.getAsJsonObject();String id=str(r,"id"),claim=str(r,"claim"),evidence=str(r,"evidenceText");String req=requestFor(claim,evidence);out.add(JevBoundedPilot.caseOf(id,req,"cl0106:"+id));}return out;}
    private static List<JevBoundedPilot.Case> fromPlan(JsonArray rows){List<JevBoundedPilot.Case> out=new ArrayList<>();for(var x:rows){JsonObject r=x.getAsJsonObject();if(!r.keySet().equals(Set.of("id","request","requestHash","idempotencyKey")))throw new Failure(Failure.Code.INVALID_FIXTURE);var c=JevBoundedPilot.caseOf(str(r,"id"),str(r,"request"),str(r,"idempotencyKey"));if(!c.requestHash().equalsIgnoreCase(str(r,"requestHash")))throw new Failure(Failure.Code.INVALID_FIXTURE);out.add(c);}return out;}
    static String requestFor(String claim,String evidence){return Json.encode(object("model","jev-1.14","questions",object("evidence_support",object("criteria",object("CONTRADICT","The supplied evidence conflicts with the claim.","NEI","The supplied evidence neither establishes nor contradicts the claim.","SUPPORT","The supplied evidence entails or directly supports the claim; do not use outside knowledge."),"instructions","Classify whether the supplied evidence supports the claim. Use the criteria labels; do not use outside knowledge or add facts.","type","choice")),"state","Claim:\n"+claim+"\n\nEvidence:\n"+evidence));}
    private static boolean same(List<JevBoundedPilot.Case>a,List<JevBoundedPilot.Case>b){if(a.size()!=b.size())return false;for(int i=0;i<a.size();i++)if(!a.get(i).id().equals(b.get(i).id())||!a.get(i).requestHash().equalsIgnoreCase(b.get(i).requestHash())||!a.get(i).idempotencyKey().equals(b.get(i).idempotencyKey()))return false;return true;}
    static String caseIdsHash(List<JevBoundedPilot.Case> cs){StringBuilder s=new StringBuilder();for(var c:cs)s.append(c.id()).append('\n');return Fixtures.hash(s.toString().getBytes(StandardCharsets.UTF_8));}
    static String keysHash(List<JevBoundedPilot.Case> cs){StringBuilder s=new StringBuilder();for(var c:cs)s.append(c.idempotencyKey()).append('\n');return Fixtures.hash(s.toString().getBytes(StandardCharsets.UTF_8));}
    static String rowsHash(List<JevBoundedPilot.Case> cs){StringBuilder s=new StringBuilder();for(var c:cs)s.append(c.id()).append('|').append(c.requestHash()).append('|').append(c.idempotencyKey()).append('\n');return Fixtures.hash(s.toString().getBytes(StandardCharsets.UTF_8));}
    private static JsonObject read(Path p)throws IOException{LiveKeys.noSymlinks(p);if(!Files.isRegularFile(p,java.nio.file.LinkOption.NOFOLLOW_LINKS)||Files.size(p)>10_000_000)throw new Failure(Failure.Code.INVALID_FIXTURE);return parse(Files.readString(p));}
    private static final class FakeTransport implements ProviderTransport{private final List<JsonObject> rows;FakeTransport(List<JsonObject> r){rows=r;}public String post(Endpoint e,String c,String id,String b,int t){return send(e,c,id,b,t).body();}public Response send(Endpoint e,String c,String id,String b,int t){if(e!=Endpoint.JEV||!"offline-remaining-fake".equals(c)||rows.isEmpty())throw new Failure(Failure.Code.LIVE_DISABLED);JsonObject r=rows.removeFirst();return new Response(count(r,"statusCode"),str(r,"body"),r.has("requestId")?str(r,"requestId"):null,r.has("errorCode")?str(r,"errorCode"):null,null,null);}}
}
