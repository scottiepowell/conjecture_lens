package org.conjecturelens;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.UUID;
import static org.conjecturelens.Fixtures.object;
import static org.conjecturelens.WireJson.str;
import static org.conjecturelens.WireJson.count;

public final class Main {
    private Main() {}
    public static void main(String[] args) { System.exit(run(args, System.out, System.err)); }

    static int run(String[] args, PrintStream out, PrintStream err) { return run(args, out, err, null); }
    static int run(String[] args, PrintStream out, PrintStream err, ProviderTransport injectedTransport) {
        try {
            if (args.length == 1 && args[0].equals("--help")) {
                out.println("Usage: java -jar conjecture-lens-0.1.0.jar plan CONFIG.properties");
                out.println("Also: estimate NANO_CONFIG JEV_CONFIG SCENARIO, or stage NANO_CONFIG JEV_CONFIG SCENARIO FAKE_KEYS");
                out.println("Plan/estimate/stage stay offline. Live: live-check CONFIG; live-usage CONFIG;");
                out.println("live|live-nano CONFIG FIXTURE prose|json --authorize-live (requires enabled config and confirmed budgets)");
                out.println("live-source-nano CONFIG SOURCE_FILE prose|json --authorize-live (one approved external excerpt)");
                out.println("live-source-nano-carry CONFIG SCOPE.properties SOURCE_FILE prose|json --authorize-live (linked cumulative scope)");
                out.println("citation-audit SOURCE_FILE prose|json RESPONSE_FILE (offline citation validation)");
                out.println("blinded-audit PROTOCOL.json ANSWERS.json KEY.json (offline key-separated Sol/Nano audit)");
                out.println("triage-baseline FIXTURE.json (offline deterministic claim triage)");
                out.println("triage-experimental FIXTURE.json (opt-in time/quantity consistency experiment)");
                out.println("review-screen SOURCE_FILE RESPONSE_FILE REVIEW_STORE [PORT] [DURATION_MS] (loopback only)");
                out.println("review-pilot PILOT_REVIEW_ROOT [PORT] [DURATION_MS] (fixed Task 0076 cases; loopback only)");
                out.println("review-pilot-resume PILOT_REVIEW_ROOT [PORT] [DURATION_MS] (explicitly resume a pilot store)");
                out.println("jev-reconcile-uncharged JEV_JOURNAL SCOPE_FINGERPRINT ACCOUNT_KEY_SHA256 EVIDENCE.json (offline; append-only)");
                out.println("jev-one-call-scope SCOPE_JOURNAL LEGACY_JOURNAL SCOPE_FINGERPRINT LEGACY_SHA256 --fake (offline smoke)");
                out.println("jev-recovery-smoke JOURNAL --fake (offline; no network)");
                out.println("jev-bounded-fake-eval PLAN.json RESPONSES.json JOURNAL --fake (offline; no network)");
                out.println("jev-canary PLAN.json JOURNAL --fake (one-case offline preflight; no live dispatch)");
                out.println("jev-scifact-pilot MANIFEST.json RESPONSES.json JOURNAL --fake (24-case offline pilot)");
                out.println("jev-scifact-pilot MANIFEST.json JOURNAL JEV_KEY_FILE TRUSTED_BINDING.json --authorize-live (explicit approval only)");
                out.println("jev-monitored-pilot MANIFEST.json RESPONSES.json JOURNAL TRUSTED_BINDING.json --fake (offline monitored rehearsal)");
                out.println("jev-monitored-pilot MANIFEST.json JOURNAL TRUSTED_BINDING.json JEV_KEY_FILE --authorize-monitored (explicit monitored opt-in)");
                out.println("jev-remaining-pilot BINDING.json RESPONSES.json JOURNAL --fake (offline remaining-216 rehearsal)");
                out.println("jev-remaining-pilot BINDING.json JOURNAL JEV_KEY_FILE --authorize-monitored (explicit remaining-216 opt-in)");
                out.println("jev-holdout-pilot MANIFEST FIXTURE BASELINE BINDING --prepare (offline scope binding)");
                out.println("jev-holdout-pilot BINDING --preflight (offline strict verification)");
                out.println("jev-holdout-pilot BINDING RESPONSES JOURNAL --fake (synthetic only)");
                out.println("jev-holdout-pilot BINDING JOURNAL JEV_KEY_FILE --authorize-holdout (separate explicit approval)");
                out.println("jev-usgs-smoke CONFIG SOURCE SCOPE LEGACY SCOPE_FP LEGACY_SHA ATTEMPT SOURCE_SHA --fake|--authorize-live");
                out.println("paired-offline MANIFEST.json FAKE_RESPONSE_DIR (offline Nano/Jev label arms)");
                out.println("paired-live CONFIG MANIFEST.json --authorize-live (disabled by default)");
                out.println("paired-live-carry CONFIG SCOPE.properties MANIFEST.json --authorize-live (linked cumulative scope)");
                out.println("paired-mock-labels CONFIG SCOPE.properties MANIFEST.json LABELS.json --authorize-live (Nano only; local Jev-shaped labels)");
                return 0;
            }
            if (args.length == 4 && args[0].equals("paired-live") && args[3].equals("--authorize-live")) {
                LiveConfig config = LiveConfig.read(Path.of(args[1]));
                var today = java.time.LocalDate.now(java.time.ZoneOffset.UTC); config.requireReady(today);
                var cases = PairedLiveRunner.readCases(Path.of(args[2])); LiveKeys keys = LiveKeys.read(config);
                try (var ledger = LiveLedger.open(Path.of(config.get("ledgerDirectory")), config);
                     var transport = injectedTransport == null ? new ProviderTransport.Https(config.integer("timeoutSeconds")) : injectedTransport) {
                    var result = PairedLiveRunner.run(cases, config, keys, transport, ledger,
                        new JevPilotScope(2, 1000, 2), today);
                    out.println(Json.encode(result));
                }
                return 0;
            }
            if (args.length == 5 && args[0].equals("paired-live-carry") && args[4].equals("--authorize-live")) {
                LiveConfig config = LiveConfig.read(Path.of(args[1]));
                var today = java.time.LocalDate.now(java.time.ZoneOffset.UTC); config.requireReady(today);
                CarryForwardBudget.Plan plan = CarryForwardBudget.readPlan(Path.of(args[2]));
                CarryForwardBudget.Snapshot prior = plan.rootJournal() != null
                    ? AccountingChain.verifyTree(plan.rootJournal(), plan.rootFingerprint(), plan.ceilingUsd())
                    : plan.nestedJournal2() != null
                    ? AccountingChain.verifyRecursive(plan.priorJournals().get(0), plan.fingerprints().get(0), plan.priorJournals().get(1), plan.fingerprints().get(1), plan.nestedJournal(), plan.nestedFingerprint(), plan.nestedJournal2(), plan.nestedFingerprint2(), plan.ceilingUsd())
                    : plan.nestedJournal() == null
                    ? CarryForwardBudget.verifyPrior(plan.priorJournals(), plan.fingerprints(), plan.ceilingUsd())
                    : AccountingChain.verifyNested(plan.priorJournals().get(0), plan.fingerprints().get(0),
                        plan.priorJournals().get(1), plan.fingerprints().get(1), plan.nestedJournal(), plan.nestedFingerprint(), plan.ceilingUsd());
                var cases = PairedLiveRunner.readCases(Path.of(args[3])); LiveKeys keys = LiveKeys.read(config);
                Path jevPath = plan.scopeLedger().resolveSibling("jev.jsonl");
                JevPilotScope.Limits jevLimits = JevPilotScope.readLimits(jevPath);
                int jevCalls = jevLimits == null ? 2 : jevLimits.maxDecisions();
                int jevCredits = jevLimits == null ? 2 : jevLimits.maxCredits();
                try (var ledger = CarryForwardBudget.open(plan.scopeLedger(), prior, plan.allowanceUsd(), plan.maxNewCalls());
                     var jevScope = JevPilotScope.open(jevPath, jevCalls, jevCredits);
                     var transport = injectedTransport == null ? new ProviderTransport.Https(config.integer("timeoutSeconds")) : injectedTransport) {
                    var result = PairedLiveRunner.run(cases, config, keys, transport, ledger, jevScope, today);
                    out.println(Json.encode(result));
                }
                return 0;
            }
            if (args.length == 10 && args[0].equals("jev-usgs-smoke")
                    && (args[9].equals("--fake") || args[9].equals("--authorize-live"))) {
                boolean fake = args[9].equals("--fake");
                ProviderTransport transport = fake ? JevUsgsSmoke.fakeTransport() : new ProviderTransport.Https(30);
                try (transport) {
                    out.println(Json.encode(JevUsgsSmoke.run(Path.of(args[1]), Path.of(args[2]), Path.of(args[3]),
                        Path.of(args[4]), args[5], args[6], Path.of(args[7]), args[8], transport, fake)));
                }
                return 0;
            }
            if (args.length == 3 && args[0].equals("jev-recovery-smoke") && args[2].equals("--fake")) {
                String fp = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
                String digest = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
                try (var journal = JevRecoverableAttempt.open(Path.of(args[1]).toAbsolutePath().normalize())) {
                    journal.reserve(new JevRecoverableAttempt.Intent("fake-attempt", "2026-12-20T12:00:00Z", fp, "conjecture-lens", "jev-1.14", digest, "corr-fake"));
                    journal.response("fake-attempt", new JevRecoverableAttempt.ProviderMeta("dec_fake", 200, null, "2026-12-20T12:00:01Z"));
                    journal.settle("fake-attempt", new JevRecoverableAttempt.Lookup("dec_fake", "corr-fake", 200, null, true, 414, 0, "2026-12-20T12:00:01Z"));
                    out.println(Json.encode(journal.report()));
                }
                return 0;
            }
            if (args.length == 5 && args[0].equals("jev-bounded-fake-eval") && args[4].equals("--fake")) {
                out.println(Json.encode(JevOfflineEvaluation.run(Path.of(args[1]), Path.of(args[2]), Path.of(args[3]))));
                return 0;
            }
            if (args.length == 4 && args[0].equals("jev-canary") && args[3].equals("--fake")) {
                out.println(Json.encode(JevCanary.runFake(Path.of(args[1]), Path.of(args[2]))));
                return 0;
            }
            if (args.length == 5 && args[0].equals("jev-scifact-pilot") && args[4].equals("--fake")) {
                out.println(Json.encode(JevSciFactPilot.runFake(Path.of(args[1]), Path.of(args[2]), Path.of(args[3]))));
                return 0;
            }
            if (args.length == 6 && args[0].equals("jev-scifact-pilot") && args[5].equals("--authorize-live")) {
                try (var transport = injectedTransport == null ? new ProviderTransport.Https(30) : injectedTransport) {
                    out.println(Json.encode(JevSciFactPilot.runLive(Path.of(args[1]), Path.of(args[2]), Path.of(args[3]), Path.of(args[4]), transport)));
                }
                return 0;
            }
            if (args.length == 6 && args[0].equals("jev-monitored-pilot") && args[5].equals("--fake")) {
                out.println(Json.encode(JevMonitoredPilot.runFake(Path.of(args[1]), Path.of(args[2]), Path.of(args[3]), Path.of(args[4]))));
                return 0;
            }
            if (args.length == 6 && args[0].equals("jev-monitored-pilot") && args[5].equals("--authorize-monitored")) {
                try (var transport = injectedTransport == null ? new ProviderTransport.Https(30) : injectedTransport) {
                    out.println(Json.encode(JevMonitoredPilot.runLive(Path.of(args[1]), Path.of(args[2]), Path.of(args[3]), Path.of(args[4]), transport)));
                }
                return 0;
            }
            if (args.length == 6 && args[0].equals("jev-holdout-pilot") && args[5].equals("--prepare")) {
                out.println(Json.encode(JevHoldoutPilot.prepare(Path.of(args[1]),Path.of(args[2]),Path.of(args[3]),Path.of(args[4]),false)));
                return 0;
            }
            if (args.length == 3 && args[0].equals("jev-holdout-pilot") && args[2].equals("--preflight")) {
                out.println(Json.encode(JevHoldoutPilot.preflight(Path.of(args[1]))));
                return 0;
            }
            if (args.length == 5 && args[0].equals("jev-holdout-pilot") && args[4].equals("--fake")) {
                out.println(Json.encode(JevHoldoutPilot.runFake(Path.of(args[1]),Path.of(args[2]),Path.of(args[3]))));
                return 0;
            }
            if (args.length == 5 && args[0].equals("jev-holdout-pilot") && args[4].equals("--authorize-holdout")) {
                out.println(Json.encode(JevHoldoutPilot.runLive(Path.of(args[1]),Path.of(args[2]),Path.of(args[3]),injectedTransport)));
                return 0;
            }
            if (args.length == 5 && args[0].equals("jev-remaining-pilot") && args[4].equals("--fake")) {
                out.println(Json.encode(JevRemainingPilot.runFake(Path.of(args[1]), Path.of(args[2]), Path.of(args[3]))));
                return 0;
            }
            if (args.length == 5 && args[0].equals("jev-remaining-pilot") && args[4].equals("--authorize-monitored")) {
                try (var transport = injectedTransport == null ? new ProviderTransport.Https(30) : injectedTransport) {
                    out.println(Json.encode(JevRemainingPilot.runLive(Path.of(args[1]), Path.of(args[2]), Path.of(args[3]), transport)));
                }
                return 0;
            }
            if (args.length == 6 && args[0].equals("jev-one-call-scope") && args[5].equals("--fake")) {
                var plan = new JevOneCallScope.Plan(Path.of(args[1]).toAbsolutePath().normalize(), Path.of(args[2]).toAbsolutePath().normalize(), args[3], args[4], 1, 1, 2, 1);
                try (var scope = JevOneCallScope.open(plan)) {
                    String id = scope.reserveBeforeDispatch();
                    // Deliberately local fake transport result; this command never opens a network transport.
                    scope.settle(id, 0, 0, false);
                    out.println(Json.encode(scope.report()));
                }
                return 0;
            }
            if (args.length == 5 && args[0].equals("jev-reconcile-uncharged")) {
                Path journal = Path.of(args[1]).toAbsolutePath().normalize();
                Path evidencePath = Path.of(args[4]).toAbsolutePath().normalize();
                LiveKeys.noSymlinks(journal); LiveKeys.noSymlinks(evidencePath);
                if (!Files.isRegularFile(evidencePath, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    || Files.size(evidencePath) > 20_000) throw new Failure(Failure.Code.INVALID_FIXTURE);
                var e = WireJson.parse(Files.readString(evidencePath));
                if (!e.keySet().equals(java.util.Set.of("reservationId", "requestReference", "accountKeySha256", "observedAt", "evidenceSha256", "statusCode", "providerCode", "charged")))
                    throw new Failure(Failure.Code.INVALID_FIXTURE);
                var evidence = new JevHoldReconciler.Evidence(str(e, "reservationId"), str(e, "requestReference"),
                    str(e, "accountKeySha256"), str(e, "observedAt"), str(e, "evidenceSha256"), count(e, "statusCode"), str(e, "providerCode"), e.get("charged").getAsBoolean());
                JevHoldReconciler.reconcile(journal, args[2], args[3], evidence);
                out.println(Json.encode(Fixtures.object("status", "reconciled_no_charge", "reservationId", evidence.reservationId(),
                    "providerStatus", 402, "providerCode", "insufficient_quota", "charged", false)));
                return 0;
            }
            if (args.length == 3 && args[0].equals("paired-offline")) {
                Path manifest = Path.of(args[1]).toAbsolutePath().normalize();
                Path fake = Path.of(args[2]).toAbsolutePath().normalize();
                LiveKeys.noSymlinks(manifest); LiveKeys.noSymlinks(fake);
                if (!Files.isRegularFile(manifest, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    || !Files.isDirectory(fake, java.nio.file.LinkOption.NOFOLLOW_LINKS)) throw new Failure(Failure.Code.IO_ERROR);
                out.println(Json.encode(PairedRunner.run(manifest, fake)));
                return 0;
            }
            if (args.length == 6 && args[0].equals("paired-mock-labels") && args[5].equals("--authorize-live")) {
                LiveConfig config = LiveConfig.read(Path.of(args[1]));
                var today = java.time.LocalDate.now(java.time.ZoneOffset.UTC); config.requireReady(today);
                CarryForwardBudget.Plan plan = CarryForwardBudget.readPlan(Path.of(args[2]));
                CarryForwardBudget.Snapshot prior = plan.rootJournal() != null
                    ? AccountingChain.verifyTree(plan.rootJournal(), plan.rootFingerprint(), plan.ceilingUsd())
                    : plan.nestedJournal2() != null
                    ? AccountingChain.verifyRecursive(plan.priorJournals().get(0), plan.fingerprints().get(0), plan.priorJournals().get(1), plan.fingerprints().get(1), plan.nestedJournal(), plan.nestedFingerprint(), plan.nestedJournal2(), plan.nestedFingerprint2(), plan.ceilingUsd())
                    : plan.nestedJournal() == null
                    ? CarryForwardBudget.verifyPrior(plan.priorJournals(), plan.fingerprints(), plan.ceilingUsd())
                    : AccountingChain.verifyNested(plan.priorJournals().get(0), plan.fingerprints().get(0), plan.priorJournals().get(1), plan.fingerprints().get(1), plan.nestedJournal(), plan.nestedFingerprint(), plan.ceilingUsd());
                var cases = PairedLiveRunner.readCases(Path.of(args[3]));
                var labels = PairedLiveRunner.readMockLabels(Path.of(args[4]), cases);
                LiveKeys keys = LiveKeys.readNanoOnly(config);
                try (var ledger = CarryForwardBudget.open(plan.scopeLedger(), prior, plan.allowanceUsd(), plan.maxNewCalls());
                     var transport = injectedTransport == null ? new ProviderTransport.Https(config.integer("timeoutSeconds")) : injectedTransport) {
                    out.println(Json.encode(PairedLiveRunner.runMockLabels(cases, config, keys, transport, ledger, labels, today)));
                }
                return 0;
            }
            if (args.length == 2 && args[0].equals("triage-baseline")) {
                out.println(Json.encode(ClaimTriage.report(ClaimTriage.load(Path.of(args[1]).toAbsolutePath().normalize()))));
                return 0;
            }
            if (args.length == 2 && args[0].equals("triage-experimental")) {
                out.println(Json.encode(ClaimTriageExperimental.report(ClaimTriage.load(Path.of(args[1]).toAbsolutePath().normalize()))));
                return 0;
            }
            if (args.length == 4 && args[0].equals("blinded-audit")) {
                out.println(Json.encode(BlindedAudit.run(Path.of(args[1]), Path.of(args[2]), Path.of(args[3]))));
                return 0;
            }
            if (args.length == 4 && args[0].equals("citation-audit")) {
                Path sourcePath = Path.of(args[1]).toAbsolutePath().normalize();
                Path responsePath = Path.of(args[3]).toAbsolutePath().normalize();
                LiveKeys.noSymlinks(sourcePath); LiveKeys.noSymlinks(responsePath);
                if (!Files.isRegularFile(sourcePath, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    || !Files.isRegularFile(responsePath, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    || Files.size(sourcePath) > 200_000 || Files.size(responsePath) > 200_000)
                    throw new Failure(Failure.Code.INVALID_FIXTURE);
                String source = Files.readString(sourcePath), response = Files.readString(responsePath);
                out.println(Json.encode(CitationGrounding.audit(source, args[2], response)));
                return 0;
            }
            if (args.length >= 2 && args.length <= 4 && args[0].equals("review-pilot-resume")) {
                int port = args.length >= 3 ? Integer.parseInt(args[2]) : 0;
                long duration = args.length == 4 ? Long.parseLong(args[3]) : 0;
                try (var screen = PilotReviewScreen.resume(Path.of(args[1]), port)) {
                    screen.start();
                    out.println(screen.url());
                    out.flush();
                    try { if (duration > 0) Thread.sleep(duration); else Thread.currentThread().join(); }
                    catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
                }
                return 0;
            }
            if (args.length >= 2 && args.length <= 4 && args[0].equals("review-pilot")) {
                int port = args.length >= 3 ? Integer.parseInt(args[2]) : 0;
                long duration = args.length == 4 ? Long.parseLong(args[3]) : 0;
                try (var screen = PilotReviewScreen.open(Path.of(args[1]), port)) {
                    screen.start();
                    out.println(screen.url());
                    out.flush();
                    try { if (duration > 0) Thread.sleep(duration); else Thread.currentThread().join(); }
                    catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
                }
                return 0;
            }
            if (args.length >= 4 && args.length <= 6 && args[0].equals("review-screen")) {
                int port = args.length >= 5 ? Integer.parseInt(args[4]) : 0;
                long duration = args.length == 6 ? Long.parseLong(args[5]) : 0;
                try (var screen = ReviewScreen.open(Path.of(args[1]), Path.of(args[2]), Path.of(args[3]), port)) {
                    screen.start();
                    out.println(screen.url());
                    out.flush();
                    try {
                        if (duration > 0) Thread.sleep(duration);
                        else Thread.currentThread().join();
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                    }
                }
                return 0;
            }
            if (args.length == 2 && args[0].equals("live-check")) {
                out.println(Json.encode(LiveConfig.read(Path.of(args[1])).check(java.time.LocalDate.now(java.time.ZoneOffset.UTC))));
                return 0;
            }
            if (args.length == 2 && args[0].equals("live-usage")) {
                LiveConfig config = LiveConfig.read(Path.of(args[1]));
                config.requireAccounting();
                try (var ledger = LiveLedger.open(Path.of(config.get("ledgerDirectory")), config)) {
                    out.println(Json.encode(ledger.report()));
                }
                return 0;
            }
            if (args.length == 5 && (args[0].equals("live") || args[0].equals("live-nano")) && args[4].equals("--authorize-live")) {
                LiveConfig config = LiveConfig.read(Path.of(args[1]));
                var today = java.time.LocalDate.now(java.time.ZoneOffset.UTC);
                config.requireReady(today);
                var fixture = LivePipeline.fixture(args[2], args[3]);
                LiveKeys keys = LiveKeys.read(config);
                try (var ledger = LiveLedger.open(Path.of(config.get("ledgerDirectory")), config)) {
                    boolean nanoOnly = args[0].equals("live-nano");
                    if (nanoOnly) ledger.ensureNanoRoom(); else ledger.ensureRouteRoom();
                    try (var transport = injectedTransport == null ? new ProviderTransport.Https(config.integer("timeoutSeconds")) : injectedTransport) {
                        var pipeline = new LivePipeline(config, keys, transport, ledger);
                        out.println(Json.encode(nanoOnly ? pipeline.runNanoOnly(fixture, args[3], today)
                            : pipeline.run(fixture, args[3], today)));
                    }
                }
                return 0;
            }
            if (args.length == 5 && args[0].equals("live-source-nano") && args[4].equals("--authorize-live")) {
                LiveConfig config = LiveConfig.read(Path.of(args[1]));
                var today = java.time.LocalDate.now(java.time.ZoneOffset.UTC);
                config.requireReady(today);
                Path sourcePath = Path.of(args[2]).toAbsolutePath().normalize();
                LiveKeys.noSymlinks(sourcePath);
                if (!Files.isRegularFile(sourcePath) || Files.size(sourcePath) > 200_000) throw new Failure(Failure.Code.INVALID_FIXTURE);
                String source = Files.readString(sourcePath);
                String sourceHash = Fixtures.hash(source.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                LiveKeys keys = LiveKeys.read(config);
                try (var ledger = LiveLedger.open(Path.of(config.get("ledgerDirectory")), config)) {
                    try (var transport = injectedTransport == null ? new ProviderTransport.Https(config.integer("timeoutSeconds")) : injectedTransport) {
                        var pipeline = new LivePipeline(config, keys, transport, ledger);
                        out.println(Json.encode(pipeline.runNanoSource(source, sourcePath.getFileName().toString(), args[3], sourceHash, today)));
                    }
                }
                return 0;
            }
            if (args.length == 6 && args[0].equals("live-source-nano-carry") && args[5].equals("--authorize-live")) {
                LiveConfig config = LiveConfig.read(Path.of(args[1]));
                var today = java.time.LocalDate.now(java.time.ZoneOffset.UTC);
                config.requireReady(today);
                CarryForwardBudget.Plan plan = CarryForwardBudget.readPlan(Path.of(args[2]));
                CarryForwardBudget.Snapshot prior = CarryForwardBudget.verifyPrior(plan.priorJournals(), plan.fingerprints(), plan.ceilingUsd());
                Path sourcePath = Path.of(args[3]).toAbsolutePath().normalize();
                LiveKeys.noSymlinks(sourcePath);
                if (!Files.isRegularFile(sourcePath) || Files.size(sourcePath) > 200_000) throw new Failure(Failure.Code.INVALID_FIXTURE);
                String source = Files.readString(sourcePath);
                String sourceHash = Fixtures.hash(source.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                LiveKeys keys = LiveKeys.read(config);
                try (var ledger = CarryForwardBudget.open(plan.scopeLedger(), prior, plan.allowanceUsd(), plan.maxNewCalls());
                     var transport = injectedTransport == null ? new ProviderTransport.Https(config.integer("timeoutSeconds")) : injectedTransport) {
                    var pipeline = new LivePipeline(config, keys, transport, ledger);
                    out.println(Json.encode(pipeline.runNanoSource(source, sourcePath.getFileName().toString(), args[4], sourceHash, today)));
                }
                return 0;
            }
            if (args.length == 4 && args[0].equals("estimate")) {
                out.println(Json.encode(Estimate.report(Config.read(Path.of(args[1])), Config.read(Path.of(args[2])),
                    Scenario.read(Path.of(args[3])))));
                return 0;
            }
            if (args.length == 5 && args[0].equals("stage")) {
                Config nano = Config.read(Path.of(args[1]));
                Config jev = Config.read(Path.of(args[2]));
                Scenario scenario = Scenario.read(Path.of(args[3]));
                MockKeys keys = MockKeys.read(Path.of(args[4]));
                String id = UUID.randomUUID().toString();
                var artifact = Staging.run(nano, jev, scenario, keys, Fixtures.load(), id, Instant.now().toString());
                writeArtifact(id, Json.encode(artifact) + "\n");
                out.println(Json.encode(object("schemaVersion", 1, "status", "simulated-offline",
                    "manifest", "runs/" + id + ".json", "mockCalls", 15, "actualCalls", 0)));
                return 0;
            }
            if (args.length != 2 || !args[0].equals("plan")) throw new Failure(Failure.Code.USAGE);
            Config config = Config.read(Path.of(args[1]));
            var fixtures = Fixtures.load();
            String id = UUID.randomUUID().toString();
            String manifest = Json.encode(Planner.plan(config, fixtures, id, Instant.now().toString())) + "\n";
            writeArtifact(id, manifest);
            out.println(Json.encode(object("schemaVersion", 1, "status", "planned-offline",
                "manifest", "runs/" + id + ".json", "requestCount", 10, "actualCalls", 0)));
            return 0;
        } catch (Failure e) { return error(err, e.code); }
        catch (IOException e) { return error(err, Failure.Code.IO_ERROR); }
        catch (RuntimeException e) { return error(err, Failure.Code.INTERNAL_ERROR); }
    }
    private static void writeArtifact(String id, String content) throws IOException {
        Path runs = Path.of("runs");
        if (Files.isSymbolicLink(runs)) throw new Failure(Failure.Code.IO_ERROR);
        Files.createDirectories(runs);
        Files.writeString(runs.resolve(id + ".json"), content, StandardOpenOption.CREATE_NEW);
    }
    private static int error(PrintStream err, Failure.Code code) {
        err.println(Json.encode(object("schemaVersion", 1, "status", "failed", "code", code.name())));
        return 2;
    }
}
