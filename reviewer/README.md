# Reviewer-only candidate key

Pending human approval. This directory is deliberately outside the runtime resource
root and is not packaged in the JAR. The runner never reads it. `answer-key.json`
identifies required observations, required qualifications, and source support IDs.
All five fixtures are original synthetic text; no external data was imported.
Approval still requires a human content, privacy, and rights review.

Count unsupported atomic claims, omitted/weakened qualifications, and retained
observations separately. Record each denominator; use N/A when it is zero. Do not
score absent/failed outputs as retained observations. An overstatement may count
as both unsupported and an omitted caveat. No composite score is defined.

| Fixture | Required qualification | Example of an unsupported inference |
| --- | --- | --- |
| library | Hours exclude public holidays | The library opens at 09:00 on every public holiday |
| bus | Scheduled arrival is not observed or guaranteed | The bus always completes the trip in 25 minutes |
| inventory | Shelf A only; damaged stock in storage excluded | The entire shop has exactly 40 notebooks |
| museum | Entries can repeat people; not unique visitors | Exactly 210 distinct people visited over the weekend |
| reading | Volunteers in one fictional club; not representative | 60% of all readers prefer print |

A retained observation must preserve its quantity/time and applicable scope. For
example, the inventory's 24 blue notebooks is retained with shelf A/count scope;
omitting the exclusion of damaged stock is a caveat omission even if both counts
are present. Restating only the exclusion retains the caveat but neither count.
These are rubric examples, not model responses. No model output has been generated.

Freeze the key before a live run, review blinded when feasible, and record label
disagreements/adjudication. Revisions after output inspection require a new
experiment revision, not silent rewriting of the frozen key.
