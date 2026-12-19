package org.conjecturelens;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static org.conjecturelens.Fixtures.object;
import static org.conjecturelens.WireJson.*;

/** Verifies the two immutable journals and one linked Task 0013 carry-forward journal. */
final class AccountingChain {
    private AccountingChain() {}
    static Map<String, Object> verify(Path first, String firstFingerprint, Path second, String secondFingerprint,
            Path nested, BigDecimal ceiling) throws IOException {
        var prior = CarryForwardBudget.verifyPrior(List.of(first, second), List.of(firstFingerprint, secondFingerprint), ceiling);
        List<String> lines = Files.readAllLines(nested); if (lines.isEmpty()) throw new Failure(Failure.Code.HALTED);
        JsonObject header = parse(lines.getFirst());
        if (!"header".equals(str(header, "event")) || count(header, "schemaVersion") != 1
            || number(header, "priorSettledUsd").compareTo(prior.settledUsd()) != 0
            || number(header, "priorHeldUsd").signum() != 0) throw new Failure(Failure.Code.HALTED);
        JsonArray links = header.getAsJsonArray("priorJournals"); if (links == null || links.size() != 2) throw new Failure(Failure.Code.HALTED);
        if (!linkMatches(links.get(0).getAsJsonObject(), first, firstFingerprint)
            || !linkMatches(links.get(1).getAsJsonObject(), second, secondFingerprint)) throw new Failure(Failure.Code.HALTED);
        var ids = new HashSet<String>(); String pending = null; int sequence = 0, dispatches = 0; BigDecimal nestedSettled = BigDecimal.ZERO;
        for (int i = 1; i < lines.size(); i++) {
            JsonObject event = parse(lines.get(i)); String kind = str(event, "event");
            if ("reserve".equals(kind)) {
                if (pending != null || count(event, "sequence") != sequence + 1 || !"nano".equals(str(event, "provider"))
                    || !ids.add(str(event, "id"))) throw new Failure(Failure.Code.HALTED);
                pending = str(event, "id"); sequence++; dispatches++;
            } else if ("settle".equals(kind)) {
                if (pending == null || !pending.equals(str(event, "id"))) throw new Failure(Failure.Code.HALTED);
                nestedSettled = nestedSettled.add(number(event, "estimatedUsd")); pending = null;
            } else throw new Failure(Failure.Code.HALTED);
        }
        if (pending != null || number(header, "cumulativeCapUsd").compareTo(ceiling) != 0) throw new Failure(Failure.Code.HALTED);
        BigDecimal total = prior.settledUsd().add(nestedSettled);
        return object("firstSettledUsd", prior.journals().get(0).settledUsd(), "secondSettledUsd", prior.journals().get(1).settledUsd(),
            "nestedSettledUsd", nestedSettled, "totalSettledUsd", total, "remainingUsd", ceiling.subtract(total),
            "nestedDispatches", dispatches, "holds", 0, "countedOnce", true);
    }
    private static boolean linkMatches(JsonObject link, Path expected, String fingerprint) {
        return str(link, "path").equals(expected.toAbsolutePath().normalize().toString())
            && str(link, "configSha256").equals(fingerprint);
    }
}
