package org.conjecturelens;

import static org.junit.jupiter.api.Assertions.*;
import static org.conjecturelens.Fixtures.object;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class JevRemainingPilotTest {
    @TempDir Path temp;
    private String req(String id){return JevRemainingPilot.requestFor("Claim "+id,"Evidence "+id);}
    private Path binding() throws Exception {
        List<JevBoundedPilot.Case> all=new ArrayList<>(); List<Object> fixture=new ArrayList<>();
        for(int i=0;i<240;i++){String id="scifact-"+(i+1),request=req(id),key="cl0106:"+id;var c=JevBoundedPilot.caseOf(id,request,key);all.add(c);fixture.add(object("id",id,"provenance","synthetic","claim","Claim "+id,"evidenceId","e"+i,"evidenceText","Evidence "+id,"expectedLabel","NEI","rationale","private"));}
        Path fixturePath=temp.resolve("fixture.json");Files.writeString(fixturePath,Json.encode(object("version","v4","cases",fixture)));
        List<Object> first=new ArrayList<>();for(var c:all.subList(0,24))first.add(object("id",c.id(),"request",c.request(),"requestHash",c.requestHash(),"idempotencyKey",c.idempotencyKey()));
        Path plan=temp.resolve("plan.json");Files.writeString(plan,Json.encode(object("status","offline-jev-diagnostic-plan","model","jev-1.14","cases",first)));
        StringBuilder journal=new StringBuilder();for(var c:all.subList(0,24)){journal.append(Json.encode(object("event","reserve","caseId",c.id(),"idempotencyKey",c.idempotencyKey()))).append('\n');journal.append(Json.encode(object("event","settle","caseId",c.id()))).append('\n');}
        Path prior=temp.resolve("prior.jsonl");Files.writeString(prior,journal);
        var b=object("runId","task0114-jev-remaining-v1","fixturePath",fixturePath.toString(),"fixtureSha256",Fixtures.hash(Files.readAllBytes(fixturePath)),"priorPlanPath",plan.toString(),"priorPlanSha256",Fixtures.hash(Files.readAllBytes(plan)),"priorJournalPath",prior.toString(),"priorJournalSha256",Fixtures.hash(Files.readAllBytes(prior)),"priorPinnedModelVersion","jev-1.14-20261014","priorCaseIdsSha256",JevRemainingPilot.caseIdsHash(all.subList(0,24)),"priorKeysSha256",JevRemainingPilot.keysHash(all.subList(0,24)),"remainingCaseIdsSha256",JevRemainingPilot.caseIdsHash(all.subList(24,240)),"remainingRowsSha256",JevRemainingPilot.rowsHash(all.subList(24,240)),"canaryCaseId",all.get(24).id(),"baselineModelRevision","baseline-test","baselineArtifactSha256","bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb","approvalReceiptSha256","aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa","monitoredApproval",true,"providerBoundVerified",false);
        Path binding=temp.resolve("binding.json");Files.writeString(binding,Json.encode(b));return binding;
    }
    private Path responses() throws Exception {List<Object> rows=new ArrayList<>();for(int i=0;i<216;i++){String id="dec_"+i;String body=Json.encode(object("id",id,"model","jev-1.14","model_version","jev-1.14-20261014","provider","jev-ai.org","answers",object("evidence_support",object("type","choice","choice","NEI","probabilities",object("SUPPORT",java.math.BigDecimal.valueOf(.1),"CONTRADICT",java.math.BigDecimal.valueOf(.1),"NEI",java.math.BigDecimal.valueOf(.8)),"confidence",java.math.BigDecimal.valueOf(.8))),"usage",object("input_tokens",300,"output_tokens",10,"charged_tokens",300,"charged_credits",0,"wallet","tokens"),"latency_ms",17));rows.add(object("statusCode",200,"body",body,"requestId",id));}Path p=temp.resolve("responses.json");Files.writeString(p,Json.encode(object("responses",rows)));return p;}
    @Test void exactRemaining216ExcludesSettled24AndReplaysThroughCli() throws Exception {Path binding=binding(),journal=temp.resolve("remaining.jsonl");int status=Main.run(new String[]{"jev-remaining-pilot",binding.toString(),responses().toString(),journal.toString(),"--fake"},System.out,System.err);assertEquals(0,status);assertEquals(1081,Files.readAllLines(journal).size());}
    @Test void changedPriorBindingFailsBeforeJournal() throws Exception {Path binding=binding();Files.writeString(binding,Files.readString(binding).replace("\"providerBoundVerified\":false","\"providerBoundVerified\":true"));int status=Main.run(new String[]{"jev-remaining-pilot",binding.toString(),responses().toString(),temp.resolve("bad.jsonl").toString(),"--fake"},System.out,System.err);assertEquals(2,status);assertFalse(Files.exists(temp.resolve("bad.jsonl")));}
}
