package org.conjecturelens;

import java.util.Map;
import static org.conjecturelens.Fixtures.object;

/** Internal staging contract, not an HTTP or provider SDK implementation. */
interface MockProvider {
    Map<String, Object> respond(String fakeKey, Fixtures.Fixture fixture, String representation,
                              int assumedInputTokens, int assumedOutputTokens);

    final class Nano implements MockProvider {
        @Override public Map<String, Object> respond(String key, Fixtures.Fixture f, String representation, int input, int output) {
            MockKeys.require(key, MockKeys.NANO);
            if (!representation.equals("prose") && !representation.equals("json")) throw new Failure(Failure.Code.INVALID_USAGE);
            var text = "SIMULATED NANO OUTPUT: " + f.statements().stream()
                .map(s -> s.text() + " [" + s.id() + "]").collect(java.util.stream.Collectors.joining(" "));
            return result("mock-openai-nano", f.id(), representation, input, output,
                object("text", text, "strategy", "deterministic-source-echo-not-inference"));
        }
    }
    final class Jev implements MockProvider {
        @Override public Map<String, Object> respond(String key, Fixtures.Fixture f, String representation, int input, int output) {
            MockKeys.require(key, MockKeys.JEV);
            if (!representation.equals("canonical")) throw new Failure(Failure.Code.INVALID_USAGE);
            return result("mock-jev", f.id(), representation, input, output,
                object("label", "SIMULATED JEV ANNOTATIONS", "statementIds", f.statements().stream().map(Fixtures.Statement::id).toList(),
                    "strategy", "source-id-index-not-evidence-verification"));
        }
    }
    private static Map<String, Object> result(String provider, String fixture, String representation, int input, int output,
                                              Map<String, Object> payload) {
        if (input <= 0 || output <= 0) throw new Failure(Failure.Code.INVALID_USAGE);
        return object("provider", provider, "fixtureId", fixture, "representation", representation,
            "simulated", true, "usageBasis", "user-supplied-assumptions-not-measured",
            "assumedInputTokens", input, "assumedOutputTokens", output, "payload", payload);
    }
}
