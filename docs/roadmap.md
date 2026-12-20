# Conjecture Lens roadmap

Updated December 20, 2026. Review this after each milestone: mark what shipped, note what the evidence changed, and choose the next small milestone.

| Status | Milestone | Done when |
| --- | --- | --- |
| Done | Offline pilot and citation attachment | Saved public NOAA and USGS runs can be replayed. PR #24 fixed same-line citation groups, wrapped lines, and separate bullets. |
| In progress | Finish the citation parser | Task 63 clears the NOAA “U.S.” false flag without hiding real sentence boundaries or breaking prior replays. Review and merge the fix. |
| Next | Evidence review screen | A reviewer can open a saved answer, see each claim beside its cited excerpt, mark it fully supported, partly supported, or unsupported, and save the judgment. Flag missing citations separately. Start locally with the saved public cases; no new model calls. |
| Later | Measure whether labels help triage | Use saved reviewer judgments and held-out public examples to compare Nano alone with Nano plus labels. Measure evidence support and caveat retention separately from citation placement, then compare cost and latency. Mock labels are not evidence of a real provider's performance. |
| Later, if warranted | Try a labeler or a stronger model on difficult cases | Test Jev and Laya separately, or escalate uncertain claims only if evaluation shows a benefit. Live Jev stays off until its billing limit is verified and a run is approved. |

**Pilot boundary:** Use synthetic or approved, independently shareable nonclinical text. A correctly attached citation is not proof that an excerpt supports the claim.
