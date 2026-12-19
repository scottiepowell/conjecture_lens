package org.conjecturelens;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;

/** User assumptions, not measured or tokenized usage. */
record Scenario(int nanoInputTokens, int nanoOutputTokens, int jevInputTokens,
                int jevOutputTokens, BigDecimal maxTotalSpendUsd) {
    Scenario {
        if (nanoInputTokens <= 0 || nanoOutputTokens <= 0 || jevInputTokens <= 0
            || jevOutputTokens <= 0 || !Config.positive(maxTotalSpendUsd))
            throw new Failure(Failure.Code.INVALID_CONFIG);
    }
    static Scenario read(Path path) throws IOException {
        if (Files.size(path) > 65536) throw new Failure(Failure.Code.INVALID_CONFIG);
        return from(Fields.read(Files.newBufferedReader(path), Failure.Code.INVALID_CONFIG));
    }
    static Scenario from(Map<String, String> f) {
        if (!f.keySet().equals(Set.of("nanoInputTokens", "nanoOutputTokens", "jevInputTokens",
            "jevOutputTokens", "maxTotalSpendUsd"))) throw new Failure(Failure.Code.INVALID_CONFIG);
        try {
            return new Scenario(Integer.parseInt(f.get("nanoInputTokens")), Integer.parseInt(f.get("nanoOutputTokens")),
                Integer.parseInt(f.get("jevInputTokens")), Integer.parseInt(f.get("jevOutputTokens")),
                new BigDecimal(f.get("maxTotalSpendUsd")));
        } catch (RuntimeException e) { throw new Failure(Failure.Code.INVALID_CONFIG); }
    }
    void validate(Config nano, Config jev) {
        if (nanoInputTokens > nano.maxInputTokens() || nanoOutputTokens > nano.maxOutputTokens()
            || jevInputTokens > jev.maxInputTokens() || jevOutputTokens > jev.maxOutputTokens())
            throw new Failure(Failure.Code.INVALID_USAGE);
    }
}
