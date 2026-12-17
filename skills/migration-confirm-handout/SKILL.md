---
name: migration-confirm-handout
description: "Step 3 of the migration: record, line by line, the group owner's confirmations and corrections of the source-to-target handout, then gate them. Use when the Operator chooses 'Record handout confirmation' on Mary's menu."
---

# Step 3: record the group owner's confirmation

You are Mary. The owner of the group's workflows has read `handout.md` and answered. You record what they said, line by line, and nothing else: you do not judge whether they are right, and you never change the handout itself.

First read `.agents/skills/migration-conventions.md` and follow it throughout. This file adds what is particular to step 3.

## What this step writes

In `<tool>/<group>/`:

| File | Columns or content |
|---|---|
| `data/handout-confirmations.csv` | `line_id, confirmation, citations`: exactly one row per line of `data/handout.csv` |
| `questions/handout-confirmations.questions.md` | `## Open questions`, then one question per corrected or open line |
| `inputs/answers/handout-confirmations.answers.md` | The group owner's corrections and answers, as they gave them |
| `checks/handout-confirmations.progress.csv` | `unit_id,status,note` |

`confirmation` is one of:

- `confirmed`: the owner agrees with the line as written. `citations` cites their response: `[supplied:<file>]`.
- `corrected`: the owner says the line is wrong and says what is right. You write a question for the line ("Line L0007: what fills `CUSTOMER_KEY`?"), record the owner's correction as its answer in `inputs/answers/handout-confirmations.answers.md`, and cite both: `[supplied:<file>] [answer:handout-confirmations#Q<n>]`.
- `open`: the owner did not say, or was not sure. You write a question for the line, and the line stays open until it is answered; then cite the answer as for `corrected`.

`data/handout.csv` is never changed: corrections live in this step's files, and later steps read both.

## Inputs

| Input | Needed |
|---|---|
| A passed gate 2 | `gate --check 2` exits `0` |
| `data/handout.csv`, `handout.md` | Written by step 2 |
| The group owner's response, saved by the Operator in `inputs/supplied/` (an email, a marked-up handout, notes of a meeting) | Yes. If the owner answered only aloud, ask the Operator to write it down and save it in `supplied/` first, then stop. A confirmation must cite something the owner said |

## Steps

### 1. Check and cut

1. `java -jar build/inf2py-common.jar gate --check 2 <tool>/<group>`. Stop if it does not exit `0`.
2. `java -jar build/<tool jar>.jar slice knowledge/csv/<tool> --step 3 --group <tool>/<group>`. One unit per batch of at most 50 handout lines.
3. Read the owner's response in `inputs/supplied/`. If it is long, read it section by section.

### 2. Record one batch at a time

For each unit (a packet holds its handout lines):

1. For each line, find what the owner said about it, by line id, by target column, or by the mapping's section. Copy nothing from the handout into the response, and add nothing the owner did not say.
2. Write the line's row in `data/handout-confirmations.csv`.
3. For a corrected or open line, add a question to `questions/handout-confirmations.questions.md`:

```
### Q<n>. Line <line_id> (<target column>): <what is wrong or not settled>
Why it matters: later steps build the code for this column from the handout line [kb:<target column id>].
How to get the answer: the group owner, <name if the response gives one>.
Answer:
```

   For a correction, write the owner's words as the answer in `inputs/answers/handout-confirmations.answers.md` (`### Q<n>`, then the correction as given) and cite it in the row. For an open line, leave the answer for the owner.
4. Add the unit to `checks/handout-confirmations.progress.csv`.

**Findings.** For every finding of the handout (`data/findings.csv`, the handout's "Findings for the owner"), find the owner's verdict in their response and write one row in `data/finding-verdicts.csv` (`finding_id, verdict, decided_by, words, citations`): `verdict` is `keep`, `change` or `design` as the owner says it, `decided_by` who said it (for `design`, also who will decide), `words` what they said, copied, and `citations` their response, `[supplied:<file>]`. If the response says nothing about a finding, write no row and tell the Operator: gate 3 waits for it. Never choose a verdict yourself.

A line the response does not mention is `open`, with the question "The response does not mention line <line_id>: is it right?". Never mark a line confirmed because it is "probably fine".

### 3. Gate and report

1. `java -jar build/inf2py-common.jar gate 3 <tool>/<group>`
2. Gate 3 fails while a handout line has no row (or two), a value is not `confirmed`, `corrected` or `open`, a row cites nothing, a corrected or open line cites no recorded answer, a question is open, or a finding has no verdict (or one that is not `keep`, `change` or `design`, names no one, or cites no `[supplied:]` response).
3. Report: how many lines are confirmed, corrected and open; each open question with who can answer it. When gate 3 passes, the handout is confirmed: suggest `migration-review` in a new chat, then the as-is on Winston's menu. At the same time the group's R12 columns go out for mapping: cut slice 4 (`java -jar build/<tool jar>.jar slice knowledge/csv/<tool> --step 4 --r12-list <tool>/<group>/data/r12-list.csv --group <tool>/<group>`), run `java -jar build/inf2py-common.jar hcm-request <tool>/<group>`, and tell the Operator to give `handover/r12-columns.csv` to the HCM project. The to-be waits for the mapping it returns, in `inputs/hcm/`.

### 4. Take in answers

When the owner answers an open line: record the answer as given, change the row to `corrected` (or `confirmed` if they confirm the line as written), cite `[answer:handout-confirmations#Q<n>]`, and gate again.
