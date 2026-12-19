package org.conjecturelens;

import java.math.BigDecimal;

/** In-memory, single-run accounting foundation. No transport, timers, persistence or replay. */
final class Budget {
    private final Config config;
    private int calls;
    private BigDecimal charged = BigDecimal.ZERO;
    private BigDecimal pending;
    private int inputLimit;
    private int outputLimit;
    private long started;
    private boolean halted;

    Budget(Config config) { this.config = config; }
    synchronized void reserve(int inputTokens, int outputTokens, long nowNanos) {
        if (halted) throw new Failure(Failure.Code.HALTED);
        if (pending != null) throw new Failure(Failure.Code.BUSY);
        if (inputTokens <= 0 || outputTokens <= 0 || inputTokens > config.maxInputTokens()
            || outputTokens > config.maxOutputTokens()) throw new Failure(Failure.Code.INVALID_USAGE);
        if (calls >= config.maxCalls()) throw new Failure(Failure.Code.CALL_CAP);
        BigDecimal amount = config.cost(inputTokens, outputTokens);
        if (charged.add(amount).compareTo(config.maxSpendUsd()) > 0) throw new Failure(Failure.Code.SPEND_CAP);
        pending = amount;
        inputLimit = inputTokens;
        outputLimit = outputTokens;
        started = nowNanos;
        calls++;
    }
    synchronized void reconcile(int inputTokens, int outputTokens) {
        requirePending();
        if (inputTokens < 0 || outputTokens < 0 || inputTokens > inputLimit || outputTokens > outputLimit) {
            // Preserve the reservation and halt: these usage figures cannot be trusted.
            unknown();
            throw new Failure(Failure.Code.INVALID_USAGE);
        }
        charged = charged.add(config.cost(inputTokens, outputTokens));
        pending = null;
    }
    synchronized boolean expire(long nowNanos) {
        requirePending();
        if (nowNanos - started < config.timeoutSeconds() * 1_000_000_000L) return false;
        unknown();
        return true;
    }
    synchronized void unknown() {
        requirePending();
        // Unknown billing retains the full allowance and blocks further dispatch/retry.
        charged = charged.add(pending);
        pending = null;
        halted = true;
    }
    private void requirePending() {
        if (pending == null) throw new Failure(Failure.Code.NO_RESERVATION);
    }
    synchronized int calls() { return calls; }
    synchronized BigDecimal committedAllowance() { return charged.add(pending == null ? BigDecimal.ZERO : pending); }
    synchronized boolean halted() { return halted; }
}
