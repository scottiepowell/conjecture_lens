package org.conjecturelens;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.MessageDigest;
import static org.junit.jupiter.api.Assertions.*;
import static org.conjecturelens.Fixtures.object;

class JevOneCallScopeTest {
 @TempDir Path temp; static final String FP="0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
 String hash(byte[] b)throws Exception{var h=MessageDigest.getInstance("SHA-256").digest(b);var s=new StringBuilder();for(byte x:h)s.append("%02x".formatted(x));return s.toString();}
 JevOneCallScope.Plan plan(Path legacy,Path scope)throws Exception{return new JevOneCallScope.Plan(scope,legacy,FP,hash(Files.readAllBytes(legacy)),1,1,2,1);}
 Path legacy()throws Exception{Path p=temp.resolve("legacy.jsonl");Files.writeString(p,Json.encode(object("event","header","schemaVersion",1,"maxDecisions",2,"maxCredits",2))+"\n"+Json.encode(object("event","reserve","sequence",1))+"\n");Files.setPosixFilePermissions(p, PosixFilePermissions.fromString("rw-------"));return p;}
 @Test void oneDispatchPersistsAndSecondIsRefusedAcrossRestart()throws Exception{Path l=legacy(),s=temp.resolve("scope.jsonl");var p=plan(l,s);String id;try(var scope=JevOneCallScope.open(p)){id=scope.reserveBeforeDispatch();assertEquals(1,scope.report().get("newDispatches"));scope.settle(id,12,0,false);}try(var scope=JevOneCallScope.open(p)){assertThrows(Failure.class,scope::reserveBeforeDispatch);assertEquals(false,scope.report().get("pending"));}assertEquals(3,Files.readAllLines(s).size());assertEquals(2,Files.readAllLines(l).size());}
 @Test void pendingRestartAndConcurrentOpenFailClosed()throws Exception{Path l=legacy(),s=temp.resolve("scope.jsonl");var p=plan(l,s);try(var scope=JevOneCallScope.open(p)){scope.reserveBeforeDispatch();assertThrows(Failure.class,()->JevOneCallScope.open(p));}try(var reopened=JevOneCallScope.open(p)){assertThrows(Failure.class,reopened::reserveBeforeDispatch);assertEquals(true,reopened.report().get("pending"));}assertEquals(2,Files.readAllLines(l).size());}
 @Test void staleLegacyHashAndWrongScopeRefused()throws Exception{Path l=legacy(),s=temp.resolve("scope.jsonl");var p=plan(l,s);Files.writeString(l,Files.readString(l)+"\n");assertThrows(Failure.class,()->JevOneCallScope.open(p));}
}
