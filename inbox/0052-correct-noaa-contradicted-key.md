# Task 0052: correct NOAA contradicted scoring key

Date: 2026-12-20

On open PR #22 at head `676e80ea1aa1a7f92ef9df3273b4dd43e019e81e`, correct only the reviewer key: relabel the NOAA “MJO will strengthen” example as contradicted, because p1 states weakening with high uncertainty. Confirm NOAA and USGS keys use full, partial, and unsupported/contradicted consistently, preserving the USGS partial-support example and removed MMI ceiling.

Do not change sources, labels, provider payloads, production code, or configuration. Run Java 21 `mvn clean verify` and both packaged paired-offline replays; verify zero network/model calls, no reviewer-key leakage, and labels as the sole arm difference. Push only this focused update to PR #22, record the exact head and tests, and do not merge or make live calls.
