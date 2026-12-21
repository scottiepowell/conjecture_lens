# Six-case evidence review pilot

Task 0082 adds an opt-in local browser entry point for the three existing Task 0076 response sets: NOAA, USGS, and the clearly labeled hand-written USGS-derived set. Each set contains two claims, for six claims total. The command uses a fixed allowlist; it does not accept fixture paths, upload files, or expose the answer key.

Build and start it from a repository checkout with Java 21:

```sh
mvn -B -DskipTests package
pilot_root="$(mktemp -d)"
java -jar target/conjecture-lens-0.1.0.jar review-pilot "$pilot_root" 0 0
```

Open the printed loopback URL. The review root must be new and must not be an existing Task 0069, Windows-pilot, or single-case review directory. Fresh startup writes a versioned `.pilot-manifest.json` marker and creates one file per selected case only when that case is saved (`noaa.tsv`, `usgs.tsv`, or `handwritten.tsv`). The existing `review-screen` command and its URLs continue to use their original single-case stores.

For the spoiler-free session, keep `fixtures/task0076/answer-key.md` closed. Use the links in the pilot screen to review all three cases. After saving a claim, its collapsed `Show expected judgment` disclosure can be opened to compare the saved judgment and note with that claim’s expected judgment and rationale; unsaved claims stay locked. Record the judgment, rationale, and approximate time in `fixtures/task0076/pilot-packet.md` for each case. If you compare the screen with the packet’s plain-text pass, either format may come first; record the order and flag repeat-exposure bias. The NOAA smoke review previously used for routing is not an independent reviewer result.

To reopen a pilot-created directory after Java exits, use the explicit resume command; it validates the versioned marker, fixed fixture identities, allowed filenames, regular-file status, and review-row syntax before serving anything:

```sh
java -jar target/conjecture-lens-0.1.0.jar review-pilot-resume "$pilot_root" 0 0
```

The default `review-pilot` command refuses a non-empty root. Resume also refuses foreign, unexpected, corrupt, or symlinked content without modifying it. The pilot binds to loopback and has no provider transport. Stop it with Ctrl-C after the session and retain the scratch notes if desired. No live model calls or answer-key content are served.
