# Local evidence review screen

Task 0066 adds a loopback-only browser screen for reviewing one saved answer at a time. It reads an approved labeled JSON fixture and a saved answer text file; it does not upload files, make network requests, or call Nano/Jev. The server binds to `127.0.0.1` and escapes all displayed text.

Build and run it with Java 21:

```sh
mvn clean verify
java -jar target/conjecture-lens-0.1.0.jar review-screen \
  fixtures/task0049/sources/01-noaa-outlook/labeled.json \
  /path/to/saved-noaa-answer.txt \
  /path/to/local-review.tsv
```

The optional fourth argument is a port (`0` chooses an ephemeral port); a fifth duration in milliseconds is useful for a smoke test. Open the printed `http://127.0.0.1:PORT/` URL. Each claim shows its attached IDs and exact source text when the ID is known. Missing and unknown IDs are marked unresolved. Citation attachment validity is shown separately from semantic evidence support, which remains `unverified` until a reviewer assesses it.

Choose `fully-supported`, `partly-supported`, or `unsupported`, add an optional note, and save. The local TSV store keys records by a SHA-256 answer identifier and `claim-N`; re-opening the same source and answer reloads the judgments. `unreviewed` is distinct from every judgment option. Reviewer notes stay in this local store and never enter provider payloads.
