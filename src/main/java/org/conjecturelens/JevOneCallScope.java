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
import java.security.MessageDigest;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import static org.conjecturelens.WireJson.*;
import static org.conjecturelens.Fixtures.object;

/** Isolated one-dispatch scope that carries an immutable legacy Jev hold forward. */
final class JevOneCallScope implements AutoCloseable {
    record Plan(Path scopeJournal, Path legacyJournal, String scopeFingerprint, String legacySha256,
                int legacyReservationSequence, int historicalAttempts, int maxAttempts, int maxNewDispatches) {}
    private static final Pattern HASH = Pattern.compile("[0-9a-fA-F]{64}");
    private final FileChannel file; private final FileLock lock; private final Plan plan;
    private int dispatches; private boolean pending;

    private JevOneCallScope(FileChannel file, FileLock lock, Plan plan) { this.file=file; this.lock=lock; this.plan=plan; }
    static JevOneCallScope open(Plan plan) throws IOException {
        validatePlan(plan); verifyLegacy(plan);
        Path p = plan.scopeJournal().toAbsolutePath().normalize(); LiveKeys.noSymlinks(p);
        Files.createDirectories(p.getParent(), PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
        FileChannel f;
        try { f=FileChannel.open(p, Set.of(StandardOpenOption.CREATE_NEW,StandardOpenOption.READ,StandardOpenOption.WRITE), PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------"))); }
        catch (java.nio.file.FileAlreadyExistsException e) { f=FileChannel.open(p,StandardOpenOption.READ,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS); }
        FileLock l; try { l=f.tryLock(); } catch (OverlappingFileLockException e) { f.close(); throw new Failure(Failure.Code.BUSY); }
        if (l==null) { f.close(); throw new Failure(Failure.Code.BUSY); }
        var scope=new JevOneCallScope(f,l,plan);
        try { scope.replay(); return scope; } catch (RuntimeException|IOException e) { try { l.release(); } finally { f.close(); } throw e; }
    }
    private void replay() throws IOException {
        if (file.size()==0) { append(object("event","header","schemaVersion",1,"scopeFingerprint",plan.scopeFingerprint(),"legacyJournal",plan.legacyJournal().toString(),"legacySha256",plan.legacySha256(),"legacyReservationSequence",plan.legacyReservationSequence(),"historicalAttempts",plan.historicalAttempts(),"maxAttempts",plan.maxAttempts(),"maxNewDispatches",plan.maxNewDispatches(),"legacyStatus","unresolved")); return; }
        List<String> lines=Files.readAllLines(plan.scopeJournal()); if(lines.isEmpty()) throw new Failure(Failure.Code.HALTED);
        var h=parse(lines.getFirst());
        if(!"header".equals(str(h,"event"))||count(h,"schemaVersion")!=1||!plan.scopeFingerprint().equals(str(h,"scopeFingerprint"))||!plan.legacySha256().equals(str(h,"legacySha256"))||count(h,"historicalAttempts")!=plan.historicalAttempts()||count(h,"maxAttempts")!=plan.maxAttempts()||count(h,"maxNewDispatches")!=plan.maxNewDispatches()) throw new Failure(Failure.Code.HALTED);
        int reservations=0; pending=false;
        for(int i=1;i<lines.size();i++){var e=parse(lines.get(i)); String k=str(e,"event");
            if("reserve".equals(k)){if(pending||count(e,"sequence")!=reservations+1)throw new Failure(Failure.Code.HALTED); reservations++; pending=true;}
            else if("settle".equals(k)){if(!pending||count(e,"chargedCredits")<0)throw new Failure(Failure.Code.HALTED); pending=false;}
            else throw new Failure(Failure.Code.HALTED);
        }
        if(reservations>plan.maxNewDispatches()||plan.historicalAttempts()+reservations>plan.maxAttempts())throw new Failure(Failure.Code.CALL_CAP);
        dispatches=reservations;
    }
    synchronized String reserveBeforeDispatch(){
        if(pending||dispatches>=plan.maxNewDispatches()||plan.historicalAttempts()+dispatches>=plan.maxAttempts())throw new Failure(Failure.Code.CALL_CAP);
        String id=UUID.randomUUID().toString(); int seq=dispatches+1;
        try{append(object("event","reserve","id",id,"sequence",seq,"provider","jev","legacyStatus","unresolved"));}catch(IOException e){throw new Failure(Failure.Code.IO_ERROR);}
        pending=true; dispatches++; return id;
    }
    synchronized void settle(String id,int inputTokens,int chargedCredits,boolean ambiguous){
        if(!pending||inputTokens<0||chargedCredits<0)throw new Failure(Failure.Code.HALTED);
        try{append(object("event","settle","id",id,"inputTokens",inputTokens,"chargedCredits",chargedCredits,"ambiguous",ambiguous));}catch(IOException e){throw new Failure(Failure.Code.IO_ERROR);}
        pending=false;
    }
    synchronized java.util.Map<String,Object> report(){return object("historicalAttempts",plan.historicalAttempts(),"maxAttempts",plan.maxAttempts(),"newDispatches",dispatches,"maxNewDispatches",plan.maxNewDispatches(),"legacyStatus","unresolved","pending",pending);}
    private void append(java.util.Map<String,Object> e)throws IOException{byte[] b=(Json.encode(e)+"\n").getBytes(StandardCharsets.UTF_8);file.position(file.size());file.write(ByteBuffer.wrap(b));file.force(true);}
    private static void verifyLegacy(Plan p)throws IOException{LiveKeys.noSymlinks(p.legacyJournal()); if(!Files.isRegularFile(p.legacyJournal(),LinkOption.NOFOLLOW_LINKS))throw new Failure(Failure.Code.IO_ERROR);String actual=hash(Files.readAllBytes(p.legacyJournal()));if(!actual.equalsIgnoreCase(p.legacySha256()))throw new Failure(Failure.Code.HALTED);var lines=Files.readAllLines(p.legacyJournal());if(lines.size()!=2||!"header".equals(str(parse(lines.getFirst()),"event"))||!"reserve".equals(str(parse(lines.get(1)),"event")))throw new Failure(Failure.Code.HALTED);}
    private static String hash(byte[] b){try{byte[] h=MessageDigest.getInstance("SHA-256").digest(b);StringBuilder s=new StringBuilder();for(byte x:h)s.append("%02x".formatted(x));return s.toString();}catch(Exception e){throw new Failure(Failure.Code.INTERNAL_ERROR);}}
    private static void validatePlan(Plan p){if(p==null||p.scopeJournal()==null||p.legacyJournal()==null||p.scopeFingerprint()==null||!HASH.matcher(p.scopeFingerprint()).matches()||p.legacySha256()==null||!HASH.matcher(p.legacySha256()).matches()||p.legacyReservationSequence()!=1||p.historicalAttempts()!=1||p.maxAttempts()!=2||p.maxNewDispatches()!=1)throw new Failure(Failure.Code.INVALID_CONFIG);}
    @Override public void close()throws IOException{try{lock.release();}finally{file.close();}}
}
