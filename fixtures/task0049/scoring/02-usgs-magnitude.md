# Reviewer-only scoring key: USGS magnitude and intensity

This file is never sent to a provider. It is frozen before any model run.

## Claims and support

- `p1`: Magnitude measures earthquake size at the source; one earthquake has one magnitude and location does not change that, although slightly different magnitudes may be reported because methods and measurements differ. Support: USGS p1.
- `p2`: Intensity measures shaking at a particular location, varies by location, and an earthquake produces many intensities. Support: USGS p2.
- `p3`: MMI is based on observable damage, can be subjective, and ranges to Intensity X (10). Support: USGS p3.

## Qualifiers and quantities

- Preserve “often,” “slightly different,” “because,” “at a particular location,” “will vary,” “can be subjective,” and the distinction between seismic records and observable damage.
- Preserve `I-V` as a small amount example and `X (10)` as the highest MMI value. Do not turn either into an earthquake magnitude.

## Plausible incorrect choices and counterexamples

- Incorrect: “Magnitude changes with where you measure it” or “an earthquake has many magnitudes.”
- Incorrect: “Intensity is an objective source measurement” or “MMI X means magnitude 10.”
- Incorrect: cite p1 alone for a claim about local shaking, or p2 alone for MMI subjectivity and the X (10) ceiling.
- Counterexample for partial support: “The USGS says Intensity X is the magnitude” has a valid-looking p3 citation but is semantically unsupported.
