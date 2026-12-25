package org.conjecturelens;

import static org.junit.jupiter.api.Assertions.*;
import static org.conjecturelens.Fixtures.object;
import static org.conjecturelens.WireJson.*;
import java.io.*;
import java.nio.file.*;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class JevHoldoutPilotTest {
    @TempDir Path temp;
    private record Inputs(Path manifest,Path fixture,Path baseline,Path binding){}
    private Path write(String file,Object value)throws Exception {Path p=temp.resolve(file);Files.writeString(p,Json.encode(value));return p;}
    private Inputs setup() throws Exception {
        var eval=new ArrayList<Integer>();var reserve=new ArrayList<Integer>();var rows=new ArrayList<Object>();
        for(int i=1;i<=240;i++)eval.add(i);
        for(int i=241;i<=300;i++){reserve.add(i);rows.add(object("id","scifact-"+i,"provenance","synthetic",
            "claim","Synthetic claim ["+i+"]","evidenceId",""+i,"evidenceText","Synthetic evidence"));}
        Path m=write("manifest.json",object("manifestVersion",1,"dataset","SciFact","sourceSplit","dev","seed","task0098-scifact-v1",
            "archiveSha256",JevHoldoutPilot.ARCHIVE_SHA,"sourceClaims",300,"evaluationClaims",240,"reserveClaims",60,
            "evaluationClaimIds",eval,"reserveClaimIds",reserve));
        Path f=write("fixture.json",object("version",1,"split","reserve","manifestVersion",1,"sourceArchiveSha256",JevHoldoutPilot.ARCHIVE_SHA,"cases",rows));
        Path b=write("baseline.json",object("status","offline-task0116-local-baseline","caseCount",60,"modelRevision",JevHoldoutPilot.CANDIDATE));
        Path binding=temp.resolve("binding.json");JevHoldoutPilot.prepare(m,f,b,binding,true);
        return new Inputs(m,f,b,binding);
    }
    private Path responses(String model,int charged,int credits,boolean duplicate,boolean malformed) throws Exception {
        var rows=new ArrayList<Object>();
        for(int i=0;i<60;i++){
            String id="dec_"+(duplicate?0:i);
            String body=malformed?"not json":Json.encode(object("id",id,"model","jev-1.14",
                "model_version",model,"provider","jev-ai.org","answers",object("evidence_support",object("type","choice","choice","NEI",
                "probabilities",object("SUPPORT",BigDecimal.valueOf(.1),"CONTRADICT",BigDecimal.valueOf(.1),"NEI",BigDecimal.valueOf(.8)),
                "confidence",BigDecimal.valueOf(.8))),"usage",object("input_tokens",charged,"output_tokens",10,
                "charged_tokens",credits==0?charged:0,"charged_credits",credits,"wallet",credits==0?"tokens":"credits"),"latency_ms",17));
            rows.add(object("statusCode",200,"body",body,"requestId",id));
        }
        return write("responses.json",object("responses",rows));
    }
    private int fake(Inputs i,Path r,Path j){
        try(var sink=new PrintStream(OutputStream.nullOutputStream())){
            return Main.run(new String[]{"jev-holdout-pilot",i.binding().toString(),r.toString(),j.toString(),"--fake"},sink,sink);
        }
    }
    private long reservations(Path j)throws Exception{
        if(!Files.exists(j))return 0;return Files.readAllLines(j).stream().filter(s->"reserve".equals(str(parse(s),"event"))).count();
    }
    @Test void all60AndFreshJournal()throws Exception{
        Inputs i=setup();Path r=responses(JevHoldoutPilot.PINNED,300,0,false,false),j=temp.resolve("j");
        assertEquals(0,fake(i,r,j));assertEquals(60,reservations(j));
        assertEquals(301,Files.readAllLines(j).size());assertEquals(2,fake(i,r,j));assertEquals(60,reservations(j));
    }
    @Test void pinnedVersionDrift()throws Exception{
        Inputs i=setup();Path j=temp.resolve("j");
        assertEquals(2,fake(i,responses("jev-1.14-20990101",300,0,false,false),j));assertEquals(1,reservations(j));
    }
    @Test void duplicateResponseStops()throws Exception{
        Inputs i=setup();Path j=temp.resolve("j");
        assertEquals(2,fake(i,responses(JevHoldoutPilot.PINNED,300,0,true,false),j));assertEquals(2,reservations(j));
    }
    @Test void malformedResponseStops()throws Exception{
        Inputs i=setup();Path j=temp.resolve("j");
        assertEquals(2,fake(i,responses(JevHoldoutPilot.PINNED,300,0,false,true),j));assertEquals(1,reservations(j));
    }
    @Test void creditsRejected()throws Exception{
        Inputs i=setup();Path j=temp.resolve("j");
        assertEquals(2,fake(i,responses(JevHoldoutPilot.PINNED,300,1,false,false),j));assertEquals(1,reservations(j));
    }
    @Test void aggregateCapStopsBeforeFourthReservation()throws Exception{
        Inputs i=setup();Path j=temp.resolve("j");
        assertEquals(2,fake(i,responses(JevHoldoutPilot.PINNED,32000,0,false,false),j));assertEquals(3,reservations(j));
    }
    @Test void perCallCapStops()throws Exception{
        Inputs i=setup();Path j=temp.resolve("j");
        assertEquals(2,fake(i,responses(JevHoldoutPilot.PINNED,32001,0,false,false),j));assertEquals(1,reservations(j));
    }
    @Test void changedFixtureFailsBeforeJournal()throws Exception{
        Inputs i=setup();Path j=temp.resolve("j");Files.writeString(i.fixture(),Files.readString(i.fixture())+" ");
        assertEquals(2,fake(i,responses(JevHoldoutPilot.PINNED,300,0,false,false),j));assertFalse(Files.exists(j));
    }
    @Test void goldFieldIsRejectedEvenOnFreshBinding()throws Exception{
        Inputs i=setup();var f=parse(Files.readString(i.fixture()));f.getAsJsonArray("cases").get(0).getAsJsonObject().addProperty("goldLabel","SUPPORT");
        Files.writeString(i.fixture(),f.toString());assertThrows(Failure.class,()->JevHoldoutPilot.prepare(i.manifest(),i.fixture(),i.baseline(),temp.resolve("new-binding"),true));
    }
    @Test void fakeManifestCannotBecomeLiveEvenWithFlag()throws Exception{
        Inputs i=setup();Path j=temp.resolve("j");
        try(var sink=new PrintStream(OutputStream.nullOutputStream())){
            assertEquals(2,Main.run(new String[]{"jev-holdout-pilot",i.binding().toString(),j.toString(),temp.resolve("no-key").toString(),"--authorize-holdout"},sink,sink));
        }
        assertFalse(Files.exists(j));
    }
    @Test void duplicateReserveClaimRejected()throws Exception{
        Inputs i=setup();var m=parse(Files.readString(i.manifest()));m.getAsJsonArray("reserveClaimIds").set(1,m.getAsJsonArray("reserveClaimIds").get(0));
        Files.writeString(i.manifest(),m.toString());assertThrows(Failure.class,()->JevHoldoutPilot.prepare(i.manifest(),i.fixture(),i.baseline(),temp.resolve("new-binding"),true));
    }
}
