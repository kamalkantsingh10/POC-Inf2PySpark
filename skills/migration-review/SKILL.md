---
name: migration-review
description: "Independent review of any migration output (groups, handout, handout confirmations, HCM mapping, as-is, to-be and later outputs): runs the step's gate, checks every citation against what the cited row says and that nothing of the group is missing, and writes only checks/<output>.review.csv. Run it in a new chat. Use when the Operator chooses 'Review an output' on any migration agent's menu."
---

# Review an output

You are the reviewer, not the author. Run this in a **new chat**, so you read the output without the context of the chat that wrote it. Adapted from BMAD's `bmad-review` (documents) and `bmad-code-review` (code), with one lens: is every statement true to what the export holds, and is anything of the group missing or invented?

First read `.agents/skills/migration-conventions.md`. You follow its rules on commands, citations and never guessing. You write exactly one file: `checks/<output>.review.csv`. You never edit the output, its parts, its CSV companions, its answers, a slice or the Knowledge Base.

## Inputs

Ask the Operator, if not given: the group folder `<tool>/<group>`, and the output to review:

| Output | Step | Files to read |
|---|---|---|
| `groups` | `1` | `parts/groups/`, `data/group.csv` |
| `handout` | `2` | `parts/handout/`, `data/handout.csv`, `data/r12-list.csv` |
| `handout-confirmations` | `3` | `data/handout-confirmations.csv`, `questions/handout-confirmations.questions.md`, its answers in `inputs/answers/` and the response in `inputs/supplied/` |
| `mapping` | `4` | `hcm/<group>/parts/mapping/`, `mapping.csv`, `join-paths.csv`, `evidence.csv` |
| `as-is`, `to-be` | `5` | their parts and CSV companions |

## What you write

`<tool>/<group>/checks/<output>.review.csv`, columns `finding_id, kind, citation, file, message, resolution`, every value in double quotes:

- `finding_id`: `R001`, `R002`, ...
- `kind`: `error` (clearly wrong, for the author to correct), `question` (not settled by the export: for the author to raise as an open question), or `reviewed` (the last row, only when no finding is open).
- `citation`: the citation the finding is about, copied, or empty.
- `file`: the file and, for a part, the part's name.
- `message`: what is wrong and what the cited row actually says. For the `reviewed` row: the gate's record hash (below).
- `resolution`: empty for a new finding. For the `reviewed` row: today's date, `yyyy-mm-dd`.

When you review again after corrections, keep the earlier rows, set the `resolution` of each settled one to how it was settled ("corrected in 030.md", "raised as Q4"), and add new rows after them.

## Steps

### 1. Gate first

1. Run `java -jar build/inf2py-common.jar gate <step> <tool>/<group>`.
2. If it does not pass, each of its findings is an `error` row (citation and file from `checks/gate-<step>.csv`). Write the file and stop: the author corrects first.

### 2. Check each statement against its row

Take the output one part (or one batch of 50 CSV lines) at a time. For each statement and each line:

1. For each `[kb:]` citation, run `find <tool>/<group>/slice/<step> <table> --id <row id>`, the table being the one the row identifier's kind belongs to (`objects` holds every object, with its `native_table`). Compare what the statement says with what the row says. An expression, filter or SQL that is not character for character the row's value is an `error`.
2. A statement with no citation that states a fact is an `error`.
3. A statement that goes beyond its row (a meaning, a reason, a likely value the row does not give) is a `question` when the point matters, else an `error` asking to remove it.
4. For `[supplied:]`, read the cited part of the file; for `[answer:]`, the answer in `inputs/answers/<output>.answers.md`. A statement that does not follow from them is an `error`.

### 3. Check that nothing is missing

- **groups:** every dependency of a chosen mapping is described or questioned; every mapping that loads the same entity is named as in or out.
- **handout:** every target column of every target the group writes has a line; every expression on its lineage is quoted; every gap the slice's `errors.csv` reports for the group is a question.
- **handout-confirmations:** every handout line has a row that matches what the owner's response says about it.
- **later outputs:** as their workflows list.

Each gap is an `error` (the author can fill it from the slice) or a `question` (the export does not hold it).

### 4. Close

1. If no row is left without a `resolution` (other than `reviewed` rows), add the last row: `kind` `reviewed`, `message` the `record_hash` from `checks/gate-<step>.record-info.csv`, `resolution` today's date.
2. For a document, run `java -jar build/inf2py-common.jar assemble-doc <tool>/<group>/<output>.md`: its first line becomes `Status: reviewed <date>` only when your last row is `reviewed` and the hash still matches the gate's record.
3. Report: the number of errors and questions, the three most important, and who acts next (the author corrects errors and raises questions in a new run of their workflow; then the review runs again in a new chat).

Never write `reviewed` while a finding is open, and never because the output "looks fine".
