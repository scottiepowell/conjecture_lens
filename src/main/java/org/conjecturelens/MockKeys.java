package org.conjecturelens;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

/** Only these public dummy markers can enter the in-process mock boundary. */
final class MockKeys {
    static final String NANO = "FAKE_NANO_KEY_FOR_LOCAL_TESTS_ONLY";
    static final String JEV = "FAKE_JEV_KEY_FOR_LOCAL_TESTS_ONLY";
    private MockKeys() {}
    static MockKeys read(Path path) throws IOException {
        if (Files.size(path) > 65536) throw new Failure(Failure.Code.INVALID_CONFIG);
        var f = Fields.read(Files.newBufferedReader(path), Failure.Code.INVALID_CONFIG);
        if (!f.keySet().equals(Set.of("nanoApiKey", "jevApiKey"))) throw new Failure(Failure.Code.INVALID_CONFIG);
        require(f.get("nanoApiKey"), NANO);
        require(f.get("jevApiKey"), JEV);
        return new MockKeys();
    }
    static void require(String supplied, String expected) {
        if (!expected.equals(supplied)) throw new Failure(Failure.Code.INVALID_CONFIG);
    }
    String nano() { return NANO; }
    String jev() { return JEV; }
    @Override public String toString() { return "MockKeys[REDACTED]"; }
}
