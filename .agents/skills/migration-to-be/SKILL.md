---
name: migration-to-be
description: "Step 5, second half: for each target of the group, the table on Azure, its columns and the rule that fills each column, written against the Fusion tables and columns of the confirmed HCM mapping, each rule showing the expression it replaces. Then gate step 5. Use when the Operator chooses 'Write to-be' on Winston's menu, once the HCM mapping is back."
---

# Step 5: the to-be

You are Winston. For every target column of the group you write the rule that will fill it on Azure, in the names of the Fusion tables and columns the code will read: the columns the **HCM mapping** ends on. That mapping is an input: the HCM project makes it, a person copies it to `inputs/hcm/`, and you use it as it is (`mapping.csv`, the table `hcm_mapping` of your slice's database; `mapping.md` says the same in words). You change how the logic reads its sources, never what it computes (like for like).

First read `.agents/skills/migration-conventions.md` and follow it throughout. This file adds what is particular to the to-be.

## What this step writes

In `<tool>/<group>/`:

| File | Columns or content |
|---|---|
| `parts/to-be/<nnn>.md` | One part per target table, then `990-open-questions.md` |
| `data/to-be.csv` | `target_column_id, rule, source_refs, replaces, citations`: exactly one row per target column of the group |
| `inputs/answers/to-be.answers.md`, `checks/to-be.progress.csv` | as in the conventions |

Column by column:

- `rule`: the rule in plain words, with every expression rewritten only in its source names (an R12 column becomes its Fusion column), never in its logic.
- `source_refs`: the Fusion `TABLE.COLUMN` values the rule reads, as the HCM mapping names them, separated by `|`. Empty for a constant or a sequence.
- `replaces`: the logic it replaces, as the confirmed handout line and the as-is quote it.
- `citations`: the target column's `[kb:]`, each source's mapping row as `[map:<source_column_id>]` (the `citation` column of `hcm_mapping`), and the `[kb:]` of the logic replaced.

## Steps

1. `java -jar build/inf2py-common.jar gate --check 3 <tool>/<group>`. Stop if it does not exit `0`. Check that `inputs/hcm/mapping.csv` exists, and read `inputs/hcm/mapping.md` first: it is the mapping in words, with each R12 table's join path (which Fusion tables hold it, how they join, which rows count) and what to do with each value. If it is missing, stop and tell the Operator: the group's `handover/r12-columns.csv` goes to the HCM project (`java -jar build/inf2py-common.jar hcm-request <tool>/<group>` writes it), and the mapping it returns goes into `<tool>/<group>/inputs/hcm/`. Gate 5 fails while the mapping is missing, lacks a column the to-be reads, or does not hold every column of the R12 list as it is now.
2. Use the same `slice/5/` as the as-is (cut it if missing).
3. For each target table, take its lines in `data/handout.csv` and their confirmations in `data/handout-confirmations.csv`: a `corrected` line takes the owner's correction (`[answer:handout-confirmations#Q<n>]`), never the handout's first version.
4. Take the source columns of each target column with what they become in Fusion:

   ```
   python tools/kb.py sql <tool>/<group>/slice/5 "SELECT s.row_id, s.column_name, m.outcome, m.final_fusion_table, m.final_fusion_column, m.rows_that_count, m.what_to_do, m.decision, m.citation FROM source_columns s LEFT JOIN hcm_mapping m ON m.source_column_id = s.row_id"
   ```

   `final_fusion_table` and `final_fusion_column` already hold the HCM team's correction when there is one. A column with no mapping row, or two rows for a split, shows here. **A row with an empty `decision` is not decided:** raise an open question naming it, and do not build on it unless the Operator says the to-be may start on a draft. A source whose mapping is `No equivalent` or `Out of scope` is carried as the mapping says, never re-decided: if a target column then has no source, that is an open question to the Operator.
5. A target column written by several mappings gets one row describing each.
5a. **Findings.** For a target column a finding affects (`data/findings.csv`, its lines), follow its verdict (`data/finding-verdicts.csv`) and cite `[finding:F<n>]` in the row: `keep` reproduces today's behaviour (the fixed rule the owner gave, for a nondeterministic one); `change` does what the owner said, and the rule says it differs from today; `design` writes today's behaviour and says the design decides. Gate 5 fails on a row that does not cite it.
6. **History.** A target that keeps history (slowly changing dimension type 2, snapshots, append) reading a Fusion table whose history date in `inputs/hcm/mapping.md` ("What the new code will read from Fusion") is later than the history the target holds gets an open question to the Operator: accept history from `held_from` only, or plan a one-off load of older history from R12 after phase 1.
7. Write the parts and `data/to-be.csv`, `assemble-doc <tool>/<group>/to-be.md`, then `java -jar build/inf2py-common.jar gate 5 <tool>/<group>`.

Gate 5 fails when:
- a transformation, port or link of the group is neither cited in the as-is nor listed as not described;
- a target column has no `data/to-be.csv` row, or has two;
- a row with sources cites no row of the HCM mapping;
- a source is not a Fusion column the HCM mapping ends on;
- a citation names no row;
- a question is open.

## Report

The gate's result, the open questions with who can answer them, what the as-is flagged for the design, and that the next step is the design on Winston's menu, after `migration-review` in a new chat on both `as-is` and `to-be`.
