package org.conjecturelens;

import static org.junit.jupiter.api.Assertions.*;
import static org.conjecturelens.Fixtures.object;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class JevMonitoredPilotTest {
    @TempDir Path temp;
    private String request(String id) { return Json.encode(object("model","jev-1.14","state","Claim:\n"+id+"\n\nEvidence:\nFrozen",
        "questions",object("evidence_support",object("type","choice","instructions","Classify supplied evidence.","criteria",object("SUPPORT","supports","CONTRADICT","conflicts","NEI","unclear"))))); }

    private List<JevBoundedPilot.Case> cases() {
        List<JevBoundedPilot.Case> out=new ArrayList<>(); for(int i=0;i<24;i++){String id="scifact-"+i;out.add(JevBoundedPilot.caseOf(id,request(id),"cl0106:"+id));} return out;
    }
    private Path setup(boolean monitored) throws Exception {
        var cs=cases(); List<Object> rows=new ArrayList<>(); for(var c:cs) rows.add(object("id",c.id(),"request",c.request(),"requestHash",c.requestHash(),"idempotencyKey",c.idempotencyKey()));
        Path plan=temp.resolve("plan.json"); Files.writeString(plan,Json.encode(object("status","offline-jev-diagnostic-plan","model","jev-1.14","cases",rows)));
        var binding=object("runId","task0113-jev-monitored-v1","planPath",plan.toString(),"planSha256",Fixtures.hash(Files.readAllBytes(plan)),
            "orderedCaseIdsSha256",JevMonitoredPilot.caseIdsHash(cs),"orderedRowsSha256",JevMonitoredPilot.rowsHash(cs),"canaryCaseId","scifact-0",
            "baselineModelRevision","baseline-test-revision","baselineArtifactSha256","bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
            "approvalReceiptSha256","aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa");
        Path bindingPath=temp.resolve("binding.json"); Files.writeString(bindingPath,Json.encode(binding));
        var manifest=object("schemaVersion",1,"runId","task0113-jev-monitored-v1","mode","monitored-billing","liveEnabled",false,
            "monitoredApproval",monitored,"providerBoundVerified",false,"accountVerified",false,"walletVerified",false,"exposureApproved",false,
            "model","jev-1.14","endpoint","https://jev-ai.org/api/v1/systemone/","maxCalls",24,"maxInputTokens",768000,"maxInputTokensPerCall",32000,"maxCredits",0,
            "canaryCaseId","scifact-0","trustedBindingSha256",Fixtures.hash(Files.readAllBytes(bindingPath)),"cases",rows);
        Path manifestPath=temp.resolve("manifest.json"); Files.writeString(manifestPath,Json.encode(manifest));
        return manifestPath;
    }
    private Path responses(boolean firstBad) throws Exception {
        List<Object> rows=new ArrayList<>(); for(int i=0;i<24;i++){String id="dec_"+i; String model=firstBad&&i==0?"jev-other":"jev-1.14";
            String body=Json.encode(object("id",id,"model",model,"model_version","jev-1.14-20261014","provider","jev-ai.org","answers",object("evidence_support",object("type","choice","choice","NEI","probabilities",object("SUPPORT",java.math.BigDecimal.valueOf(.1),"CONTRADICT",java.math.BigDecimal.valueOf(.1),"NEI",java.math.BigDecimal.valueOf(.8)),"confidence",java.math.BigDecimal.valueOf(.8))),"usage",object("input_tokens",300,"output_tokens",10,"charged_tokens",300,"charged_credits",0,"wallet","tokens"),"latency_ms",17));
            rows.add(object("statusCode",200,"body",body,"requestId",id)); }
        Path p=temp.resolve(firstBad?"bad-responses.json":"responses.json"); Files.writeString(p,Json.encode(object("responses",rows))); return p;
    }

    @Test void monitoredFakeRunsCanaryThenExactlyTwentyThree() throws Exception {
        Path manifest=setup(true), responses=responses(false), journal=temp.resolve("journal.jsonl"); var out=new java.io.ByteArrayOutputStream();
        int status=Main.run(new String[]{"jev-monitored-pilot",manifest.toString(),responses.toString(),journal.toString(),temp.resolve("binding.json").toString(),"--fake"},new java.io.PrintStream(out),System.err);
        assertEquals(0,status); assertTrue(out.toString(StandardCharsets.UTF_8).contains("\"providerBoundVerified\":false")); assertEquals(121,Files.readAllLines(journal).size());
    }

    @Test void badCanaryStopsBeforeAnyRemainingDispatch() throws Exception {
        Path manifest=setup(true), responses=responses(true), journal=temp.resolve("bad.jsonl");
        int status=Main.run(new String[]{"jev-monitored-pilot",manifest.toString(),responses.toString(),journal.toString(),temp.resolve("binding.json").toString(),"--fake"},System.out,System.err);
        assertEquals(2,status); String text=Files.readString(journal); assertTrue(text.contains("scifact-0")); assertFalse(text.contains("scifact-1/2"));
    }

    @Test void missingMonitoredApprovalFailsBeforeJournalCreation() throws Exception {
        Path manifest=setup(false), journal=temp.resolve("missing.jsonl");
        int status=Main.run(new String[]{"jev-monitored-pilot",manifest.toString(),temp.resolve("none.json").toString(),journal.toString(),temp.resolve("binding.json").toString(),"--fake"},System.out,System.err);
        assertEquals(2,status); assertFalse(Files.exists(journal));
    }
}
