package org.conjecturelens;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

record Config(String model, BigDecimal maxSpendUsd, int maxCalls, int maxInputTokens,
              int maxOutputTokens, int timeoutSeconds, int concurrency, int retries,
              BigDecimal inputUsdPerMillion, BigDecimal outputUsdPerMillion,
              String rateSource, LocalDate rateDate) {
    static final Set<String> KEYS = Set.of("model", "maxSpendUsd", "maxCalls", "maxInputTokens",
        "maxOutputTokens", "timeoutSeconds", "concurrency", "retries", "inputUsdPerMillion",
        "outputUsdPerMillion", "rateSource", "rateDate");

    Config {
        if (model == null || !model.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,127}")
            || !positive(maxSpendUsd) || maxCalls <= 0 || maxInputTokens <= 0
            || maxOutputTokens <= 0 || timeoutSeconds <= 0 || concurrency != 1 || retries != 0
            || !positive(inputUsdPerMillion) || !positive(outputUsdPerMillion)
            || rateSource == null || !rateSource.matches("[A-Za-z0-9:/._-]{1,256}") || rateDate == null)
            throw new Failure(Failure.Code.INVALID_CONFIG);
    }
    private static boolean positive(BigDecimal value) {
        return value != null && value.signum() > 0 && value.precision() <= 24
            && value.scale() >= 0 && value.scale() <= 12;
    }
    static Config read(Path path) throws IOException {
        if (Files.size(path) > 65536) throw new Failure(Failure.Code.INVALID_CONFIG);
        return from(Fields.read(Files.newBufferedReader(path), Failure.Code.INVALID_CONFIG));
    }
    static Config from(Map<String, String> f) {
        if (!f.keySet().equals(KEYS)) throw new Failure(Failure.Code.INVALID_CONFIG);
        try {
            return new Config(f.get("model"), new BigDecimal(f.get("maxSpendUsd")),
                Integer.parseInt(f.get("maxCalls")), Integer.parseInt(f.get("maxInputTokens")),
                Integer.parseInt(f.get("maxOutputTokens")), Integer.parseInt(f.get("timeoutSeconds")),
                Integer.parseInt(f.get("concurrency")), Integer.parseInt(f.get("retries")),
                new BigDecimal(f.get("inputUsdPerMillion")), new BigDecimal(f.get("outputUsdPerMillion")),
                f.get("rateSource"), LocalDate.parse(f.get("rateDate")));
        } catch (RuntimeException e) { throw new Failure(Failure.Code.INVALID_CONFIG); }
    }
    BigDecimal cost(int input, int output) {
        return inputUsdPerMillion.multiply(BigDecimal.valueOf(input))
            .add(outputUsdPerMillion.multiply(BigDecimal.valueOf(output))).movePointLeft(6);
    }
    BigDecimal reservation() { return cost(maxInputTokens, maxOutputTokens); }
}
