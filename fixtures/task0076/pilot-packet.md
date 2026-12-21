# Task 0076 reviewer packet

This is an offline pilot, not a benchmark. It compares the evidence-review screen with reading the same claim and cited passage in plain text. Use a fresh review file. Do not open the answer key until all judgments are recorded. The hand-written cases are marked only to identify their provenance; this packet does not disclose expected judgments.

## Cases and exact plain-text evidence

The NOAA and USGS excerpts below are copied byte-for-byte from the existing Task 0049 labeled fixtures. Citation IDs are unchanged. The two hand-written cases add only new claims; their cited USGS text remains unchanged.

### 1. NOAA 1

Response file: `noaa.txt`  
Claim: NOAA's January 2027 outlook uses dynamical models, El Nino teleconnections, decadal trends, the MJO, and local SST and sea-ice anomalies [p1].

Cited evidence `p1`:

> The January 2027 Monthly Temperature and Precipitation Outlooks are primarily based on dynamical models, El Nino teleconnections, decadal trends, the Madden-Julian Oscillation (MJO), and local sea surface temperature (SST) and sea ice anomalies. El Nino conditions are currently present, with above-average equatorial SSTs across the east-central and eastern Pacific Ocean and weekly Nino3.4 departures reaching 2.5 degrees Celsius (C) above-average. Although an eastward-propagating MJO signal circumnavigated the globe over the past month, Realtime Multivariate MJO (RMM) index forecasts indicate a weakening signal with high uncertainty over the next few weeks. While statistical guidance indicates the possibility of minor lagged MJO impacts on temperature for some regions, El Nino is expected to be the dominant influence on January temperature and precipitation. More locally, anomalously warm SSTs have persisted along the immediate West Coast of the Contiguous United States (CONUS) from November into December, accompanied by above-average SSTs in the Gulf and along the East Coast. Around Alaska, SST anomalies are mixed, while northern sea ice is present along the coast but remains below average in extent. These local influences also influence the Outlook where appropriate.

### 2. NOAA 2

Response file: `noaa.txt`  
Claim: Dynamical and statistical guidance, including MLR, are combined in the forecast [p2].

Cited evidence `p2`:

> Dynamical guidance incorporates individual models and multi-model ensembles (MMEs) from the North American Multi-Model Ensemble (NMME) and the Copernicus Climate Service (C3S), and includes probability anomaly correlation (PAC) calibrated forecasts from both MMEs. Statistical guidance includes an experimental monthly multiple linear regression (MLR) tool which estimates the combined influences of the El Nino-Southern Oscillation (ENSO), the MJO, and decadal trends on temperature and precipitation over the U.S. A consolidated forecast that blends influence from SSTs, decadal trends, and calibrated NMME guidance is considered. Finally, for early-to-mid January, a blend incorporating the weeks 3-4 forecasts from the Climate Forecast System version 2 (CFSv2), the Global Ensemble Forecast System version 12 (GEFSv12), the European Centre for Medium-Range Weather Forecasts (ECMWF), and the weeks 3-4 MLR tool is also utilized.

### 3. USGS 1

Response file: `usgs.txt`  
Claim: Magnitude measures earthquake size at its source and does not depend on where it is measured [p1].

Cited evidence `p1`:

> Magnitude scales, like the moment magnitude, measure the size of the earthquake at its source. An earthquake has one magnitude. The magnitude does not depend on where the measurement is made. Often, several slightly different magnitudes are reported for an earthquake. This happens because the relation between the seismic measurements and the magnitude is complex and different procedures will often give slightly different magnitudes for the same earthquake.

### 4. USGS 2

Response file: `usgs.txt`  
Claim: Intensity measures shaking at a location and varies across the area [p2].

Cited evidence `p2`:

> Intensity scales, like the Modified Mercalli Scale and the Rossi-Forel scale, measure the amount of shaking at a particular location. An earthquake causes many different intensities of shaking in the area of the epicenter where it occurs. So the intensity of an earthquake will vary depending on where you are. Sometimes earthquakes are referred to by the maximum intensity they produce.

### 5. Hand-written USGS-derived 1

Response file: `handwritten.txt`  
Claim: The Modified Mercalli Scale measures shaking at a location and is used throughout the United States [p2].

Cited evidence `p2`:

> Intensity scales, like the Modified Mercalli Scale and the Rossi-Forel scale, measure the amount of shaking at a particular location. An earthquake causes many different intensities of shaking in the area of the epicenter where it occurs. So the intensity of an earthquake will vary depending on where you are. Sometimes earthquakes are referred to by the maximum intensity they produce.

### 6. Hand-written USGS-derived 2

Response file: `handwritten.txt`  
Claim: Magnitude is measured in kilometers and is identical at every station [p1].

Cited evidence `p1`:

> Magnitude scales, like the moment magnitude, measure the size of the earthquake at its source. An earthquake has one magnitude. The magnitude does not depend on where the measurement is made. Often, several slightly different magnitudes are reported for an earthquake. This happens because the relation between the seismic measurements and the magnitude is complex and different procedures will often give slightly different magnitudes for the same earthquake.

## Ten-minute walkthrough

Use one order for the screen and plain-text passes, or alternate which format comes first if you can run a second comparable pass. Record the order. If the same reviewer sees both formats, flag repeat-exposure bias and do not treat the second judgment as independent. Do not consult `fixtures/task0076/answer-key.md` until both passes are complete.

1. Use a fresh temporary review directory. Start the packaged screen with each response and matching source. Confirm the six selected claims and evidence IDs render.
2. Spend about five minutes on the screen pass. Open Details only when needed to verify the full Review ID. Save a judgment and short rationale for every claim. Record approximate time per claim or total time.
3. Stop the app. Read the exact claim/evidence pairs above as plain text for about five minutes, using the same cases and order. Record the same judgment and rationale fields.
4. Compare observed judgments, reasons, and times. Report what the reviewer observed; do not infer that either format is faster or more accurate from one session.

## Copy-ready commands

Run these from the repository root with Java 21. Each command uses a separate fresh store and loopback port. Stop the process after the pass; never reuse an existing Task 0069 or Windows-pilot store.

```bash
./.tools/apache-maven-3.9.9/bin/mvn -B -DskipTests package
review_root="$(mktemp -d)"
java -jar target/conjecture-lens-0.1.0.jar review-screen \
  fixtures/task0049/sources/01-noaa-outlook/labeled.json \
  fixtures/task0076/pilot-responses/noaa.txt "$review_root/noaa.tsv" 8087 600000
```

```bash
review_root="$(mktemp -d)"
java -jar target/conjecture-lens-0.1.0.jar review-screen \
  fixtures/task0049/sources/02-usgs-magnitude/labeled.json \
  fixtures/task0076/pilot-responses/usgs.txt "$review_root/usgs.tsv" 8088 600000
```

```bash
review_root="$(mktemp -d)"
java -jar target/conjecture-lens-0.1.0.jar review-screen \
  fixtures/task0049/sources/02-usgs-magnitude/labeled.json \
  fixtures/task0076/pilot-responses/handwritten.txt "$review_root/handwritten.tsv" 8089 600000
```

Use another available port if needed. The server listens on loopback only.

## Reviewer record

Fill both tables during the session; leave no field blank unless the reviewer could not assess it.

### Screen pass

| Case | Judgment | Rationale | Approx. time |
|---|---|---|---|
| NOAA 1 |  |  |  |
| NOAA 2 |  |  |  |
| USGS 1 |  |  |  |
| USGS 2 |  |  |  |
| Hand-written 1 |  |  |  |
| Hand-written 2 |  |  |  |

### Plain-text pass

| Case | Judgment | Rationale | Approx. time |
|---|---|---|---|
| NOAA 1 |  |  |  |
| NOAA 2 |  |  |  |
| USGS 1 |  |  |  |
| USGS 2 |  |  |  |
| Hand-written 1 |  |  |  |
| Hand-written 2 |  |  |  |

Format order used: __________  Second-pass repeat-exposure bias noted: __________

## Private remote-review option (docs only)

The safest travel workflow is a browser-only plain-text pass from the private repository, followed separately by the normal UI pass on Scott's local machine. Do not copy the answer key into the browser session. For UI access, the controller must remain bound to `127.0.0.1`; a reviewer may use a private SSH local forward over an already-authorized Tailscale network, for example `ssh -N -L 18087:127.0.0.1:8087 user@controller`, then open `http://127.0.0.1:18087/` on the travel device. This requires SSH access, a tailnet connection, an available client device with an SSH client, and the controller process already running for the review.

Use a new per-review scratch store on the controller, do not reuse an existing review file, and stop the controller process and SSH forwarding immediately after the session. Do not enable Tailscale Serve or Funnel, change ACLs, bind to a LAN/public address, start a persistent service, or expose the app. If the travel device lacks SSH or tailnet support, the missing decision is whether Scott wants a narrowly authorized tailnet-only browser path; Codex has not enabled one.
