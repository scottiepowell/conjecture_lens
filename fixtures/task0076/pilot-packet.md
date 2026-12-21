# Task 0076 reviewer packet

This is an offline pilot, not a benchmark. It compares the evidence-review screen with reading the same claim and cited passage in plain text. Use a fresh review file. Do not open the answer key until all judgments are recorded.

## Cases

The source passages are the existing Task 0049 NOAA and USGS fixtures. The quoted text below is copied byte-for-byte from those fixtures. The hand-written case is clearly marked and uses the USGS source text unchanged; only its claim is new.

1. **NOAA / claim 1** — `noaa.txt`, citation `[p1]`.
2. **NOAA / claim 2** — `noaa.txt`, citation `[p2]`.
3. **USGS / claim 1** — `usgs.txt`, citation `[p1]`.
4. **USGS / claim 2** — `usgs.txt`, citation `[p2]`.
5. **Hand-written USGS-derived / claim 1** — `handwritten.txt`, citation `[p2]`.
6. **Hand-written USGS-derived / claim 2** — `handwritten.txt`, citation `[p1]`.

For each case, mark Fully supported, Partially supported, or Not supported. Record the exact claim that goes beyond the cited excerpt, if any. Record approximate time spent. Keep the screen and plain-text passes comparable: use the same claim order and evidence text, and do not consult the answer key during either pass.

## Ten-minute walkthrough

1. Create a new temporary review directory and start the packaged review screen with one response file and its matching source file. Confirm the selected claims and evidence IDs render.
2. Spend about five minutes reviewing the six claims in the screen. Open Details only when needed to verify the full Review ID, then save a judgment and a short rationale for each claim. Record the start/end time and any claim where the evidence view made the missing qualification easier or harder to notice.
3. Stop the app. Spend about five minutes reading the same six claims and cited passages in this packet as plain text, using the same order and judgment choices. If practical, alternate which format is first on a second run; record which order was used.
4. Compare the recorded judgments, reasons, and approximate times. Do not infer that either format is faster from one session; report only what the reviewer actually observed.

Suggested commands (Java 21):

```bash
mvn -B -DskipTests package
review_dir="$(mktemp -d)"
java -jar target/conjecture-lens-0.1.0.jar review-screen \
  fixtures/task0049/sources/01-noaa-outlook/labeled.json \
  fixtures/task0076/pilot-responses/noaa.txt "$review_dir/noaa.tsv" 8087 600000
# Open http://127.0.0.1:8087/ in a browser, then repeat with usgs.txt/usgs source
# and with handwritten.txt/usgs source, each time using a new file under $review_dir.
```

Use a different available port if 8087 is occupied. The review directory must be new and must not be an existing Task 0069 or Windows-pilot directory. Delete the temporary directory after the session if it contains only the pilot notes.

## Reviewer record (fill in during the session)

| Case | First format (screen/plain text) | Judgment | Why | Approx. time |
|---|---|---|---|---|
| NOAA 1 |  |  |  |  |
| NOAA 2 |  |  |  |  |
| USGS 1 |  |  |  |  |
| USGS 2 |  |  |  |  |
| Hand-written 1 |  |  |  |  |
| Hand-written 2 |  |  |  |  |
