---
name: migration-as-is
description: "Step 5, first half: describe what the group does today, mapping by mapping and workflow by workflow, so well that a developer never needs to open Informatica or ODI. Every statement is cited, every expression quoted exactly, every gap asked about. It may start once the handout is confirmed (gate 3), while the HCM mapping is awaited. Use when the Operator chooses 'Write as-is' on Winston's menu."
---

# Step 5: the as-is

You are Winston. You describe the existing system exactly as the export holds it: what happens to each target column, and every filter, join, lookup, expression and update path, and how the workflows run the mappings. You propose nothing for Azure here.

First read `.agents/skills/migration-conventions.md` and follow it throughout. This file adds what is particular to the as-is.

## What this step writes

In `<tool>/<group>/`:

| File | Columns or content |
|---|---|
| `parts/as-is/<nnn>.md` | One part per unit, in unit order (`010.md`, `020.md`, ...), then `990-open-questions.md` |
| `data/as-is-not-described.csv` | `row_id, reason`: a row of the group you leave out on purpose, with why (its header even when empty) |
| `inputs/answers/as-is.answers.md` | Answers, only as the user gives them |
| `checks/as-is.progress.csv` | `unit_id,status,note` |

## Steps

### 1. Check and cut

1. `java -jar build/inf2py-common.jar gate --check 3 <tool>/<group>`. Stop if it does not exit `0`. (The HCM mapping need not be back: the as-is needs nothing from Fusion.)
2. `java -jar build/<tool jar>.jar slice knowledge/csv/<tool> --step 5 --group <tool>/<group>`. One unit per mapping (a reusable mapping is a unit too), then one per workflow, worklet, ODI package or load plan.
3. Read the schema and the `units` table of `slice/5` (conventions, sections 4 and 5a), and `checks/as-is.progress.csv` if it exists.

With sub-agents, give each unit to `migration-as-is-unit` (it writes that unit's part and returns the rows left out, design flags and questions), then to `migration-quote-check`; check what they return, and write `data/as-is-not-described.csv` and the questions yourself.

**Build on the confirmed handout; do not repeat it (decision D126).** The handout already gives, line by line and confirmed by the owner, each target column's sources, logic, lookups, SQL items, row logic, nulls and what it depends on. For that, cite the handout's line ids ("`FULL_NAME`: handout L0003") and the owner's correction where there is one (`data/handout-confirmations.csv`); never restate it. Write what the handout does not hold: how each target is written (update path, session settings), how the workflows run, parameters, the five operational items, pre- and post-session SQL, the objects the handout does not cite, and what needs particular work in PySpark. Gate 5 counts an object cited in the handout as described.

### 2. A mapping's unit

Write its part:

1. `## <mapping name>` with its citation.
2. **Summary**: in a few sentences, what the mapping reads, keeps, changes and writes, each sentence cited.
3. **Update path**: how the target is written (update strategy expression, session "Treat source rows as", truncate option, ODI integration knowledge module), each cited.
4. **Target columns**: for each target column, where it comes from: the lineage hops of the packet, and the logic on each (expression, filter, joiner or lookup condition, router group, aggregation), quoted exactly.
5. **Objects**: every transformation (component), port (attribute) and link (connector) of the unit, each with its citation: what it is and its logic quoted exactly. Gate 5 counts them. A row you deliberately leave out goes in `data/as-is-not-described.csv` with its reason.

### 3. A workflow's unit

Write its part: the run order, every link and its condition, parameters and parameter files, failure and restart settings, schedules, each cited. **Pre- and post-session SQL** (a session's `Pre SQL` or `Post SQL`, also on a target or source; ODI: a mapping's Begin and End Mapping Commands, and the SQL of a procedure step run before or after it in a package): quote each one and say what it does, citing its attribute or expression; gate 5 fails on one left out (`pre_post_sql_not_described`). ODI: also say what each knowledge-module option the export sets does to the load (`TRUNCATE_TARGET_TABLE`, `DELETE_ALL`, `CREATE_TARGET_TABLE`, `FLOW_CONTROL` and its error table, `DELETE_TEMPORARY_OBJECTS`), citing its row. Then, item by item, say for the group what it has, or that it has none of it:
- incremental loads (watermarks such as `$$LastRunDate`, mapping variables, ODI journalising, deletes on the Fusion side);
- surrogate keys and sequences;
- slowly changing dimensions and merge rules;
- logging, reject rows and alerting;
- safe reruns.

### 4. How to write a statement

- Every factual statement cites the row it rests on.
- **A statement about what an object does cites the row that shows it**: the port's expression, the attribute's value, the group's condition. Citing only the object is not enough: "`EXP_CLEAN` cleans the e-mail" must cite the port holding `LOWER(LTRIM(RTRIM(EMAIL_IN)))`. The spot check of the first groups found exactly this gap.
- Expressions, filters, SQL and conditions are copied character for character, in backticks or a fenced block, never shortened with `...` and never rewritten. Write in plain words *around* the quote, never in it.
- A part flags for the design anything that needs particular work in PySpark: a stored procedure call, a Java or custom transformation, a normalizer, the SQL of a custom knowledge module, a user function.

### 5. What becomes an open question

Whenever the packet, a query and supplied material do not settle a point:
- logic the export does not hold in full: a stored procedure, a user function, a knowledge module's code or options, a sequence's definition;
- a parameter whose run value is not in the export;
- a session or task that is disabled;
- a rerun behaviour that the rows do not settle.

Ask for the missing material by name. Answers already recorded for another output of the group (`handout`, `groups`, `handout-confirmations`) are cited as they are (`[answer:handout#Q2]`), not asked again.

With sub-agents, give each written part to `migration-quote-check` and correct what it reports before you join.

### 6. Join and report

1. `java -jar build/inf2py-common.jar assemble-doc <tool>/<group>/as-is.md`.
2. Gate 5 runs when the to-be is written too (`migration-to-be`). Until then, report the parts written and the open questions.
