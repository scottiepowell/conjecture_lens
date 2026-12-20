package org.conjecturelens;

import java.io.IOException;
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
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import com.google.gson.JsonObject;
import java.util.regex.Pattern;
import static org.conjecturelens.Fixtures.object;
import static org.conjecturelens.WireJson.*;

/** Durable, no-retry attempt journal for a Jev dispatch and operator-assisted recovery. */
final class JevRecoverableAttempt implements AutoCloseable {
    record Intent(String attemptId, String dispatchIntentAt, String scopeFingerprint, String projectKeyId,
                  String model, String requestDigest, String clientCorrelationId) {}
    record ProviderMeta(String requestId, Integer statusCode, String errorCode, String observedAt) {}
    record Lookup(String requestId, String clientCorrelationId, int statusCode, String errorCode,
                  boolean charged, int inputTokens, int credits, String observedAt) {}
    record Settlement(String requestId, int statusCode, String errorCode, boolean charged,
                      int inputTokens, int credits, String wallet, BigDecimal costUsd, String observedAt) {}
    private static final Pattern SAFE = Pattern.compile("[A-Za-z0-9._:/-]{1,256}");
    private static final Pattern HASH = Pattern.compile("[0-9a-fA-F]{64}");
    private final FileChannel file; private final FileLock lock; private final Path path;
    private JsonObject pending;
    private boolean blocked;
    private JevRecoverableAttempt(FileChannel f, FileLock l, Path p){file=f;lock=l;path=p;}
    static JevRecoverableAttempt open(Path p) throws IOException {
        LiveKeys.noSymlinks(p); Files.createDirectories(p.toAbsolutePath().getParent(), PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
        FileChannel f; try { f=FileChannel.open(p,Set.of(StandardOpenOption.CREATE_NEW,StandardOpenOption.READ,StandardOpenOption.WRITE),PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------"))); }
        catch(java.nio.file.FileAlreadyExistsException e){f=FileChannel.open(p,StandardOpenOption.READ,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS);}
        FileLock l; try{l=f.tryLock();}catch(OverlappingFileLockException e){f.close();throw new Failure(Failure.Code.BUSY);} if(l==null){f.close();throw new Failure(Failure.Code.BUSY);}
        var j=new JevRecoverableAttempt(f,l,p.toAbsolutePath().normalize()); try{j.replay();return j;}catch(RuntimeException|IOException e){try{l.release();}finally{f.close();}throw e;}
    }
    private void replay() throws IOException {
        if(file.size()==0){append(object("event","header","schemaVersion",1));return;}
        List<String> lines=Files.readAllLines(path); if(lines.isEmpty())throw new Failure(Failure.Code.HALTED); if(!"header".equals(str(parse(lines.getFirst()),"event")))throw new Failure(Failure.Code.HALTED);
        for(int i=1;i<lines.size();i++){var e=parse(lines.get(i));String k=str(e,"event"); if("reserve".equals(k)){if(pending!=null||blocked)throw new Failure(Failure.Code.HALTED);pending=e;}else if("response".equals(k)){requirePending(e);}else if("settle".equals(k)||"reconcile".equals(k)){requirePending(e);if(e.has("overBound")&&e.get("overBound").getAsBoolean())blocked=true;pending=null;}else throw new Failure(Failure.Code.HALTED);}
    }
    synchronized void reserve(Intent i){reserve(i, null, -1, -1);}
    synchronized void reserve(Intent i, BigDecimal maxUsd, int maxInputTokens, int maxCredits){validateIntent(i);if(pending!=null||blocked)throw new Failure(Failure.Code.CALL_CAP);if(maxUsd!=null&&(maxUsd.signum()<0||maxInputTokens<0||maxCredits<0))throw new Failure(Failure.Code.INVALID_CONFIG);try{var event=object("event","reserve","attemptId",i.attemptId(),"dispatchIntentAt",i.dispatchIntentAt(),"scopeFingerprint",i.scopeFingerprint(),"projectKeyId",i.projectKeyId(),"model",i.model(),"requestDigest",i.requestDigest(),"clientCorrelationId",i.clientCorrelationId());if(maxUsd!=null){event.put("maxUsd",maxUsd);event.put("maxInputTokens",maxInputTokens);event.put("maxCredits",maxCredits);}append(event);pending=parse(Json.encode(event));}catch(IOException e){throw new Failure(Failure.Code.IO_ERROR);}}
    synchronized void response(String attemptId, ProviderMeta m){response(attemptId,m,null,null);}
    synchronized void response(String attemptId, ProviderMeta m, String tokensRemaining, String creditsRemaining){if(pending==null||!attemptId.equals(str(pending,"attemptId")))throw new Failure(Failure.Code.NO_RESERVATION);if(m==null||(m.requestId()==null&&m.statusCode()==null&&m.errorCode()==null))throw new Failure(Failure.Code.INVALID_USAGE);try{var event=object("event","response","attemptId",attemptId,"requestId",m.requestId(),"statusCode",m.statusCode(),"errorCode",m.errorCode(),"observedAt",m.observedAt());if(tokensRemaining!=null)event.put("tokensRemaining",tokensRemaining);if(creditsRemaining!=null)event.put("creditsRemaining",creditsRemaining);append(event);}catch(IOException e){throw new Failure(Failure.Code.IO_ERROR);}}
    synchronized void recover(Lookup l){if(pending==null)throw new Failure(Failure.Code.NO_RESERVATION);if(l==null||l.requestId()==null||!matchesRecordedRequest(l.requestId())||l.observedAt()==null)throw new Failure(Failure.Code.NO_RESERVATION);if(l.statusCode()!=200&&!(l.statusCode()==402&&!l.charged()&&"insufficient_quota".equals(l.errorCode())))throw new Failure(Failure.Code.INVALID_USAGE);try{append(object("event","reconcile","attemptId",str(pending,"attemptId"),"requestId",l.requestId(),"statusCode",l.statusCode(),"errorCode",l.errorCode(),"charged",l.charged(),"inputTokens",l.inputTokens(),"credits",l.credits(),"observedAt",l.observedAt()));pending=null;}catch(IOException e){throw new Failure(Failure.Code.IO_ERROR);}}
    synchronized void settle(String attemptId, Lookup l){if(pending==null||!attemptId.equals(str(pending,"attemptId"))||l==null||l.requestId()==null||!matchesRecordedRequest(l.requestId())||!l.charged())throw new Failure(Failure.Code.INVALID_USAGE);try{append(object("event","settle","attemptId",attemptId,"requestId",l.requestId(),"statusCode",l.statusCode(),"charged",true,"inputTokens",l.inputTokens(),"credits",l.credits(),"observedAt",l.observedAt()));pending=null;}catch(IOException e){throw new Failure(Failure.Code.IO_ERROR);}}
    synchronized void settleBudget(String attemptId, Settlement s){
        if(pending==null||!attemptId.equals(str(pending,"attemptId"))||s==null||s.statusCode()<200||s.statusCode()>599||s.inputTokens()<0||s.credits()<0||s.costUsd()==null||s.costUsd().signum()<0)throw new Failure(Failure.Code.INVALID_USAGE);
        if(s.statusCode()==402){if(s.charged()||!"insufficient_quota".equals(s.errorCode())||s.inputTokens()!=0||s.credits()!=0||s.costUsd().signum()!=0)throw new Failure(Failure.Code.INVALID_USAGE);}
        else if(s.statusCode()!=200)throw new Failure(Failure.Code.INVALID_USAGE);
        boolean over=false;
        if(pending.has("maxUsd")){over=s.costUsd().compareTo(number(pending,"maxUsd"))>0||s.inputTokens()>count(pending,"maxInputTokens")||s.credits()>count(pending,"maxCredits");}
        try{append(object("event","settle","attemptId",attemptId,"requestId",s.requestId(),"statusCode",s.statusCode(),"errorCode",s.errorCode(),"charged",s.charged(),"inputTokens",s.inputTokens(),"credits",s.credits(),"wallet",s.wallet(),"costUsd",s.costUsd(),"overBound",over,"observedAt",s.observedAt()));pending=null;if(over)blocked=true;}catch(IOException e){throw new Failure(Failure.Code.IO_ERROR);}
    }

    private boolean matchesRecordedRequest(String id)throws Failure{try{for(String line:Files.readAllLines(path)){var e=parse(line);if("response".equals(str(e,"event"))&&e.has("requestId")&&id.equals(str(e,"requestId")))return true;}}catch(IOException e){throw new Failure(Failure.Code.IO_ERROR);}return false;}
    private void requirePending(JsonObject e){if(pending==null||!e.has("attemptId")||!str(pending,"attemptId").equals(str(e,"attemptId")))throw new Failure(Failure.Code.HALTED);}
    java.util.Map<String,Object> report(){return object("pending",pending!=null,"blocked",blocked,"attemptId",pending==null?null:str(pending,"attemptId"));}
    private void append(java.util.Map<String,Object> e)throws IOException{byte[] b=(Json.encode(e)+"\n").getBytes(StandardCharsets.UTF_8);file.position(file.size());file.write(ByteBuffer.wrap(b));file.force(true);}
    private static void validateIntent(Intent i){if(i==null||i.attemptId()==null||!SAFE.matcher(i.attemptId()).matches()||i.dispatchIntentAt()==null||i.scopeFingerprint()==null||!HASH.matcher(i.scopeFingerprint()).matches()||i.projectKeyId()==null||!SAFE.matcher(i.projectKeyId()).matches()||i.model()==null||!SAFE.matcher(i.model()).matches()||i.requestDigest()==null||!HASH.matcher(i.requestDigest()).matches()||i.clientCorrelationId()!=null&&!SAFE.matcher(i.clientCorrelationId()).matches())throw new Failure(Failure.Code.INVALID_CONFIG);try{Instant.parse(i.dispatchIntentAt());}catch(Exception e){throw new Failure(Failure.Code.INVALID_CONFIG);}}
    @Override public void close()throws IOException{try{lock.release();}finally{file.close();}}
}
