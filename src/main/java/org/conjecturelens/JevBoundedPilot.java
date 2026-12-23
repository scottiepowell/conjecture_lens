package org.conjecturelens;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import static org.conjecturelens.Fixtures.object;
import static org.conjecturelens.ProviderTransport.Endpoint;
import static org.conjecturelens.WireJson.*;

/** Offline-testable bounded Jev dispatcher with durable, no-retry accounting. */
final class JevBoundedPilot {
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9._:/-]{1,255}");
    private static final Pattern SAFE_KEY = Pattern.compile("[A-Za-z0-9._:-]{8,255}");
    private static final Pattern HASH = Pattern.compile("[0-9a-fA-F]{64}");
    private static final Set<String> LABELS = Set.of("SUPPORT", "CONTRADICT", "NEI");
    private JevBoundedPilot() {}

    record Case(String id, String request, String requestHash, String idempotencyKey) {}
    /** maxInputTokens/maxCredits are aggregate caps; maxInputTokensPerCall is the reservation bound. */
    record ApprovalManifest(boolean accountVerified, boolean walletVerified, boolean exposureApproved,
                            boolean liveEnabled, int maxCalls, int maxInputTokens,
                            int maxInputTokensPerCall, int maxCredits) {
        void validate() {
            if (maxCalls <= 0 || maxInputTokens <= 0 || maxInputTokensPerCall <= 0
                || maxInputTokensPerCall > maxInputTokens || maxCredits < 0)
                throw new Failure(Failure.Code.INVALID_CONFIG);
            if (liveEnabled && !(accountVerified && walletVerified && exposureApproved))
                throw new Failure(Failure.Code.LIVE_DISABLED);
        }
    }
    record Recovery(String requestId, int statusCode, String errorCode, int inputTokens,
                    int chargedTokens, int chargedCredits, String wallet, String observedAt,
                    String modelVersion) {}

    static Case caseOf(String id, String request, String idempotencyKey) {
        if (id == null || !SAFE_ID.matcher(id).matches() || request == null || request.isBlank()
            || idempotencyKey == null || !SAFE_KEY.matcher(idempotencyKey).matches())
            throw new Failure(Failure.Code.INVALID_FIXTURE);
        return new Case(id, request, Fixtures.hash(request.getBytes(StandardCharsets.UTF_8)), idempotencyKey);
    }

    static java.util.Map<String, Object> run(List<Case> cases, ApprovalManifest approval, Path journal,
            ProviderTransport transport, String credential, int timeoutSeconds, boolean fakeTransport) throws IOException {
        approval.validate();
        if (!fakeTransport && !approval.liveEnabled()) throw new Failure(Failure.Code.LIVE_DISABLED);
        validateManifest(cases);
        String manifestHash = manifestHash(cases, approval);
        String projectKeyId = Fixtures.hash(credential.getBytes(StandardCharsets.UTF_8));
        try (var j = Journal.open(journal, approval, manifestHash, projectKeyId)) {
            for (Case c : cases) {
                String attempt = j.reserve(c);
                ProviderTransport.Response response;
                try {
                    response = transport.send(Endpoint.JEV, credential, c.idempotencyKey(), c.request(), timeoutSeconds);
                } catch (RuntimeException e) {
                    // The reservation remains pending. Unknown dispatches are never retried.
                    throw e;
                }
                j.response(attempt, response, null);
                if (response.statusCode() != 200) {
                    if (response.statusCode() == 402 && "insufficient_quota".equals(response.errorCode())
                        && response.requestId() != null) {
                        j.settle402(attempt, response.requestId(), response.errorCode());
                        continue;
                    }
                    throw new Failure(Failure.Code.PROVIDER_IO);
                }
                JsonObject wire = parse(response.body());
                NativeAnswer answer = NativeAnswer.parse(wire, approval);
                if (response.requestId() != null && !response.requestId().equals(answer.requestId()))
                    throw new Failure(Failure.Code.INVALID_USAGE);
                String requestId = response.requestId() != null ? response.requestId() : answer.requestId();
                j.response(attempt, response, requestId, answer.modelVersion());
                j.settle(attempt, answer);
            }
            return object("status", "offline-bounded-jev-pilot", "dispatches", j.results(),
                "journal", journal.toAbsolutePath().normalize().toString(), "manifestHash", manifestHash,
                "liveEnabled", approval.liveEnabled(), "retries", 0, "pending", j.pending(),
                "blocked", j.blocked(), "totalInputTokens", j.totalInputTokens(),
                "totalCredits", j.totalCredits());
        }
    }

    static void reconcile(Path journal, ApprovalManifest approval, Recovery recovery) throws IOException {
        approval.validate();
        try (var j = Journal.openExisting(journal, approval)) { j.reconcile(recovery); }
    }

    private static void validateManifest(List<Case> cases) {
        if (cases == null || cases.isEmpty()) throw new Failure(Failure.Code.INVALID_FIXTURE);
        var ids = new HashSet<String>(); var keys = new HashSet<String>();
        for (Case c : cases) {
            if (c == null || c.id() == null || !SAFE_ID.matcher(c.id()).matches()
                || c.idempotencyKey() == null || !SAFE_KEY.matcher(c.idempotencyKey()).matches()
                || c.request() == null || c.request().isBlank() || !HASH.matcher(c.requestHash()).matches()
                || !Fixtures.hash(c.request().getBytes(StandardCharsets.UTF_8)).equalsIgnoreCase(c.requestHash())
                || !ids.add(c.id()) || !keys.add(c.idempotencyKey())) throw new Failure(Failure.Code.INVALID_FIXTURE);
        }
    }
    private static String manifestHash(List<Case> cases, ApprovalManifest a) {
        StringBuilder s = new StringBuilder();
        s.append(a.maxCalls()).append('|').append(a.maxInputTokens()).append('|')
            .append(a.maxInputTokensPerCall()).append('|').append(a.maxCredits()).append('\n');
        for (Case c : cases) s.append(c.id()).append('|').append(c.requestHash()).append('|').append(c.idempotencyKey()).append('\n');
        return Fixtures.hash(s.toString().getBytes(StandardCharsets.UTF_8));
    }

    private record NativeAnswer(String requestId, String modelVersion, String choice,
            java.util.Map<String, Object> probabilities, BigDecimal confidence, int inputTokens,
            int outputTokens, int chargedTokens, int chargedCredits, String wallet, int latencyMs) {
        static NativeAnswer parse(JsonObject wire, ApprovalManifest approval) {
            String model = str(wire, "model"), version = str(wire, "model_version"), provider = str(wire, "provider"), id = str(wire, "id");
            if (!"jev-1.14".equals(model) || !version.startsWith("jev-1.14-") || !"jev-ai.org".equals(provider) || !id.startsWith("dec_")) bad();
            JsonObject answer = obj(obj(wire, "answers"), "evidence_support");
            if (!"choice".equals(str(answer, "type"))) bad();
            String choice = str(answer, "choice"); if (!LABELS.contains(choice)) bad();
            JsonObject probabilities = obj(answer, "probabilities"); if (!probabilities.keySet().equals(LABELS)) bad();
            BigDecimal sum = BigDecimal.ZERO; var p = new LinkedHashMap<String, Object>();
            for (String label : LABELS) { BigDecimal value = number(probabilities, label); if (value.signum() < 0 || value.compareTo(BigDecimal.ONE) > 0) bad(); sum = sum.add(value); p.put(label, value); }
            if (sum.subtract(BigDecimal.ONE).abs().compareTo(new BigDecimal("0.001")) > 0) bad();
            BigDecimal confidence = number(answer, "confidence"); if (confidence.signum() < 0 || confidence.compareTo(BigDecimal.ONE) > 0) bad();
            JsonObject usage = obj(wire, "usage"); int input = count(usage, "input_tokens"), output = count(usage, "output_tokens");
            int charged = count(usage, "charged_tokens"), credits = count(usage, "charged_credits"); String wallet = str(usage, "wallet");
            if (!(wallet.equals("tokens") && charged == input && credits == 0 || wallet.equals("credits") && charged == 0 && credits == 1)) bad();
            if (input > approval.maxInputTokensPerCall() || credits > 1) throw new Failure(Failure.Code.SPEND_CAP);
            int latency = wire.has("latency_ms") ? count(wire, "latency_ms") : 0;
            return new NativeAnswer(id, version, choice, p, confidence, input, output, charged, credits, wallet, latency);
        }
        java.util.Map<String, Object> result() { return object("requestId", requestId, "choice", choice,
            "probabilities", probabilities, "confidence", confidence, "inputTokens", inputTokens,
            "outputTokens", outputTokens, "chargedTokens", chargedTokens, "chargedCredits", chargedCredits,
            "wallet", wallet, "latencyMs", latencyMs, "modelVersion", modelVersion); }
    }

    private static final class Journal implements AutoCloseable {
        private final FileChannel file; private final FileLock lock; private final Path path; private final ApprovalManifest approval; private final String manifestHash; private final String projectKeyId;
        private int used, totalInputTokens, totalCredits, reservedInputTokens, reservedCredits; private JsonObject pending, response; private boolean blocked; private String modelVersion;
        private final Set<String> seenCases = new HashSet<>(), seenKeys = new HashSet<>(); private final List<java.util.Map<String,Object>> results = new ArrayList<>();
        private Journal(FileChannel f, FileLock l, Path p, ApprovalManifest a, String m, String keyId) { file=f; lock=l; path=p; approval=a; manifestHash=m; projectKeyId=keyId; }
        static Journal open(Path path, ApprovalManifest a, String manifestHash, String projectKeyId) throws IOException { return open0(path,a,manifestHash,projectKeyId,false); }
        static Journal openExisting(Path path, ApprovalManifest a) throws IOException { a.validate(); return open0(path,a,null,null,true); }
        private static Journal open0(Path path, ApprovalManifest a, String manifestHash, String projectKeyId, boolean existing) throws IOException {
            LiveKeys.noSymlinks(path); Files.createDirectories(path.toAbsolutePath().normalize().getParent(), PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
            FileChannel f; try { f=FileChannel.open(path, Set.of(StandardOpenOption.CREATE_NEW, StandardOpenOption.READ, StandardOpenOption.WRITE), PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------"))); }
            catch (java.nio.file.FileAlreadyExistsException e) { f=FileChannel.open(path, StandardOpenOption.READ, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS); }
            FileLock l; try { l=f.tryLock(); } catch (OverlappingFileLockException e) { f.close(); throw new Failure(Failure.Code.BUSY); }
            if(l==null){f.close();throw new Failure(Failure.Code.BUSY);}
            var j=new Journal(f,l,path.toAbsolutePath().normalize(),a,manifestHash,projectKeyId); try { j.replay(existing); return j; } catch(RuntimeException|IOException e){try{l.release();}finally{f.close();}throw e;}
        }
        private void replay(boolean existing) throws IOException {
            if(file.size()==0){if(existing)throw new Failure(Failure.Code.HALTED);append(object("event","header","schemaVersion",2,"manifestHash",manifestHash,"maxCalls",approval.maxCalls(),"maxInputTokens",approval.maxInputTokens(),"maxInputTokensPerCall",approval.maxInputTokensPerCall(),"maxCredits",approval.maxCredits()));return;}
            byte[] raw=Files.readAllBytes(path); if(raw.length==0||raw[raw.length-1]!='\n')throw new Failure(Failure.Code.HALTED);
            var lines=Files.readAllLines(path); if(lines.isEmpty())throw new Failure(Failure.Code.HALTED); JsonObject h=parse(lines.getFirst());
            if(!"header".equals(str(h,"event"))||count(h,"schemaVersion")!=2||count(h,"maxCalls")!=approval.maxCalls()||count(h,"maxInputTokens")!=approval.maxInputTokens()||count(h,"maxInputTokensPerCall")!=approval.maxInputTokensPerCall()||count(h,"maxCredits")!=approval.maxCredits())throw new Failure(Failure.Code.HALTED);
            if(manifestHash!=null&&!manifestHash.equals(str(h,"manifestHash")))throw new Failure(Failure.Code.HALTED);
            for(int i=1;i<lines.size();i++){JsonObject e=parse(lines.get(i));String kind=str(e,"event");
                if("reserve".equals(kind)){if(pending!=null||used>=approval.maxCalls()||count(e,"sequence")!=used+1||!seenCases.add(str(e,"caseId"))||!seenKeys.add(str(e,"idempotencyKey"))||!"jev-1.14".equals(str(e,"model")))throw new Failure(Failure.Code.HALTED);if(projectKeyId!=null&&!projectKeyId.equals(str(e,"projectKeyId")))throw new Failure(Failure.Code.HALTED);if(count(e,"reservedInputTokens")!=approval.maxInputTokensPerCall()||count(e,"reservedCredits")!=1)throw new Failure(Failure.Code.HALTED);used++;reservedInputTokens+=count(e,"reservedInputTokens");reservedCredits+=count(e,"reservedCredits");pending=e;response=null;}
                else if("response".equals(kind)){if(pending==null||!str(pending,"attemptId").equals(str(e,"attemptId"))||!HASH.matcher(str(e,"bodySha256")).matches())throw new Failure(Failure.Code.HALTED);if(e.has("modelVersion")&&!e.get("modelVersion").isJsonNull()){String v=str(e,"modelVersion");if(modelVersion!=null&&!modelVersion.equals(v))throw new Failure(Failure.Code.HALTED);modelVersion=v;}response=e;}
                else if("settle".equals(kind)||"reconcile".equals(kind)){if(pending==null||!str(pending,"attemptId").equals(str(e,"attemptId")))throw new Failure(Failure.Code.HALTED);int input=count(e,"inputTokens"), credits=count(e,"chargedCredits");reservedInputTokens-=count(pending,"reservedInputTokens");reservedCredits-=count(pending,"reservedCredits");totalInputTokens+=input;totalCredits+=credits;if(totalInputTokens+reservedInputTokens>approval.maxInputTokens()||totalCredits+reservedCredits>approval.maxCredits())throw new Failure(Failure.Code.HALTED);if(e.has("result")&&!e.get("result").isJsonNull())results.add(map(e.getAsJsonObject("result")));if(e.has("overBound")&&e.get("overBound").getAsBoolean())blocked=true;pending=null;response=null;}
                else throw new Failure(Failure.Code.HALTED);
            }
            if(used>approval.maxCalls()||reservedInputTokens<0||reservedCredits<0||totalInputTokens+reservedInputTokens>approval.maxInputTokens()||totalCredits+reservedCredits>approval.maxCredits())throw new Failure(Failure.Code.HALTED);
        }
        synchronized String reserve(Case c){if(blocked||pending!=null||used>=approval.maxCalls())throw new Failure(Failure.Code.CALL_CAP);if(!Fixtures.hash(c.request().getBytes(StandardCharsets.UTF_8)).equalsIgnoreCase(c.requestHash())||seenCases.contains(c.id())||seenKeys.contains(c.idempotencyKey()))throw new Failure(Failure.Code.INVALID_FIXTURE);if(totalInputTokens+reservedInputTokens+approval.maxInputTokensPerCall()>approval.maxInputTokens()||totalCredits+reservedCredits+1>approval.maxCredits())throw new Failure(Failure.Code.SPEND_CAP);String attempt=c.id()+"/"+(used+1);var e=object("event","reserve","sequence",used+1,"attemptId",attempt,"caseId",c.id(),"requestHash",c.requestHash(),"idempotencyKey",c.idempotencyKey(),"projectKeyId",projectKeyId,"model","jev-1.14","reservedInputTokens",approval.maxInputTokensPerCall(),"reservedCredits",1,"dispatchIntentAt",Instant.now().toString());try{append(e);}catch(IOException x){throw new Failure(Failure.Code.IO_ERROR);}used++;seenCases.add(c.id());seenKeys.add(c.idempotencyKey());reservedInputTokens+=approval.maxInputTokensPerCall();reservedCredits++;pending=parse(Json.encode(e));return attempt;}
        synchronized void response(String attempt,ProviderTransport.Response r,String bodyRequestId){response(attempt,r,bodyRequestId,null);}
        synchronized void response(String attempt,ProviderTransport.Response r,String bodyRequestId,String version){if(pending==null||!attempt.equals(str(pending,"attemptId")))throw new Failure(Failure.Code.NO_RESERVATION);String id=r.requestId()!=null?r.requestId():bodyRequestId;if(version!=null){if(!version.startsWith("jev-1.14-"))throw new Failure(Failure.Code.INVALID_USAGE);if(modelVersion!=null&&!modelVersion.equals(version))throw new Failure(Failure.Code.INVALID_USAGE);modelVersion=version;}var e=object("event","response","attemptId",attempt,"requestId",id,"statusCode",r.statusCode(),"errorCode",r.errorCode(),"tokensRemaining",r.tokensRemaining(),"creditsRemaining",r.creditsRemaining(),"bodySha256",Fixtures.hash((r.body()==null?"":r.body()).getBytes(StandardCharsets.UTF_8)),"observedAt",Instant.now().toString());if(version!=null)e.put("modelVersion",version);try{append(e);response=parse(Json.encode(e));}catch(IOException x){throw new Failure(Failure.Code.IO_ERROR);}}
        synchronized void settle(String attempt,NativeAnswer a){if(pending==null||!attempt.equals(str(pending,"attemptId"))||response==null||a==null)throw new Failure(Failure.Code.INVALID_USAGE);String id=str(response,"requestId");if(!a.requestId().equals(id))throw new Failure(Failure.Code.INVALID_USAGE);int newInput=totalInputTokens+a.inputTokens(),newCredits=totalCredits+a.chargedCredits();boolean over=newInput>approval.maxInputTokens()||newCredits>approval.maxCredits();var result=a.result();try{append(object("event","settle","attemptId",attempt,"requestId",id,"statusCode",200,"inputTokens",a.inputTokens(),"outputTokens",a.outputTokens(),"chargedTokens",a.chargedTokens(),"chargedCredits",a.chargedCredits(),"wallet",a.wallet(),"confidence",a.confidence(),"modelVersion",a.modelVersion(),"overBound",over,"result",result,"observedAt",Instant.now().toString()));}catch(IOException x){throw new Failure(Failure.Code.IO_ERROR);}reservedInputTokens-=count(pending,"reservedInputTokens");reservedCredits-=count(pending,"reservedCredits");totalInputTokens=newInput;totalCredits=newCredits;results.add(result);pending=null;response=null;if(over){blocked=true;throw new Failure(Failure.Code.SPEND_CAP);}}
        synchronized void settle402(String attempt,String requestId,String error){if(pending==null||response==null||!attempt.equals(str(pending,"attemptId"))||!requestId.equals(str(response,"requestId")))throw new Failure(Failure.Code.NO_RESERVATION);try{append(object("event","settle","attemptId",attempt,"requestId",requestId,"statusCode",402,"errorCode",error,"inputTokens",0,"outputTokens",0,"chargedTokens",0,"chargedCredits",0,"wallet","none","overBound",false,"observedAt",Instant.now().toString()));}catch(IOException x){throw new Failure(Failure.Code.IO_ERROR);}reservedInputTokens-=count(pending,"reservedInputTokens");reservedCredits-=count(pending,"reservedCredits");pending=null;response=null;}
        synchronized void reconcile(Recovery r){if(pending==null||response==null||r==null||r.requestId()==null||!response.has("requestId")||response.get("requestId").isJsonNull()||!r.requestId().equals(str(response,"requestId")))throw new Failure(Failure.Code.NO_RESERVATION);if(r.statusCode()!=200&&!(r.statusCode()==402&&"insufficient_quota".equals(r.errorCode())&&r.chargedTokens()==0&&r.chargedCredits()==0))throw new Failure(Failure.Code.INVALID_USAGE);String version=r.modelVersion();if(version!=null){if(!version.startsWith("jev-1.14-")||(modelVersion!=null&&!modelVersion.equals(version)))throw new Failure(Failure.Code.INVALID_USAGE);modelVersion=version;}int newInput=totalInputTokens+r.inputTokens(),newCredits=totalCredits+r.chargedCredits();if(newInput>approval.maxInputTokens()||newCredits>approval.maxCredits())throw new Failure(Failure.Code.SPEND_CAP);try{append(object("event","reconcile","attemptId",str(pending,"attemptId"),"requestId",r.requestId(),"statusCode",r.statusCode(),"errorCode",r.errorCode(),"inputTokens",r.inputTokens(),"chargedTokens",r.chargedTokens(),"chargedCredits",r.chargedCredits(),"wallet",r.wallet(),"modelVersion",version,"overBound",false,"observedAt",r.observedAt()));}catch(IOException x){throw new Failure(Failure.Code.IO_ERROR);}reservedInputTokens-=count(pending,"reservedInputTokens");reservedCredits-=count(pending,"reservedCredits");totalInputTokens=newInput;totalCredits=newCredits;pending=null;response=null;}
        boolean pending(){return pending!=null;}boolean blocked(){return blocked;}int totalInputTokens(){return totalInputTokens;}int totalCredits(){return totalCredits;}List<java.util.Map<String,Object>> results(){return List.copyOf(results);}
        private void append(java.util.Map<String,Object> e)throws IOException{byte[] b=(Json.encode(e)+"\n").getBytes(StandardCharsets.UTF_8);file.position(file.size());ByteBuffer buf=ByteBuffer.wrap(b);while(buf.hasRemaining())file.write(buf);file.force(true);}
        private static java.util.Map<String,Object> map(JsonObject o){var m=new LinkedHashMap<String,Object>();for(String k:o.keySet())m.put(k,o.get(k).isJsonPrimitive()?(o.get(k).getAsJsonPrimitive().isNumber()?o.get(k).getAsBigDecimal():o.get(k).getAsString()):o.get(k).toString());return m;}
        public void close()throws IOException{try{lock.release();}finally{file.close();}}
    }
}
