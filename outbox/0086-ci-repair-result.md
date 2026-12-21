# Task 0086 result

Status: in progress

The hosted Windows failure was caused by the test treating the public status
sentence mentioning the answer-key file as if it were answer-key content. The
minimal fix removes that filename from the status text; the actual expected
judgment remains server-side and still unlocks only after the claim is saved.

Validation and hosted run details will be recorded after the pushed repair is
checked by CI.
