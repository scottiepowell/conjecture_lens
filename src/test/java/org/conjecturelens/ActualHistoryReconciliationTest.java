package org.conjecturelens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.math.BigDecimal;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Explicit opt-in check for private historical journals; excluded from the default suite. */
@Tag("actual-history")
class ActualHistoryReconciliationTest {
    @Test void task0011To0013HistoryReconcilesReadOnly() throws Exception {
        var combined = AccountingChain.verifyNested(Path.of("runs/live/usage.jsonl"),
            "c742ca676f738fb79b1607cb93aebc9b6c563b778535352843b2ddb8e8ba3c7a",
            Path.of("runs/task0012/ledger/usage.jsonl"),
            "2742c76ac59a2af1003e9bae84ed54caef385980ea7bdda7ba260dd660ad95a7",
            Path.of("runs/task0013/ledger/usage.jsonl"),
            "ea73d2e1bc6a0ab34656573a7b6a2025249e4f9c256ed089e0b8676b701ea3fc",
            new BigDecimal("0.50"));
        assertEquals(new BigDecimal("0.00356060"), combined.settledUsd());
        assertEquals(new BigDecimal("0.49643940"), combined.remainingUsd());
    }
}
