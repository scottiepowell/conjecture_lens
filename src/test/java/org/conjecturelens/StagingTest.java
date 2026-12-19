package org.conjecturelens;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;
import static org.conjecturelens.FoundationTest.fails;

class StagingTest {
    Config nano() throws Exception { return Config.read(Path.of("config/mock/nano.properties")); }
    Config jev() throws Exception { return Config.read(Path.of("config/mock/jev.properties")); }
    Scenario scenario() throws Exception { return Scenario.read(Path.of("config/mock/scenario.properties")); }
    MockKeys keys() throws Exception { return MockKeys.read(Path.of("config/mock/fake-keys.properties")); }
    @SuppressWarnings("unchecked")
    Map<String,Object> combined(Map<String,Object> report) { return (Map<String,Object>)report.get("combined"); }
    void money(String expected, Object actual) { assertEquals(0, new BigDecimal(expected).compareTo((BigDecimal)actual)); }

    @Test void exactDemoArithmetic() throws Exception {
        var c = combined(Estimate.report(nano(), jev(), scenario()));
        money("0.0049", c.get("scenarioUsd"));
        money("0.029", c.get("ceilingUsd"));
        money("0.0251", c.get("scenarioHeadroomUsd"));
        money("0.001", c.get("ceilingHeadroomUsd"));
        assertEquals(true, c.get("scenarioAffordable"));
        assertEquals(true, c.get("ceilingAffordable"));
    }
    @Test void combinedBoundaryAndOverageAreReportedWithoutDispatch() throws Exception {
        var s = new Scenario(200,50,100,20,new BigDecimal("0.029"));
        Estimate.requireAffordable(nano(),jev(),s);
        var low = new Scenario(200,50,100,20,new BigDecimal("0.028999"));
        var c = combined(Estimate.report(nano(),jev(),low));
        assertEquals(true,c.get("scenarioAffordable"));
        assertEquals(false,c.get("ceilingAffordable"));
        money("-0.000001",c.get("ceilingHeadroomUsd"));
        fails(Failure.Code.SPEND_CAP, () -> Estimate.requireAffordable(nano(),jev(),low));
    }
    @Test void providerCapsCountSeparately() throws Exception {
        var lowNano = FoundationTest.config("maxCalls","9");
        assertEquals(false,combined(Estimate.report(lowNano,jev(),scenario())).get("withinCallCaps"));
        fails(Failure.Code.CALL_CAP, () -> Estimate.requireAffordable(lowNano,jev(),scenario()));
        var lowJev = FoundationTest.config("maxCalls","4");
        fails(Failure.Code.CALL_CAP, () -> Estimate.requireAffordable(nano(),lowJev,scenario()));
        var lowSpend = FoundationTest.config("maxSpendUsd","0.000001");
        assertEquals(false,combined(Estimate.report(nano(),lowSpend,scenario())).get("scenarioAffordable"));
        fails(Failure.Code.SPEND_CAP, () -> Estimate.requireAffordable(nano(),lowSpend,scenario()));
    }
    @Test void budgetFailurePrecedesEveryAdapterInvocation() throws Exception {
        var calls = new AtomicInteger();
        MockProvider spy = (k,f,r,i,o) -> { calls.incrementAndGet(); throw new AssertionError("Must not dispatch"); };
        var low = new Scenario(200,50,100,20,new BigDecimal("0.001"));
        fails(Failure.Code.SPEND_CAP, () -> Staging.run(nano(),jev(),low,keys(),Fixtures.load(),"id","time",spy,spy));
        assertEquals(0,calls.get());
    }
    @Test void invalidAssumptionsRejected() throws Exception {
        fails(Failure.Code.INVALID_CONFIG, () -> new Scenario(0,1,1,1,BigDecimal.ONE));
        fails(Failure.Code.INVALID_CONFIG, () -> new Scenario(1,1,1,1,BigDecimal.ZERO));
        fails(Failure.Code.INVALID_CONFIG, () -> Scenario.from(Map.of()));
        fails(Failure.Code.INVALID_USAGE, () -> Estimate.report(nano(),jev(),new Scenario(1001,50,100,20,BigDecimal.ONE)));
        fails(Failure.Code.INVALID_USAGE, () -> Estimate.report(nano(),jev(),new Scenario(200,101,100,20,BigDecimal.ONE)));
        fails(Failure.Code.INVALID_USAGE, () -> Estimate.report(nano(),jev(),new Scenario(200,50,1001,20,BigDecimal.ONE)));
        fails(Failure.Code.INVALID_USAGE, () -> Estimate.report(nano(),jev(),new Scenario(200,50,100,101,BigDecimal.ONE)));
    }
    @Test void adaptersRequireTheirOwnFakeKeysAndAreDeterministic() throws Exception {
        var f = Fixtures.load().getFirst();
        var nano = new MockProvider.Nano(); var jev = new MockProvider.Jev();
        var first = nano.respond(keys().nano(),f,"prose",200,50);
        assertEquals(first,nano.respond(keys().nano(),f,"prose",200,50));
        assertEquals(true,first.get("simulated"));
        assertEquals(jev.respond(keys().jev(),f,"canonical",100,20),jev.respond(keys().jev(),f,"canonical",100,20));
        for (String bad : new String[]{"", "SYNTHETIC_INVALID_KEY_DO_NOT_ECHO", MockKeys.JEV})
            fails(Failure.Code.INVALID_CONFIG, () -> nano.respond(bad,f,"prose",200,50));
        fails(Failure.Code.INVALID_CONFIG, () -> jev.respond(MockKeys.NANO,f,"canonical",100,20));
        assertFalse(keys().toString().contains(MockKeys.NANO));
        assertFalse(keys().toString().contains(MockKeys.JEV));
    }
    @Test void completeStageHasFifteenSimulationsAndNoKeysOrGoldAnswers() throws Exception {
        var run = Staging.run(nano(),jev(),scenario(),keys(),Fixtures.load(),"id","time");
        String encoded = Json.encode(run);
        assertFalse(encoded.contains(MockKeys.NANO));
        assertFalse(encoded.contains(MockKeys.JEV));
        assertFalse(encoded.contains("REVIEWER_ONLY"));
        assertFalse(encoded.contains("requiredObservations"));
        assertEquals(false,run.get("liveAuthorized"));
        assertEquals("simulated-offline",run.get("status"));
        assertEquals(15,((java.util.List<?>)run.get("responses")).size());
        @SuppressWarnings("unchecked") var simulation = (Map<String,Object>)run.get("simulation");
        assertEquals(10,simulation.get("nanoCalls"));
        assertEquals(5,simulation.get("jevCalls"));
        money("0.0049",simulation.get("totalAssumedCostUsd"));
    }
}
