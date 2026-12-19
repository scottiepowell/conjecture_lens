package org.conjecturelens;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Map;

/** Shared durable accounting contract for every live provider dispatch. */
interface UsageLedger extends AutoCloseable {
    int dispatchCount();
    void ensureNanoRoom();
    void ensureRouteRoom();
    BigDecimal nanoAllowance();
    String reserve(String provider, BigDecimal allowance, Map<String, Object> metadata) throws IOException;
    void settle(String id, BigDecimal cost, Map<String, Object> usage, Map<String, Object> result) throws IOException;
    Map<String, Object> passReport(int afterSequence);
    Map<String, Object> report();
    String ledgerPath();
    @Override void close() throws IOException;
}
