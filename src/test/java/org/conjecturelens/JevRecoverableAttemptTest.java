package org.conjecturelens;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import static org.junit.jupiter.api.Assertions.*;
import static org.conjecturelens.Fixtures.object;

class JevRecoverableAttemptTest {
 @TempDir Path temp; static final String FP="0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"; static final String H="aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
 JevRecoverableAttempt.Intent intent(){return new JevRecoverableAttempt.Intent("a1","2026-12-20T12:00:00Z",FP,"conjecture-lens","jev-1.14",H,"corr-a1");}
 JevRecoverableAttempt.Lookup charged(){return new JevRecoverableAttempt.Lookup("dec_ok", "corr-a1",200,"",true,414,0,"2026-12-20T12:00:02Z");}
 @Test void disconnectBeforeHeadersLeavesHoldAndRecoveryDoesNotDispatch() throws Exception {Path p=temp.resolve("a.jsonl");try(var j=JevRecoverableAttempt.open(p)){j.reserve(intent());assertTrue((Boolean)j.report().get("pending"));}try(var j=JevRecoverableAttempt.open(p)){assertThrows(Failure.class,()->j.recover(charged()));assertTrue((Boolean)j.report().get("pending"));}assertEquals(2,Files.readAllLines(p).size());}
 @Test void metadataBeforeMalformedBodyCanBeRecoveredByExactRequestId() throws Exception {Path p=temp.resolve("b.jsonl");try(var j=JevRecoverableAttempt.open(p)){j.reserve(intent());j.response("a1",new JevRecoverableAttempt.ProviderMeta("dec_ok",200,null,"2026-12-20T12:00:02Z"));assertThrows(Failure.class,()->j.recover(new JevRecoverableAttempt.Lookup("dec_other","corr-a1",200,null,true,1,0,"2026-12-20T12:00:02Z")));j.recover(charged());assertFalse((Boolean)j.report().get("pending"));assertThrows(Failure.class,()->j.recover(charged()));}}
 @Test void knownNoChargeRejectionSettlesOnlyAfterVerifiedLookup() throws Exception {Path p=temp.resolve("c.jsonl");var reject=new JevRecoverableAttempt.Lookup("dec_402","corr-a1",402,"insufficient_quota",false,0,0,"2026-12-20T12:00:03Z");try(var j=JevRecoverableAttempt.open(p)){j.reserve(intent());j.response("a1",new JevRecoverableAttempt.ProviderMeta("dec_402",402,"insufficient_quota","2026-12-20T12:00:03Z"));j.recover(reject);assertFalse((Boolean)j.report().get("pending"));}}
 @Test void chargedResultSettlesOnceAndAmbiguousCandidateFails() throws Exception {Path p=temp.resolve("d.jsonl");try(var j=JevRecoverableAttempt.open(p)){j.reserve(intent());j.response("a1",new JevRecoverableAttempt.ProviderMeta("dec_ok",200,null,"2026-12-20T12:00:02Z"));j.settle("a1",charged());assertThrows(Failure.class,()->j.settle("a1",charged()));}}
 @Test void concurrentAndRestartRecoveryKeepSingleAttempt() throws Exception {Path p=temp.resolve("e.jsonl");try(var j=JevRecoverableAttempt.open(p)){j.reserve(intent());assertThrows(Failure.class,()->JevRecoverableAttempt.open(p));}try(var j=JevRecoverableAttempt.open(p)){assertThrows(Failure.class,()->j.reserve(intent()));}}
 @Test void invalidIntentAndAmbiguousStatusFailClosed() throws Exception {Path p=temp.resolve("f.jsonl");try(var j=JevRecoverableAttempt.open(p)){var bad=new JevRecoverableAttempt.Intent("a2","2026-12-20T12:00:00Z",FP,"conjecture-lens","jev-1.14","raw-payload",null);assertThrows(Failure.class,()->j.reserve(bad));j.reserve(intent());j.response("a1",new JevRecoverableAttempt.ProviderMeta("dec_amb",503,"temporary","2026-12-20T12:00:02Z"));assertThrows(Failure.class,()->j.recover(new JevRecoverableAttempt.Lookup("dec_amb",null,503,"temporary",false,0,0,"2026-12-20T12:00:02Z")));}}
}
