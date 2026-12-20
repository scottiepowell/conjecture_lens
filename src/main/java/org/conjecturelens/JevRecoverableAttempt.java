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
    private static final Pattern SAFE = Pattern.compile("[A-Za-z0-9._:/-]{1,256}");
    private static final Pattern HASH = Pattern.compile("[0-9a-fA-F]{64}");
    private final FileChannel file; private final FileLock lock; private final Path path;
    private JsonObject pending;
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
        for(int i=1;i<lines.size();i++){var e=parse(lines.get(i));String k=str(e,"event"); if("reserve".equals(k)){if(pending!=null)throw new Failure(Failure.Code.HALTED);pending=e;}else if("response".equals(k)){requirePending(e);}else if("settle".equals(k)||"reconcile".equals(k)){requirePending(e);pending=null;}else throw new Failure(Failure.Code.HALTED);}
    }
    synchronized void reserve(Intent i){validateIntent(i);if(pending!=null)throw new Failure(Failure.Code.CALL_CAP);try{append(object("event","reserve","attemptId",i.attemptId(),"dispatchIntentAt",i.dispatchIntentAt(),"scopeFingerprint",i.scopeFingerprint(),"projectKeyId",i.projectKeyId(),"model",i.model(),"requestDigest",i.requestDigest(),"clientCorrelationId",i.clientCorrelationId()));pending=parse(Json.encode(object("event","reserve","attemptId",i.attemptId())));}catch(IOException e){throw new Failure(Failure.Code.IO_ERROR);}}
    synchronized void response(String attemptId, ProviderMeta m){if(pending==null||!attemptId.equals(str(pending,"attemptId")))throw new Failure(Failure.Code.NO_RESERVATION);if(m==null||(m.requestId()==null&&m.statusCode()==null&&m.errorCode()==null))throw new Failure(Failure.Code.INVALID_USAGE);try{append(object("event","response","attemptId",attemptId,"requestId",m.requestId(),"statusCode",m.statusCode(),"errorCode",m.errorCode(),"observedAt",m.observedAt()));}catch(IOException e){throw new Failure(Failure.Code.IO_ERROR);}}
    synchronized void recover(Lookup l){if(pending==null)throw new Failure(Failure.Code.NO_RESERVATION);if(l==null||l.requestId()==null||!matchesRecordedRequest(l.requestId())||l.observedAt()==null)throw new Failure(Failure.Code.NO_RESERVATION);if(l.statusCode()!=200&&!(l.statusCode()==402&&!l.charged()&&"insufficient_quota".equals(l.errorCode())))throw new Failure(Failure.Code.INVALID_USAGE);try{append(object("event","reconcile","attemptId",str(pending,"attemptId"),"requestId",l.requestId(),"statusCode",l.statusCode(),"errorCode",l.errorCode(),"charged",l.charged(),"inputTokens",l.inputTokens(),"credits",l.credits(),"observedAt",l.observedAt()));pending=null;}catch(IOException e){throw new Failure(Failure.Code.IO_ERROR);}}
    synchronized void settle(String attemptId, Lookup l){if(pending==null||!attemptId.equals(str(pending,"attemptId"))||l==null||l.requestId()==null||!matchesRecordedRequest(l.requestId())||!l.charged())throw new Failure(Failure.Code.INVALID_USAGE);try{append(object("event","settle","attemptId",attemptId,"requestId",l.requestId(),"statusCode",l.statusCode(),"charged",true,"inputTokens",l.inputTokens(),"credits",l.credits(),"observedAt",l.observedAt()));pending=null;}catch(IOException e){throw new Failure(Failure.Code.IO_ERROR);}}
    private boolean matchesRecordedRequest(String id)throws Failure{try{for(String line:Files.readAllLines(path)){var e=parse(line);if("response".equals(str(e,"event"))&&e.has("requestId")&&id.equals(str(e,"requestId")))return true;}}catch(IOException e){throw new Failure(Failure.Code.IO_ERROR);}return false;}
    private void requirePending(JsonObject e){if(pending==null||!e.has("attemptId")||!str(pending,"attemptId").equals(str(e,"attemptId")))throw new Failure(Failure.Code.HALTED);}
    java.util.Map<String,Object> report(){return object("pending",pending!=null,"attemptId",pending==null?null:str(pending,"attemptId"));}
    private void append(java.util.Map<String,Object> e)throws IOException{byte[] b=(Json.encode(e)+"\n").getBytes(StandardCharsets.UTF_8);file.position(file.size());file.write(ByteBuffer.wrap(b));file.force(true);}
    private static void validateIntent(Intent i){if(i==null||i.attemptId()==null||!SAFE.matcher(i.attemptId()).matches()||i.dispatchIntentAt()==null||i.scopeFingerprint()==null||!HASH.matcher(i.scopeFingerprint()).matches()||i.projectKeyId()==null||!SAFE.matcher(i.projectKeyId()).matches()||i.model()==null||!SAFE.matcher(i.model()).matches()||i.requestDigest()==null||!HASH.matcher(i.requestDigest()).matches()||i.clientCorrelationId()!=null&&!SAFE.matcher(i.clientCorrelationId()).matches())throw new Failure(Failure.Code.INVALID_CONFIG);try{Instant.parse(i.dispatchIntentAt());}catch(Exception e){throw new Failure(Failure.Code.INVALID_CONFIG);}}
    @Override public void close()throws IOException{try{lock.release();}finally{file.close();}}
}
