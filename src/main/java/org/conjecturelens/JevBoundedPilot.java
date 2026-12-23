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
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import static org.conjecturelens.Fixtures.object;
import static org.conjecturelens.ProviderTransport.Endpoint;
import static org.conjecturelens.WireJson.*;

/** Offline-testable bounded Jev dispatcher. It never creates a transport. */
final class JevBoundedPilot {
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9._:/-]{1,255}");
    private static final Pattern SAFE_KEY = Pattern.compile("[A-Za-z0-9._:-]{8,255}");
    private static final Pattern HASH = Pattern.compile("[0-9a-fA-F]{64}");
    private static final Set<String> LABELS = Set.of("SUPPORT", "CONTRADICT", "NEI");
    private JevBoundedPilot() {}

    record Case(String id, String request, String requestHash, String idempotencyKey) {}
    record ApprovalManifest(boolean accountVerified, boolean walletVerified, boolean exposureApproved,
                            boolean liveEnabled, int maxCalls, int maxInputTokens, int maxCredits) {
        void validate() {
            if (maxCalls <= 0 || maxInputTokens <= 0 || maxCredits < 0) throw new Failure(Failure.Code.INVALID_CONFIG);
            if (liveEnabled && !(accountVerified && walletVerified && exposureApproved))
                throw new Failure(Failure.Code.LIVE_DISABLED);
        }
    }
    record Recovery(String requestId, int statusCode, String errorCode, int inputTokens,
                    int chargedTokens, int chargedCredits, String wallet, String observedAt) {}

    static Case caseOf(String id, String request, String idempotencyKey) {
        if (id == null || !SAFE_ID.matcher(id).matches() || request == null || request.isBlank()
            || idempotencyKey == null || !SAFE_KEY.matcher(idempotencyKey).matches()) throw new Failure(Failure.Code.INVALID_FIXTURE);
        String hash = Fixtures.hash(request.getBytes(StandardCharsets.UTF_8));
        return new Case(id, request, hash, idempotencyKey);
    }

    static java.util.Map<String, Object> run(List<Case> cases, ApprovalManifest approval, Path journal,
            ProviderTransport transport, String credential, int timeoutSeconds, boolean fakeTransport) throws IOException {
        approval.validate();
        if (!fakeTransport && !approval.liveEnabled()) throw new Failure(Failure.Code.LIVE_DISABLED);
        if (cases == null || cases.isEmpty() || cases.size() > approval.maxCalls()) throw new Failure(Failure.Code.CALL_CAP);
        var results = new java.util.ArrayList<java.util.Map<String, Object>>();
        String pilotModelVersion = null;
        try (var j = Journal.open(journal, approval)) {
            for (Case c : cases) {
                String attempt = j.reserve(c);
                ProviderTransport.Response response;
                try {
                    response = transport.send(Endpoint.JEV, credential, c.idempotencyKey(), c.request(), timeoutSeconds);
                } catch (RuntimeException e) {
                    // The durable reservation remains pending; an ambiguous send is never retried.
                    throw e;
                }
                j.response(attempt, response, null);
                if (response.statusCode() != 200) {
                    if (response.statusCode() == 402 && "insufficient_quota".equals(response.errorCode())) {
                        j.settle(attempt, new Recovery(response.requestId(), 402, response.errorCode(), 0, 0, 0, "none", Instant.now().toString()));
                        continue;
                    }
                    throw new Failure(Failure.Code.PROVIDER_IO);
                }
                JsonObject wire;
                try { wire = parse(response.body()); }
                catch (Failure malformed) { throw malformed; }
                NativeAnswer answer = NativeAnswer.parse(wire, approval);
                if (response.requestId() != null && !response.requestId().equals(answer.requestId()))
                    throw new Failure(Failure.Code.INVALID_USAGE);
                if (pilotModelVersion == null) pilotModelVersion = answer.modelVersion();
                else if (!pilotModelVersion.equals(answer.modelVersion())) throw new Failure(Failure.Code.INVALID_USAGE);
                String requestId = response.requestId() != null ? response.requestId() : answer.requestId();
                if (requestId == null) throw new Failure(Failure.Code.INVALID_USAGE);
                j.response(attempt, response, requestId, answer.modelVersion());
                j.settle(attempt, new Recovery(requestId, 200, null, answer.inputTokens(), answer.chargedTokens(),
                    answer.chargedCredits(), answer.wallet(), Instant.now().toString()));
                results.add(object("id", c.id(), "requestId", requestId, "choice", answer.choice(),
                    "probabilities", answer.probabilities(), "inputTokens", answer.inputTokens(),
                    "chargedTokens", answer.chargedTokens(), "chargedCredits", answer.chargedCredits(),
                    "wallet", answer.wallet(), "modelVersion", answer.modelVersion()));
            }
            return object("status", "offline-bounded-jev-pilot", "dispatches", results,
                "journal", journal.toAbsolutePath().normalize().toString(), "liveEnabled", approval.liveEnabled(),
                "retries", 0, "pending", j.pending(), "blocked", j.blocked());
        }
    }

    static void reconcile(Path journal, ApprovalManifest approval, Recovery recovery) throws IOException {
        approval.validate();
        try (var j = Journal.open(journal, approval)) { j.reconcile(recovery); }
    }

    private record NativeAnswer(String requestId, String modelVersion, String choice,
            java.util.Map<String, Object> probabilities, int inputTokens, int chargedTokens,
            int chargedCredits, String wallet) {
        static NativeAnswer parse(JsonObject wire, ApprovalManifest approval) {
            String model = str(wire, "model"), version = str(wire, "model_version"), provider = str(wire, "provider");
            String id = str(wire, "id");
            if (!"jev-1.14".equals(model) || !version.startsWith("jev-1.14-") || !"jev-ai.org".equals(provider)
                || !id.startsWith("dec_")) bad();
            JsonObject answer = obj(obj(wire, "answers"), "evidence_support");
            if (!"choice".equals(str(answer, "type"))) bad();
            String choice = str(answer, "choice"); if (!LABELS.contains(choice)) bad();
            JsonObject probabilities = obj(answer, "probabilities"); if (!probabilities.keySet().equals(LABELS)) bad();
            BigDecimal sum = BigDecimal.ZERO;
            var p = new java.util.LinkedHashMap<String, Object>();
            for (String label : LABELS) { BigDecimal value = number(probabilities, label); if (value.signum() < 0 || value.compareTo(BigDecimal.ONE) > 0) bad(); sum = sum.add(value); p.put(label, value); }
            if (sum.subtract(BigDecimal.ONE).abs().compareTo(new BigDecimal("0.001")) > 0) bad();
            BigDecimal confidence = number(answer, "confidence"); if (confidence.signum() < 0 || confidence.compareTo(BigDecimal.ONE) > 0) bad();
            JsonObject usage = obj(wire, "usage");
            int input = count(usage, "input_tokens"), charged = count(usage, "charged_tokens"), credits = count(usage, "charged_credits");
            int output = count(usage, "output_tokens"); if (output < 0) bad();
            String wallet = str(usage, "wallet");
            if (!(wallet.equals("tokens") && charged == input && credits == 0
                || wallet.equals("credits") && charged == 0 && credits == 1)) bad();
            if (input > approval.maxInputTokens() || credits > approval.maxCredits()) throw new Failure(Failure.Code.SPEND_CAP);
            if (wire.has("latency_ms") && number(wire, "latency_ms").signum() < 0) bad();
            return new NativeAnswer(id, version, choice, p, input, charged, credits, wallet);
        }
    }

    private static final class Journal implements AutoCloseable {
        private final FileChannel file; private final FileLock lock; private final Path path; private final ApprovalManifest approval;
        private int used; private JsonObject pending; private JsonObject response; private boolean blocked; private String modelVersion;
        private Journal(FileChannel f, FileLock l, Path p, ApprovalManifest a) { file=f; lock=l; path=p; approval=a; }
        static Journal open(Path path, ApprovalManifest approval) throws IOException {
            LiveKeys.noSymlinks(path); Files.createDirectories(path.toAbsolutePath().normalize().getParent(), PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
            FileChannel f; try { f=FileChannel.open(path, Set.of(StandardOpenOption.CREATE_NEW, StandardOpenOption.READ, StandardOpenOption.WRITE), PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------"))); }
            catch (java.nio.file.FileAlreadyExistsException e) { f=FileChannel.open(path, StandardOpenOption.READ, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS); }
            FileLock l; try { l=f.tryLock(); } catch (OverlappingFileLockException e) { f.close(); throw new Failure(Failure.Code.BUSY); }
            if (l == null) { f.close(); throw new Failure(Failure.Code.BUSY); }
            var j = new Journal(f,l,path.toAbsolutePath().normalize(),approval); try { j.replay(); return j; } catch (RuntimeException|IOException e) { try { l.release(); } finally { f.close(); } throw e; }
        }
        private void replay() throws IOException {
            if (file.size()==0) { append(object("event","header","schemaVersion",1,"maxCalls",approval.maxCalls(),"maxInputTokens",approval.maxInputTokens(),"maxCredits",approval.maxCredits())); return; }
            var lines=Files.readAllLines(path); if(lines.isEmpty()) throw new Failure(Failure.Code.HALTED);
            JsonObject h=parse(lines.getFirst()); if(!"header".equals(str(h,"event"))||count(h,"schemaVersion")!=1||count(h,"maxCalls")!=approval.maxCalls()||count(h,"maxInputTokens")!=approval.maxInputTokens()||count(h,"maxCredits")!=approval.maxCredits()) throw new Failure(Failure.Code.HALTED);
            for(int i=1;i<lines.size();i++){JsonObject e=parse(lines.get(i)); String kind=str(e,"event");
                if("reserve".equals(kind)){if(pending!=null||used>=approval.maxCalls()||count(e,"sequence")!=used+1)throw new Failure(Failure.Code.HALTED);used++;pending=e;response=null;}
                else if("response".equals(kind)){if(pending==null||!str(pending,"attemptId").equals(str(e,"attemptId")))throw new Failure(Failure.Code.HALTED);if(e.has("modelVersion")&&!e.get("modelVersion").isJsonNull()){String v=str(e,"modelVersion");if(modelVersion!=null&&!modelVersion.equals(v))throw new Failure(Failure.Code.HALTED);modelVersion=v;}response=e;}
                else if("settle".equals(kind)||"reconcile".equals(kind)){if(pending==null||!str(pending,"attemptId").equals(str(e,"attemptId")))throw new Failure(Failure.Code.HALTED);if(e.has("overBound")&&e.get("overBound").getAsBoolean())blocked=true;pending=null;response=null;}
                else throw new Failure(Failure.Code.HALTED);
            }
            if(used>approval.maxCalls())throw new Failure(Failure.Code.HALTED);
        }
        synchronized String reserve(Case c) {
            if(blocked||pending!=null||used>=approval.maxCalls())throw new Failure(Failure.Code.CALL_CAP);
            if(!Fixtures.hash(c.request().getBytes(StandardCharsets.UTF_8)).equals(c.requestHash()))throw new Failure(Failure.Code.INVALID_FIXTURE);
            String attempt = c.id()+"/"+(used+1); used++;
            try { var e=object("event","reserve","sequence",used,"attemptId",attempt,"caseId",c.id(),"requestHash",c.requestHash(),"idempotencyKey",c.idempotencyKey(),"dispatchIntentAt",Instant.now().toString()); append(e); pending=parse(Json.encode(e)); return attempt; }
            catch(IOException e){used--;throw new Failure(Failure.Code.IO_ERROR);}
        }
        synchronized void response(String attempt, ProviderTransport.Response r, String bodyRequestId) { response(attempt,r,bodyRequestId,null); }
        synchronized void response(String attempt, ProviderTransport.Response r, String bodyRequestId, String version) {
            if(pending==null||!attempt.equals(str(pending,"attemptId")))throw new Failure(Failure.Code.NO_RESERVATION);
            String id = r.requestId()!=null?r.requestId():bodyRequestId;
            if(version!=null){if(!version.startsWith("jev-1.14-"))throw new Failure(Failure.Code.INVALID_USAGE);if(modelVersion!=null&&!modelVersion.equals(version))throw new Failure(Failure.Code.INVALID_USAGE);modelVersion=version;}
            try { var event=object("event","response","attemptId",attempt,"requestId",id,"statusCode",r.statusCode(),"errorCode",r.errorCode(),"tokensRemaining",r.tokensRemaining(),"creditsRemaining",r.creditsRemaining(),"bodySha256",Fixtures.hash((r.body()==null?"":r.body()).getBytes(StandardCharsets.UTF_8)),"observedAt",Instant.now().toString()); if(version!=null)event.put("modelVersion",version); append(event); response=parse(Json.encode(event)); }
            catch(IOException e){throw new Failure(Failure.Code.IO_ERROR);}
        }
        synchronized void settle(String attempt, Recovery r) {
            if(pending==null||!attempt.equals(str(pending,"attemptId"))||r==null||r.requestId()==null||r.requestId().isBlank())throw new Failure(Failure.Code.INVALID_USAGE);
            if(response!=null&&response.has("requestId")&&!response.get("requestId").isJsonNull()&&!r.requestId().equals(str(response,"requestId")))throw new Failure(Failure.Code.INVALID_USAGE);
            if(r.inputTokens()<0||r.chargedTokens()<0||r.chargedCredits()<0||r.statusCode()<200||r.statusCode()>599)throw new Failure(Failure.Code.INVALID_USAGE);
            if (r.wallet() != null && !r.wallet().equals("tokens") && !r.wallet().equals("credits") && !r.wallet().equals("none")) throw new Failure(Failure.Code.INVALID_USAGE);
            if (r.statusCode() == 402 && !("none".equals(r.wallet()) && r.inputTokens() == 0 && r.chargedTokens() == 0 && r.chargedCredits() == 0)) throw new Failure(Failure.Code.INVALID_USAGE);
            if ("tokens".equals(r.wallet()) && r.chargedCredits() != 0) throw new Failure(Failure.Code.INVALID_USAGE);
            if ("credits".equals(r.wallet()) && r.chargedTokens() != 0) throw new Failure(Failure.Code.INVALID_USAGE);
            boolean over=r.inputTokens()>approval.maxInputTokens()||r.chargedCredits()>approval.maxCredits();
            try{append(object("event","settle","attemptId",attempt,"requestId",r.requestId(),"statusCode",r.statusCode(),"errorCode",r.errorCode(),"inputTokens",r.inputTokens(),"chargedTokens",r.chargedTokens(),"chargedCredits",r.chargedCredits(),"wallet",r.wallet(),"overBound",over,"observedAt",r.observedAt()));pending=null;response=null;if(over)blocked=true;}catch(IOException e){throw new Failure(Failure.Code.IO_ERROR);}
            if(over)throw new Failure(Failure.Code.SPEND_CAP);
        }
        synchronized void reconcile(Recovery r){ if(pending==null)throw new Failure(Failure.Code.NO_RESERVATION); settle(str(pending,"attemptId"),r); }
        boolean pending(){return pending!=null;} boolean blocked(){return blocked;}
        private void append(java.util.Map<String,Object> e)throws IOException{byte[] b=(Json.encode(e)+"\n").getBytes(StandardCharsets.UTF_8);file.position(file.size());file.write(ByteBuffer.wrap(b));file.force(true);}
        public void close()throws IOException{try{lock.release();}finally{file.close();}}
    }
}
