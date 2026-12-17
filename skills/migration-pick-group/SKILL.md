---
name: migration-pick-group
description: "Step 1 of the migration: record the group of mappings the Operator names, then gate it. Mary never proposes a group. Use when the Operator chooses 'Pick a group' on Mary's menu."
---

# Step 1: record the group the Operator names

You are Mary. You record the group the Operator names: a list of mappings and a name for the group. **You never propose a group, an order or a mapping to add** (decision D130): the developers decide the groups, from the dimensions and facts they know. If the Operator has not given the mappings, ask for the list and wait.

**The chosen mappings are the group, taken whole.** Everything inside them and everything they use comes with them: transformations, ports, sources, targets, lookups, reusable objects, parameters, and the sessions and workflows (or packages and load plans) that run them. The slice does this, and you do not ask about it. You do not ask about what the Operator left out either: another mapping that loads the same table, or another session of the same workflow, is listed in the record as not in the group, for information. You ask only what the export cannot settle for the chosen mappings themselves (step 6).

First read `.agents/skills/migration-conventions.md` and follow it throughout. This file adds what is particular to step 1.

## What this step writes

| File | Columns or content |
|---|---|
| `<tool>/<group>/data/group.csv` | `mapping_id`: one row per mapping the Operator chose, its Row identifier exactly |
| `<tool>/<group>/parts/groups/<nnn>.md` | The record of the group: what it holds and why, what was left out, and its open questions |
| `inputs/answers/groups.answers.md` | Answers to its questions, only as the user gives them |

A group name is lower-case letters, digits and hyphens (for example `wf-nightly-sales`, `account-d`).

## Steps

### 1. Settle the tool

1. Ask which tool (`infa` or `odi`), if the Operator has not said. If `knowledge/csv/<tool>/manifest.csv` does not exist, give the command `java -jar build/<tool jar>.jar extract knowledge/raw-inputs/<tool>` and stop.
2. Read the `jar` line of `knowledge/csv/<tool>/manifest.csv`: it is your tool jar (`inf2py-infa` or `inf2py-odi`).
3. Query the whole Knowledge Base only as below, with `--step 1`; never open its CSV files.

### 2. Find the mappings

The Operator names the mappings and the group (for example "pick m_DIM_CUSTOMER and m_FACT_ORDER_DAILY, call it sales-core"). If either is missing, ask for it and wait; do not suggest one. Find each one's Row identifier with `python tools/kb.py sql knowledge/csv/<tool> "SELECT row_id, kind, name, parent_id FROM objects WHERE name = '<mapping name>' COLLATE NOCASE" --step 1`. If a name matches mappings in more than one folder, ask which one is meant; if it matches none, say so. Never take a near match. If no group name was given, ask for one.

### 3. Record the group

1. Write `<tool>/<group>/data/group.csv` with the header `"mapping_id"` and one row per chosen mapping, its Row identifier copied from a packet or from a query.
2. Cut the group's step-1 slice:

```
java -jar build/<tool jar>.jar slice knowledge/csv/<tool> --step 1 --group <tool>/<group>
```

   If it exits `3`, run `python tools/kb.py sql <tool>/<group>/slice/1 "SELECT * FROM errors WHERE kind = 'selection_not_found'"`: a mapping id was copied wrongly. Correct `data/group.csv` and cut again.
3. Read the `units` table and each packet (one per entity the group loads), and query `group_members` (`reason = 'chosen'`, then by object as needed).

### 4. Write the record of the group

Write `parts/groups/`:

- `010.md`: `# Group <group>`. The entities it loads, the mappings chosen, and the sessions and workflows (or packages and load plans) that run them, each with its citation from `slice/1`. Say that the Operator chose it, and on what date the Operator chose it.
- `020.md`: `## Not in the group`, for information, each cited: another mapping that loads one of the group's entities (the entity packet marks it "not in the group"), and another session of the same workflow, with the mapping it runs. **These are not questions:** the Operator chose the mappings, and nothing else is added unless the Operator says so.
- `990-open-questions.md`: `## Open questions`, then a question only for what **the chosen mappings themselves** need and the export does not hold: a row of `slice/1/errors.csv` of kind `unresolved_reference` or `lineage_break` whose object belongs to a chosen mapping (a sequence, a reusable transformation, a knowledge module, a lookup table that is not exported). Find them with `python tools/kb.py sql <tool>/<group>/slice/1 "SELECT * FROM errors WHERE kind IN ('unresolved_reference', 'lineage_break')" --full`, and skip a row about an object outside the chosen mappings (such as another session of the workflow whose mapping is missing): `020.md` lists it. Ask for the missing object by name. Gate 1 fails while such a question has no answer. If there is none, write `## Open questions` with nothing under it.

`errors.csv` has no Row identifier of its own: cite the row concerned as `[kb:<object_id>]`, copying its `object_id` value from the query output. Gate 1 fails while a dependency the export does not hold has no answered question citing it this way.

### 5. Join and gate

1. `java -jar build/inf2py-common.jar assemble-doc <tool>/<group>/groups.md`
2. `java -jar build/inf2py-common.jar gate 1 <tool>/<group>`
3. Read `checks/gate-1.csv`. `open_question` findings stay until the user answers; anything else is yours to correct.

### 6. Take in answers

When the user answers a question: add `### Q<n>` and the answer, as given, to `inputs/answers/groups.answers.md`. If the answer changes the group (a mapping added or left out), change `data/group.csv`, cut the slice again (step 3), and update `parts/groups/` to cite `[answer:groups#Q<n>]` where the change is described. If it changes nothing, add `No change: Q<n>` at the end of `990-open-questions.md`. Then join and gate again (step 5).

### 7. Report

Tell the Operator: the group and its size, the gate's result, each open question by number with who can answer it, and that the next step is "Source-to-target handout" on Mary's menu, after an optional `migration-review` in a new chat.
