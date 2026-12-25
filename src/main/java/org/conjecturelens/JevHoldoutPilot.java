package org.conjecturelens;

import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.*;
import static org.conjecturelens.WireJson.*;
import static org.conjecturelens.Fixtures.object;

/** A separate, fixed 60-case holdout seam; the scoring key is never an input. */
final class JevHoldoutPilot {
    static final String RUN_ID = "task0117-jev-holdout-v1";
    static final String PINNED = "jev-1.14-20261014";
    static final String MANIFEST_SHA = "b1b467e5e56c28149287d825eb6486904432f16feaf33641037c11cb76e7b44f";
    static final String ARCHIVE_SHA = "11c621288d41ac144d29b13b0f8503b3820b7d6e8b1f6ff24dff335c196d76be";
    static final String FROZEN_LOCAL = "5c15bc8f1fa6d88ccc447b08ff0f6a17296a437a";
    static final String CANDIDATE = "6f5cf0a2b59cabb106aca4c287eed12e357e90eb";
    static final int CALLS=60, CAP=120000, RESERVATION=32000;
    private JevHoldoutPilot() {}
    private record Scope(JsonObject json,List<JevBoundedPilot.Case> cases) {}
    private static void require(boolean b) {if(!b) throw new Failure(Failure.Code.INVALID_FIXTURE);}
    private static byte[] read(Path path) throws IOException {
        LiveKeys.noSymlinks(path);
        require(Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS) && Files.size(path)<=2_000_000);
        return Files.readAllBytes(path);
    }
    private static JsonObject parseBytes(byte[] bytes) {return parse(new String(bytes,StandardCharsets.UTF_8));}
    private static Path normalized(Path p) {return p.toAbsolutePath().normalize();}
    private static String hash(byte[] bytes) {return Fixtures.hash(bytes);}
    private static String hashJson(JsonObject j) {return hash(j.toString().getBytes(StandardCharsets.UTF_8));}
    private static List<Integer> ids(JsonArray a,int n) {
        require(a!=null && a.size()==n);
        var out=new ArrayList<Integer>(); var seen=new HashSet<Integer>();
        for(var e:a) {
            require(e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber());
            int id;
            try{id=e.getAsBigDecimal().intValueExact();}catch(ArithmeticException x){throw new Failure(Failure.Code.INVALID_FIXTURE);}
            require(id>=0 && seen.add(id));out.add(id);
        }
        return out;
    }
    private static Scope scope(Path manifest,Path fixture,Path baseline,boolean fake) throws IOException {
        manifest=normalized(manifest);fixture=normalized(fixture);baseline=normalized(baseline);
        byte[] mb=read(manifest),fb=read(fixture),bb=read(baseline);
        String mh=hash(mb);require(fake || MANIFEST_SHA.equals(mh));
        JsonObject m=parseBytes(mb), f=parseBytes(fb), b=parseBytes(bb);
        require(count(m,"manifestVersion")==1 && "SciFact".equals(str(m,"dataset")) && "dev".equals(str(m,"sourceSplit")) &&
            "task0098-scifact-v1".equals(str(m,"seed")) && ARCHIVE_SHA.equals(str(m,"archiveSha256")) &&
            count(m,"sourceClaims")==300 && count(m,"evaluationClaims")==240 && count(m,"reserveClaims")==60);
        var evaluation=ids(m.getAsJsonArray("evaluationClaimIds"),240);
        var reserve=ids(m.getAsJsonArray("reserveClaimIds"),60);
        require(Collections.disjoint(evaluation,reserve));
        require(f.keySet().equals(Set.of("version","split","manifestVersion","sourceArchiveSha256","cases")) &&
            count(f,"version")==1 && count(f,"manifestVersion")==1 && "reserve".equals(str(f,"split")) &&
            ARCHIVE_SHA.equals(str(f,"sourceArchiveSha256")));
        require("offline-task0116-local-baseline".equals(str(b,"status")) && count(b,"caseCount")==60 && CANDIDATE.equals(str(b,"modelRevision")));
        JsonArray rows=f.getAsJsonArray("cases");require(rows!=null && rows.size()==CALLS);
        var cases=new ArrayList<JevBoundedPilot.Case>();
        for(int i=0;i<CALLS;i++){
            var x=rows.get(i); require(x.isJsonObject());var row=x.getAsJsonObject();
            require(row.keySet().equals(Set.of("id","provenance","claim","evidenceId","evidenceText")));
            String id=str(row,"id"),claim=str(row,"claim"),evidence=str(row,"evidenceText"),doc=str(row,"evidenceId");
            require(id.equals("scifact-"+reserve.get(i)) && !claim.isBlank() && !evidence.isBlank() &&
                doc.matches("[0-9]+") && claim.endsWith(" ["+doc+"]"));
            cases.add(JevBoundedPilot.caseOf(id,JevRemainingPilot.requestFor(claim,evidence),"cl0117:"+id));
        }
        JsonObject s=parse(Json.encode(object("runId",RUN_ID,"manifestPath",manifest.toString(),"manifestSha256",mh,
            "fixturePath",fixture.toString(),"fixtureSha256",hash(fb),"baselinePath",baseline.toString(),"baselineSha256",hash(bb),
            "frozenLocalRevision",FROZEN_LOCAL,"baselineModelRevision",CANDIDATE,"modelVersion",PINNED,
            "orderedCaseIdsSha256",JevRemainingPilot.caseIdsHash(cases),"orderedKeysSha256",JevRemainingPilot.keysHash(cases),
            "orderedRowsSha256",JevRemainingPilot.rowsHash(cases),"canaryCaseId",cases.getFirst().id(),
            "maxCalls",CALLS,"maxChargedTokens",CAP,"perCallReservation",RESERVATION,"maxCredits",0,"retries",0,
            "providerBoundVerified",false)));
        return new Scope(s,List.copyOf(cases));
    }
    static Map<String,Object> prepare(Path manifest,Path fixture,Path baseline,Path binding,boolean fake) throws IOException {
        var s=scope(manifest,fixture,baseline,fake);
        var bindingJson=new JsonObject(); bindingJson.add("scope",s.json());
        bindingJson.addProperty("scopeSha256",hashJson(s.json())); bindingJson.addProperty("monitoredApproval",false);
        bindingJson.addProperty("approvalReceiptPath",""); bindingJson.addProperty("approvalReceiptSha256","");
        LiveKeys.noSymlinks(binding);
        Files.writeString(binding,bindingJson.toString(),StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE);
        return summary(s,false);
    }
    private static Map<String,Object> summary(Scope s,boolean approved) {
        return object("status","holdout-preflight","scopeSha256",hashJson(s.json()),"caseCount",CALLS,
            "pinnedModelVersion",PINNED,"maxChargedTokens",CAP,"perCallReservation",RESERVATION,"maxCredits",0,
            "retries",0,"monitoredApproval",approved,"providerBoundVerified",false,"providerCalls",0);
    }
    private static Scope verify(Path binding,boolean fake,boolean live) throws IOException {
        JsonObject x=parseBytes(read(binding));
        require(x.keySet().equals(Set.of("scope","scopeSha256","monitoredApproval","approvalReceiptPath","approvalReceiptSha256")));
        JsonObject p=obj(x,"scope");
        Scope s=scope(Path.of(str(p,"manifestPath")),Path.of(str(p,"fixturePath")),Path.of(str(p,"baselinePath")),fake);
        require(p.equals(s.json()) && hashJson(s.json()).equals(str(x,"scopeSha256")));
        var approved=x.get("monitoredApproval");require(approved.isJsonPrimitive() && approved.getAsJsonPrimitive().isBoolean());
        if(approved.getAsBoolean()) {
            byte[] rb=read(Path.of(str(x,"approvalReceiptPath")));
            require(hash(rb).equals(str(x,"approvalReceiptSha256")));
            JsonObject receipt=parseBytes(rb);
            require(receipt.equals(parse(Json.encode(object("runId",RUN_ID,"scopeSha256",hashJson(s.json()),
                "monitoredApproval",true,"maxCalls",CALLS,"maxChargedTokens",CAP,"maxCredits",0)))));
        } else {
            require(!live && str(x,"approvalReceiptPath").isEmpty() && str(x,"approvalReceiptSha256").isEmpty());
        }
        if(live && fake)throw new Failure(Failure.Code.LIVE_DISABLED);
        return s;
    }
    static Map<String,Object> preflight(Path binding) throws IOException {
        Scope s=verify(binding,false,false);
        return summary(s,parseBytes(read(binding)).get("monitoredApproval").getAsBoolean());
    }
    private static void fresh(Path journal) throws IOException {
        LiveKeys.noSymlinks(journal);if(Files.exists(journal,LinkOption.NOFOLLOW_LINKS)) throw new Failure(Failure.Code.HALTED);
        // Exclusive new file prevents an accidental restart/resume and race.
        Files.createFile(journal,PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
    }
    private static ProviderTransport guard(ProviderTransport delegate) {
        var seen=new HashSet<String>();
        return new ProviderTransport(){
            public String post(Endpoint e,String c,String k,String b,int t){return send(e,c,k,b,t).body();}
            public Response send(Endpoint e,String c,String k,String b,int t){
                if(e!=Endpoint.JEV)throw new Failure(Failure.Code.LIVE_DISABLED);
                var r=delegate.send(e,c,k,b,t);
                // An ambiguous or repeated response is never used to dispatch the next claim.
                if(r.statusCode()==200){
                    String id=str(parse(r.body()),"id");
                    if(!id.startsWith("dec_")||!seen.add(id)) throw new Failure(Failure.Code.INVALID_USAGE);
                }
                return r;
            }
        };
    }
    static Map<String,Object> runFake(Path binding,Path responses,Path journal) throws IOException {
        Scope s=verify(binding,true,false);
        JsonArray a=parseBytes(read(responses)).getAsJsonArray("responses"); require(a!=null&&a.size()==CALLS);
        var queue=new ArrayDeque<JsonObject>();for(var e:a){require(e.isJsonObject());queue.add(e.getAsJsonObject());}
        ProviderTransport fake=new ProviderTransport(){
            public String post(Endpoint e,String c,String k,String b,int t){return send(e,c,k,b,t).body();}
            public Response send(Endpoint e,String c,String k,String b,int t){
                if(e!=Endpoint.JEV||!"offline-holdout-fake".equals(c)||queue.isEmpty())throw new Failure(Failure.Code.LIVE_DISABLED);
                var r=queue.removeFirst();return new Response(count(r,"statusCode"),str(r,"body"),r.has("requestId")?str(r,"requestId"):null,
                    r.has("errorCode")?str(r,"errorCode"):null,null,null);
            }
        };
        fresh(journal);
        var aManifest=new JevBoundedPilot.ApprovalManifest(false,false,false,false,CALLS,CAP,RESERVATION,0);
        return JevBoundedPilot.run(s.cases(),aManifest,journal,guard(fake),"offline-holdout-fake",30,true,false,PINNED);
    }
    static Map<String,Object> runLive(Path binding,Path journal,Path key,ProviderTransport injected) throws IOException {
        Scope s=verify(binding,false,true);
        String credential=LiveKeys.readJev(key);
        fresh(journal);
        var aManifest=new JevBoundedPilot.ApprovalManifest(true,true,true,true,CALLS,CAP,RESERVATION,0);
        // Construct network transport only after binding, approval receipt, credential and exclusive journal checks.
        try(var transport = injected==null?new ProviderTransport.Https(30):injected) {
            return JevBoundedPilot.run(s.cases(),aManifest,journal,guard(transport),credential,30,false,true,PINNED);
        }
    }
}
