package org.conjecturelens;

/** Only fixed codes cross the CLI error boundary; input and exception text never do. */
final class Failure extends RuntimeException {
    enum Code { INVALID_CONFIG, INVALID_FIXTURE, CALL_CAP, SPEND_CAP, BUSY,
        HALTED, LIVE_DISABLED, CREDENTIALS, PROVIDER_RESPONSE, PROVIDER_IO, INVALID_USAGE, NO_RESERVATION, IO_ERROR, USAGE, INTERNAL_ERROR }
    final Code code;
    Failure(Code code) { super(code.name()); this.code = code; }
}
