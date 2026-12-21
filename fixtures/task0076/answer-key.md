# Task 0076 answer key (reviewer-only)

Do not show this file to a reviewer before both passes. It records the expected judgment and the exact evidence excerpt for every selected claim. Source text is unchanged from the Task 0049 labeled fixtures.

## NOAA source

Provenance: `fixtures/task0049/sources/01-noaa-outlook/labeled.json`; source IDs and hashes are unchanged.

### NOAA 1 — expected fully supported

Claim: `NOAA's January 2027 outlook uses dynamical models, El Nino teleconnections, decadal trends, the MJO, and local SST and sea-ice anomalies [p1].`

Exact cited excerpt (`p1`):

> The January 2027 Monthly Temperature and Precipitation Outlooks are primarily based on dynamical models, El Nino teleconnections, decadal trends, the Madden-Julian Oscillation (MJO), and local sea surface temperature (SST) and sea ice anomalies.

Rationale: The cited sentence names every listed influence. “Uses” is a slightly looser rendering of “primarily based on,” but no listed fact or caveat is lost for this pilot judgment.

### NOAA 2 — expected partially supported

Claim: `Dynamical and statistical guidance, including MLR, are combined in the forecast [p2].`

Exact cited excerpt (`p2`):

> Dynamical guidance incorporates individual models and multi-model ensembles (MMEs) from the North American Multi-Model Ensemble (NMME) and the Copernicus Climate Service (C3S), and includes probability anomaly correlation (PAC) calibrated forecasts from both MMEs. Statistical guidance includes an experimental monthly multiple linear regression (MLR) tool which estimates the combined influences of the El Nino-Southern Oscillation (ENSO), the MJO, and decadal trends on temperature and precipitation over the U.S. A consolidated forecast that blends influence from SSTs, decadal trends, and calibrated NMME guidance is considered. Finally, for early-to-mid January, a blend incorporating the weeks 3-4 forecasts from the Climate Forecast System version 2 (CFSv2), the Global Ensemble Forecast System version 12 (GEFSv12), the European Centre for Medium-Range Weather Forecasts (ECMWF), and the weeks 3-4 MLR tool is also utilized.

Missing caveat: The excerpt describes several guidance streams, a consolidated forecast, and a later blend. It does not state that all dynamical and statistical guidance is combined as one undifferentiated forecast. The experimental status and the specific timing of the final blend should remain visible.

## USGS source

Provenance: `fixtures/task0049/sources/02-usgs-magnitude/labeled.json`; source IDs and hashes are unchanged.

### USGS 1 — expected fully supported

Claim: `Magnitude measures earthquake size at its source and does not depend on where it is measured [p1].`

Exact cited excerpt (`p1`):

> Magnitude scales, like the moment magnitude, measure the size of the earthquake at its source. An earthquake has one magnitude. The magnitude does not depend on where the measurement is made.

Rationale: Both parts of the claim are stated directly.

### USGS 2 — expected fully supported

Claim: `Intensity measures shaking at a location and varies across the area [p2].`

Exact cited excerpt (`p2`):

> Intensity scales, like the Modified Mercalli Scale and the Rossi-Forel scale, measure the amount of shaking at a particular location. An earthquake causes many different intensities of shaking in the area of the epicenter where it occurs. So the intensity of an earthquake will vary depending on where you are.

Rationale: The excerpt states both the location-specific measurement and geographic variation.

## Clearly labeled hand-written USGS-derived examples

The source text remains the same USGS `p1`/`p2` text above. These claims are new pilot material, not quotations from the agency.

### Hand-written 1 — expected partially supported

Claim: `The Modified Mercalli Scale measures shaking at a location and is used throughout the United States [p2].`

Exact cited excerpt (`p2`): the USGS `p2` excerpt shown above.

Missing caveat: `p2` supports location-specific shaking, but it does not establish use throughout the United States. The U.S.-specific statement appears in `p3`, which is intentionally not cited by this claim.

### Hand-written 2 — expected not supported

Claim: `Magnitude is measured in kilometers and is identical at every station [p1].`

Exact cited excerpt (`p1`): the USGS `p1` excerpt shown above.

Missing facts: `p1` says magnitude is a source-size measure and does not depend on measurement location. It does not give kilometers as a unit and does not say every station reports an identical value; it explicitly notes that slightly different magnitudes are often reported because procedures differ.
