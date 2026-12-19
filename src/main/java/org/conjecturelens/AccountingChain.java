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
    static CarryForwardBudget.Snapshot verifyNested(Path first, String firstFingerprint, Path second, String secondFingerprint,
            Path nested, String nestedFingerprint, BigDecimal ceiling) throws IOException {
        var prior = CarryForwardBudget.verifyPrior(List.of(first, second), List.of(firstFingerprint, secondFingerprint), ceiling);
        LiveKeys.noSymlinks(nested);
        if (!Files.isRegularFile(nested) || !Files.getPosixFilePermissions(nested).equals(java.nio.file.attribute.PosixFilePermissions.fromString("rw-------")))
            throw new Failure(Failure.Code.IO_ERROR);
        List<String> lines = Files.readAllLines(nested); if (lines.isEmpty()) throw new Failure(Failure.Code.HALTED);
        JsonObject header = parse(lines.getFirst());
        if (!"header".equals(str(header, "event")) || count(header, "schemaVersion") != 1
            || !nestedFingerprint.equals(str(header, "scopeFingerprint"))
            || number(header, "priorSettledUsd").compareTo(prior.settledUsd()) != 0
            || number(header, "priorHeldUsd").signum() != 0
            || number(header, "cumulativeCapUsd").compareTo(ceiling) != 0) throw new Failure(Failure.Code.HALTED);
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
                BigDecimal cost = number(event, "estimatedUsd"); if (cost.signum() < 0 || !event.has("usage") || !event.has("result")) throw new Failure(Failure.Code.HALTED);
                nestedSettled = nestedSettled.add(cost); pending = null;
            } else throw new Failure(Failure.Code.HALTED);
        }
        if (pending != null) throw new Failure(Failure.Code.HALTED);
        var records = new java.util.ArrayList<CarryForwardBudget.Prior>(prior.journals());
        records.add(new CarryForwardBudget.Prior(nested.toAbsolutePath().normalize().toString(), nestedFingerprint, nestedSettled, BigDecimal.ZERO, dispatches));
        BigDecimal total = prior.settledUsd().add(nestedSettled);
        if (total.compareTo(ceiling) > 0) throw new Failure(Failure.Code.HALTED);
        return new CarryForwardBudget.Snapshot(List.copyOf(records), total, BigDecimal.ZERO,
            prior.dispatches() + dispatches, ceiling);
    }
    static CarryForwardBudget.Snapshot verifyRecursive(Path first, String firstFingerprint, Path second, String secondFingerprint,
            Path nested, String nestedFingerprint, Path nested2, String nestedFingerprint2, BigDecimal ceiling) throws IOException {
        var base = verifyNested(first, firstFingerprint, second, secondFingerprint, nested, nestedFingerprint, ceiling);
        LiveKeys.noSymlinks(nested2);
        if (!Files.isRegularFile(nested2) || !Files.getPosixFilePermissions(nested2).equals(java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"))) throw new Failure(Failure.Code.IO_ERROR);
        List<String> lines = Files.readAllLines(nested2); if (lines.isEmpty()) throw new Failure(Failure.Code.HALTED);
        JsonObject header = parse(lines.getFirst());
        if (!"header".equals(str(header, "event")) || count(header, "schemaVersion") != 1 || !nestedFingerprint2.equals(str(header, "scopeFingerprint"))
            || number(header, "priorSettledUsd").compareTo(base.settledUsd()) != 0 || number(header, "priorHeldUsd").signum() != 0
            || number(header, "cumulativeCapUsd").compareTo(ceiling) != 0) throw new Failure(Failure.Code.HALTED);
        JsonArray links = header.getAsJsonArray("priorJournals"); if (links == null || links.size() != base.journals().size()) throw new Failure(Failure.Code.HALTED);
        for (int i = 0; i < links.size(); i++) if (!linkMatches(links.get(i).getAsJsonObject(), Path.of(base.journals().get(i).path()), base.journals().get(i).fingerprint())) throw new Failure(Failure.Code.HALTED);
        var ids = new HashSet<String>(); String pending = null; int sequence = 0, dispatches = 0; BigDecimal settled = BigDecimal.ZERO;
        for (int i = 1; i < lines.size(); i++) {
            JsonObject event = parse(lines.get(i)); String kind = str(event, "event");
            if ("reserve".equals(kind)) {
                if (pending != null || count(event, "sequence") != ++sequence || !"nano".equals(str(event, "provider")) || !ids.add(str(event, "id"))) throw new Failure(Failure.Code.HALTED);
                pending = str(event, "id"); dispatches++;
            } else if ("settle".equals(kind)) {
                if (pending == null || !pending.equals(str(event, "id")) || number(event, "estimatedUsd").signum() < 0 || !event.has("usage") || !event.has("result")) throw new Failure(Failure.Code.HALTED);
                settled = settled.add(number(event, "estimatedUsd")); pending = null;
            } else throw new Failure(Failure.Code.HALTED);
        }
        if (pending != null) throw new Failure(Failure.Code.HALTED);
        var records = new java.util.ArrayList<CarryForwardBudget.Prior>(base.journals());
        records.add(new CarryForwardBudget.Prior(nested2.toAbsolutePath().normalize().toString(), nestedFingerprint2, settled, BigDecimal.ZERO, dispatches));
        BigDecimal total = base.settledUsd().add(settled); if (total.compareTo(ceiling) > 0) throw new Failure(Failure.Code.HALTED);
        return new CarryForwardBudget.Snapshot(List.copyOf(records), total, BigDecimal.ZERO, base.dispatches() + dispatches, ceiling);
    }
    private static boolean linkMatches(JsonObject link, Path expected, String fingerprint) {
        return str(link, "path").equals(expected.toAbsolutePath().normalize().toString())
            && str(link, "configSha256").equals(fingerprint);
    }
}
