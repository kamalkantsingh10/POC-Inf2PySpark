---
name: migration-handout
description: "Step 2 of the migration: write the group's source-to-target handout (for each target column, where it comes from and the logic that fills it, every line cited) and the R12 list (every source column the group reads), then gate them. Use when the Operator chooses 'Source-to-target handout' on Mary's menu."
---

# Step 2: the source-to-target handout and the R12 list

You are Mary. You write a short handout that someone who knows the workflows can check quickly: for every target column of the group, where its value comes from and the logic that fills it. With it you write the R12 list: every source column the group reads. You describe what the export holds; you do not judge or redesign it.

First read `.agents/skills/migration-conventions.md` and follow it throughout. This file adds what is particular to step 2.

## What this step writes

In `<tool>/<group>/`:

| File | Columns or content |
|---|---|
| `parts/handout/<nnn>.md` | The handout, one section per mapping in the fixed layout below, then `990-open-questions.md` |
| `data/handout.csv` | `line_id, target_column_id, source_ids, logic, citations, kind, through, description, depends_on, null_handling`: one line per target column per mapping that writes it |
| `data/r12-list.csv` | `source_column_id, already_mapped`: one row per source column the group reads |
| `data/findings.csv` | `finding_id, kind, lines, what, why_it_matters, citations`: one row per finding (conventions, 7a); only when there is one |
| `inputs/answers/handout.answers.md` | Answers, only as the user gives them |
| `checks/handout.progress.csv` | `unit_id,status,note`, one line per unit written |

Column by column:

- `line_id`: `L0001`, `L0002`, ... in the order you write them; never reused.
- `target_column_id`: the target column's `[kb:]` identifier without the brackets: the `tcol` row the packet's lineage heading cites (`<estate>::tcol::<target>.<column>`).
- `source_ids`: the source columns the value comes from, `scol` identifiers (the hops cite them as "source column [kb:...]"), separated by `|`; empty when the value is a constant, a sequence or a parameter.
- `logic`: in plain words, what happens to the value, with every expression, filter, join condition or lookup condition copied exactly from the packet. Write `as is` when the value is passed through unchanged.
- `citations`: the citations the line rests on, separated by a space: at least the target column's and each hop or port that carries logic.
- `kind`: what fills the column, one of `direct`, `expression`, `lookup`, `sequence`, `aggregate`, `constant`, `normalizer`, `stored procedure`, `custom` (a Java or custom transformation), `unknown` (the logic waits on an open question). When several apply, the last one before the target: a lookup's return passed through an expression unchanged is `lookup`.
- `description`: written in the deep pass (section 2b): what fills the column, **in plain words, with no code**, for someone who does not read Informatica or ODI. "The customer's e-mail address, trimmed of spaces and in lower case; customers whose e-mail is missing or three characters or fewer are left out." It describes the logic copied in `logic`; it never adds to it or guesses.
- `depends_on`: written in the deep pass: everything else, besides `source_ids`, that decides the value or which rows reach it, as entries `<role>: <what>` separated by ` | `. Roles: `lookup` (the lookup table and the column it returns: `lookup: COUNTRIES.COUNTRY_NAME (LKP_COUNTRIES)`), `lookup key`, `source filter`, `filter`, `join`, `router`, `group by`, `sort`, `sql` (an SQL override or SQL transformation item: `sql: SQ_ORDERS item 6, NVL(DISCOUNT_PCT, 0)`), `parameter`, `sequence`, `procedure`, `function`, `normalizer`, `update strategy`, `rank`, `union`, `other`. Name tables and columns as `TABLE.COLUMN`. A line filled by a lookup must have a `lookup:` entry. Empty only when nothing else decides the value.
- `null_handling`: what the column gets when its input is empty, or when a lookup finds no row, and any default value the export gives the port: "NULL when no country matches: the lookup port has no default". **Required for a lookup line**; otherwise write it where the export shows a default or a NULL replacement, and leave it empty when nothing special happens.
- `through`: the transformations (ODI components) that supply, change, group or pick the value, from the source side to the target, separated by ` > `, such as `NRM_ADDRESS > SP_AUDIT` or `AGG_DAILY`. Empty for a value passed through unchanged (`direct`) by nothing but pass-through ports.
- `already_mapped`: `true` only when the HCM team's mapping already copied into the group folder (`inputs/hcm/mapping.csv`) has a row for the column with a decision; otherwise `false`. When the file does not exist, every row is `false`. You never read the HCM team's folder.

## Steps

### 1. Check and cut

1. `java -jar build/inf2py-common.jar gate --check 1 <tool>/<group>`. Stop if it does not exit `0`.
2. `java -jar build/<tool jar>.jar slice knowledge/kb/<tool> --step 2 --group <tool>/<group>`
3. Read `slice/2/schema_tables.csv`, `slice/2/schema.csv` and `slice/2/units.csv`. One unit per mapping, and one per reusable mapping a mapping uses (its title says "dependency uses_mapping").
4. Read `checks/handout.progress.csv` if it exists, and continue where it stopped.

### 2. Write one unit

For the unit's packet:

1. Find the targets the mapping writes: the lines `writes_target` (or `writes_datastore`) under "what this unit depends on or runs".
2. For each target column, read its block "lineage of target column ...": the hops from the target (hop 1) back to where the value starts. Follow them in order and note each place logic is applied: an expression on a port, a filter, a joiner or lookup condition, a router group, an aggregation, an update strategy, a sequence. The ports and transformations are in the same packet, with their expressions and attributes, each with its citation.
3. Write the mapping's part, `parts/handout/<nnn>.md` (`010.md` for the first unit, `020.md` for the next, ...), in the layout of section 2a. With sub-agents, give the unit to `migration-handout-unit` (it writes that part file and returns the lines), then give the written part to `migration-quote-check` and correct what it reports.
4. Add one `data/handout.csv` line per target column (section "What this step writes"). The `target_column_id` and every `source_ids` value are identifiers copied from the packet.
5. Add `<unit_id>,written,<mapping name>` to `checks/handout.progress.csv`.
6. Do the deep pass (section 2b) for the mapping before going on.

### 2a. The layout of a mapping's part

Every mapping's part has these sections, in this order, each a table (decision D115). A section with nothing to show keeps its heading and says `None.` in one cited sentence where the export shows it (for example "The mapping has no update strategy transformation"), or just `None.` Every cell that states a fact carries its citation; values are copied exactly, in backticks.

`## Mapping <name>` [kb:], then:

1. **`### Overview`**: `| Mapping | Reads | Writes | Run by |`, then **`### Targets`**: `| Target | Keys | Load strategy | Runs |`, one row per target the mapping writes: its key columns (the target's key fields), how it is loaded (the session's truncate option, "Treat source rows as", the update strategy expression; ODI: the integration knowledge module), and when the workflow runs (its schedule). Only what the export shows, cited. Reads: each source (ODI: datastore) with its database or model as the export names it; writes: each target; run by: the session and workflow (ODI: package or load plan step), or "no workflow of the export runs it".
2. **`### Source columns`**: `| Source column | Type | Key | Used for |`, one row per column the mapping reads from a source (the connectors from the source instance to its source qualifier; ODI: the attributes of the source datastore component that are used). Type: data type with precision and scale (`varchar2(100)`, `number(12,2)`). Key: primary, foreign or empty. Used for: the line ids it feeds (`L0004`), and every other use, named: `source filter`, `join`, `lookup key (LKP_COUNTRIES)`, `router (RTR_STATUS)`, `group by`, `sort key`. A column read but used by nothing downstream says `read, not used`, citing the connector that reads it. Every source column of the R12 list appears in at least one mapping's table. A column an SQL override reads without passing it on (in its `WHERE`, say) gets a row too: `in SQL-<n> only`.
3. **`### How the sources are read`**: `| Source qualifier | Reads | SQL override | Source filter | Join | Distinct | Sorted ports |` (ODI: `| Source | Filter | Join | Join type | Knowledge module |`). An SQL override, and any SQL over one line, is never put in a cell: write `SQL-<n> (below)` and print it under the table as `**SQL-<n>**, <attribute> of <transformation>:` followed by a fenced ```sql block, copied character for character. Number SQL blocks from 1 through the whole handout. When there is an override, say in the row that it replaces the generated query, so the filter and join columns do not apply.
4. **`### Lookups`**: `| Lookup | Table (connection) | Condition | Returns | On multiple match | Lookup SQL override | Cache | Feeds lines |`, one row per lookup, connected or unconnected (`:LKP.<name>(...)` called from an expression: say from which port). A lookup SQL override is an SQL block like any other. A flat-file lookup names the file. ODI: a `LOOKUP` component, with its condition and match policy.
5. **`### Row logic, in flow order`**: `| # | Transformation | Type | Rule |`: every transformation that decides which rows reach a target or how they are written, in the order of the flow: filters, joiners (condition and join type), sorters (keys and direction), aggregators (group-by ports), routers (one row per group with its condition, and the target it feeds), update strategies (their expression), normalizers, ranks, unions. ODI: filters, joins, aggregates, splits, and the integration knowledge module.
6. **`### Target columns`**: `| Line | Target column | Kind | Source columns | Through | Rule | Description | Nulls and defaults | Also depends on |`, one row per `data/handout.csv` line of the mapping, the same `kind`, `through`, `description`, `null_handling` and `depends_on`. Rule: the expression copied exactly, or for a lookup `lookup <name>, returns <port>`, or `see Q<n>`. A long expression (over about 80 characters) goes in its own block under the table like an SQL block, numbered `EXPR-<n>`.
7. **`### Variables`**: `| Variable | In | Expression |`: the variable ports (`v_...`) the rules above use.
8. **`### Parameters`**: `| Parameter | Default | Value at run | Used by |`: every mapping parameter or variable (`$$...`; ODI `#VARIABLE`). Value at run: from a parameter file in `inputs/supplied/` or an answer, cited; otherwise `see Q<n>` when a rule uses it, or `not used` when none does.

Write two targets that receive the same columns from one mapping (a router's groups) as one Target columns table with both line ids in the Line cell, and say in Row logic which group feeds which target.

### 2b. The deep pass over each mapping's whole flow

When a mapping's part is written, read the mapping's **whole packet again, from every source to every target**, before going on to the next unit. This is a second, separate reading: its purpose is to see the flow as one piece, which writing it table by table does not. **Use the sub-agent `migration-flow-check` when you can start sub-agents** (VS Code or JetBrains with sub-agents on; see the README): give it the group folder, the mapping's unit id, its `data/handout.csv` lines and its part. It reads the whole packet with a fresh context, writes nothing, and returns the descriptions, depends-on entries, corrections, findings and questions; you check each against the packet and apply them. Run one per mapping, one after another or side by side. Without sub-agents, do the pass yourself, as below. Check each of these, and correct the part and the lines where they are wrong:

1. **Each target column, followed back to its sources.** Does the line's `logic` and `through` match every hop of its lineage, in order? A value passed through an expression, lookup, aggregator, normalizer or procedure must name it.
2. **SQL.** For every SQL override and SQL transformation, read `sql_select_items` (its rows are in the packet): which item fills which port. An item that is not plain (`plain` false, an `sql_override` row in the packet's errors) is the real logic of its column: quote it exactly on that column's line, cite its `[kb:]` row, and add a `sql:` entry. Read the override's `FROM`, `JOIN` and `WHERE` as well: a table joined or a column filtered there goes into `depends_on` of every line it affects.
3. **Lookups.** For every lookup on a line's path: what the column gets when no row matches (`null_handling`, from the return port's default value, NULL when it has none); the lookup table, the condition, the column returned, the multiple-match policy, a lookup SQL override. A lookup SQL override's items are in `sql_select_items` too, matched to the lookup's ports **by name** (alias or column), not by position: a computed one (`NVL(REASON, 'Unspecified') AS BLOCK_REASON`) is the real logic of the column that lookup returns, so quote and cite it on that line. Add `lookup:` and `lookup key:` entries.
4. **Rows.** Every source filter, filter, joiner, router group, aggregator group-by, sorter, rank and update strategy on the path of a target: which lines it affects. Add the entries to those lines.
5. **Parameters, sequences, procedures, functions** each line uses: add the entries.
6. **Write `description`** for every line from what you have now seen, in plain words.
7. **A target table written by more than one mapping**: say which mapping runs last for each column they share, from the workflow's run order, and whether the other columns of the rows it writes are filled (a NOT NULL key left empty, a truncate that removes the other mapping's rows). If the result depends on the order, or rows break the target's keys, it is a finding of kind `conflict`.
8. **What the whole view shows**: a value taken from an unspecified row, a column read but used by nothing, two mappings writing one column, a filter that makes a branch impossible, a load that duplicates on a rerun. If it is fully described but needs a decision, it is a **finding** (conventions, section 7a): write it in `parts/handout/980-findings.md` and `data/findings.csv`, and make the lines it affects say exactly what happens today, with "see F<n>". If something is missing to describe it, it is a question.
9. Add `<unit_id>,deep-pass,<mapping name>` to `checks/handout.progress.csv`.

Gate 2 fails while a line has no `description`, a lookup line has no `lookup:` entry or no `null_handling`, a `depends_on` entry has an unknown role, a computed SQL item of the group is neither cited by a line nor asked about, or a table an SQL override reads (`sql_tables`, from its `FROM` and `JOIN` lists) is named by no line's `depends_on` and is not a source of the group (`sql_table_not_named`).

A reusable mapping's unit (ODI `REUSABLEMAPPING`) has no target of its own. Write its part as "what the reusable mapping does", with the sections that apply (Source columns, How the sources are read, Lookups, Row logic, and an `### Output columns` table instead of Target columns), and describe its logic where it is used, in the mapping's lines, citing the reusable mapping's rows.

### 2c. ODI: where each thing is (decision D127)

An ODI mapping has no SQL override, no session and no update strategy transformation; the same facts sit in its components, its physical design and its knowledge-module options. Write the same sections, and do the same deep pass, from these rows (all in the unit's packet; `find` on `slice/2` for the rest):

| What the handout says | Where it is in an ODI export |
|---|---|
| Keys (Targets) | the target attributes with `KEY_INDICATOR` `true`, and the target's `UPDATE_KEY` (`odi_map_properties`) |
| Load strategy (Targets) | the integration knowledge module of the target's physical node (`odi_map_references`, such as `IKM Oracle Insert`, `IKM Oracle Incremental Update`) **and its options** under `...Physical.<group>.<unit>.<target>.KM_PROCEDURE_OPTIONS.<option>`: `TRUNCATE_TARGET_TABLE`, `DELETE_ALL`, `CREATE_TARGET_TABLE`, `FLOW_CONTROL`, and so on. An option the export does not list takes the module's default, which the export does not hold: say so, or ask |
| Runs (Targets) | the package step or load plan step that runs the mapping or its scenario (the slice climbs to them, D111); otherwise "no package or load plan of the export runs it" |
| How the sources are read | the source datastore components, `FILTER` components (`FILTER_CONDITION`), `JOIN` components (`JOIN_CONDITION`, the join type properties), and the loading knowledge module of each source execution unit (`LKM ...`, or `XKM ...` on a component) |
| Lookups | each `LOOKUP` component: its condition, the attributes it returns, and its match policy (`MULTIPLE_MATCH_ROWS`) and no-match rule (`NO_MATCH_ROWS`, with the default value of each returned attribute) from `odi_map_properties`. These give the line's `null_handling` |
| Row logic | `FILTER`, `JOIN`, `AGGREGATE` (it groups by every attribute that is not aggregated, so check the group-by is what the target's grain needs), `SPLITTER` (one row per output with its condition and the remainder), `DISTINCT`, `SORTER`, `SET`, and the integration knowledge module |
| Sequences, variables, user functions | the expression's references (`odi_expression_refs`): `:PROJECT.SEQ_NEXTVAL`, `#PROJECT.VARIABLE`, function names. A sequence or user function the export does not hold is a `lineage_break` row, which gate 1 asks about; its question's answer is cited on the line |
| Pre- and post-SQL | the mapping's `BEGIN_MAPPING_CMD` and `END_MAPPING_CMD` expressions (an `sql_pre_post` error row when one holds text). They belong to the as-is (step 5); in the handout, name one only when it changes a line's value or rows |
| Reusable mappings | the `REUSABLEMAPPING` component and its own unit; its input and output signatures connect it to the calling mapping (section 2b, last paragraph) |

In the deep pass, check in particular:

- **The truncate and the key together.** A target truncated or deleted on every run (`TRUNCATE_TARGET_TABLE` or `DELETE_ALL` `true`) whose key comes from a sequence gets new key values each run: any table that stores those keys (a fact's foreign key) no longer matches. Columns that look like history (`EFFECTIVE_DATE`, `EXPIRATION_DATE`, `IS_CURRENT`) on a target that is emptied each run keep no history. Both are findings (`rerun-unsafe` or `conflict`) when the export shows them.
- **Where an expression runs.** An expression's execution hint (`exec_on_hint`) and its execution unit say whether it runs on the source, the staging area or the target; a function means what that database makes of it. Say which in the line's `description` when it changes the result (a date function, `NVL`, string comparison).
- **References the export cannot follow.** A `map_reference_mismatch` row is a map reference whose number leads to an expression its name does not name (open point O31). The extractor leaves it unresolved. Do not cite it as logic; cite the expressions themselves.

### 3. What becomes an open question

Write each in `parts/handout/990-open-questions.md` (`## Open questions` first) and leave the handout line in place, with `logic` saying "see Q<n>". Raise one whenever:

- the packet's "what the extractor could not capture" block has an entry for this mapping: lineage not followed through a normalizer, a stored procedure, a Java or custom transformation (`lineage_stops`), or a sequence or object the export does not hold (`lineage_break`). Ask for the missing logic by name: "the code of the stored procedure `SP_AUDIT`";
- an expression uses a parameter or variable (`$$LOAD_FROM`, `#GLOBAL.VAR`) whose value the slice does not hold: ask for the parameter file or the value;
- a target column has no lineage at all: ask what fills it.

A session of the workflow that runs a mapping outside the group, or one the export does not hold, is not a question: the step-1 record lists it under "Not in the group" (D113), and the handout may say so in one cited sentence.

Never describe what a missing piece "probably" does.

### 4. Write the R12 list

When every unit is written, list every source column the group reads: every `source_ids` value of `data/handout.csv`, once each, in `data/r12-list.csv`, with `already_mapped` as explained above. Every source column that a lineage hop of a target column of the group starts from must be there, and no other.

(The name "R12 list" is the plan's: the group's sources are the R12 tables it reads. On a sample whose sources are not R12, it is still the list of source columns the group reads, in the same format.)

### 5. Join, gate, report

1. `java -jar build/inf2py-common.jar assemble-doc <tool>/<group>/handout.md`
2. `java -jar build/inf2py-common.jar gate 2 <tool>/<group>`
3. Gate 2 fails when a target column of the group has no handout line, a source column the group reads is not in the R12 list (or one it does not read is), a line names a column the slice does not hold, a line cites nothing, a line's `kind` is not one of the list, a line has no `description` or a lookup line no `lookup:` entry (section 2b), a computed SQL item is not covered (`sql_override_not_described`), a citation names no row, a question is open, or logic the export does not hold for the chosen mappings (a stored procedure, a normalizer, a Java or custom transformation, a sequence not exported: `lineage_stops` and `lineage_break` rows of `slice/2/errors.csv`) is not cited by an answered question (`logic_not_captured`; an answered question of step 1 counts). Correct your own files and gate again.
4. Report, as in the conventions. The next step is "Record handout confirmation": the Operator sends `handout.md` to the owner of the group's workflows and saves the response in `inputs/supplied/`.

### 6. Take in answers

As in the conventions, section 7. When an answer supplies missing logic (a stored procedure's code saved in `inputs/supplied/`), describe it in the line it concerns, citing `[supplied:<file>]` and `[answer:handout#Q<n>]`, then join and gate again.
