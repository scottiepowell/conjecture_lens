# Task 0032: recoverable Jev dispatch metadata

Date: 2026-12-20

Implement and test offline recoverability for Jev reservations without resending. Persist non-secret attempt metadata and request digest before dispatch, capture safe provider response metadata, and provide only documented operator-assisted recovery through Jev activity/export records. Keep ambiguous holds unresolved and consume the attempt slot. Test disconnects, malformed responses, known no-charge rejection, verified charge, ambiguity, restart, and concurrency. Do not modify Task 0019, call providers, merge, or publish private artifacts.
