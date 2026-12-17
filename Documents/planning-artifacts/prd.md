---
title: PRD — Informatica and ODI to PySpark Migration Assistant, phase 1
date: 2026-12-16
status: draft
---

# PRD — Informatica and ODI to PySpark Migration Assistant, phase 1

It follows `brief.md`. Requirement numbers are those of the first PRD, so that code and tests keep their references. FR-15 to FR-18 (the HCM mapping) are retired; FR-28 to FR-30 are new. "Built" means built and tested on the sample exports.

## 1. The steps

```mermaid
flowchart LR
    X["Informatica and ODI exports"] --> K["1 · Knowledge Bases"]
    K --> D["Group, handout,<br/>as-is"]
    M["Mapping we provide<br/>old names to new"] --> N["2 · New source tables"]
    D --> T["3 · To-be"]
    N --> T --> C["4 · PySpark"] --> F["Final tables"]
```

| Step | What comes out | Closes when | State |
|---|---|---|---|
| 1 Knowledge Base | One per tool, as a SQLite database; then per group `handout.md` and `as-is.md` | Extraction errors are explained; gates 1, 2, 3 | Built |
| 1f, 2f Source table list | `source-tables.csv`, `source-columns.csv` per tool | Every piece of SQL is read and no question is open | Designed (FR-32) |
| 2 New source tables | `inputs/hcm/mapping.csv` (provided) and the definitions of the new source tables | Every source column the group reads has a row, and every new column is in a table definition | Mapping input built; table definitions to build |
| 3 To-be | `to-be.md`, one rule per target column, on the new names | Gate 5 | Built |
| 4 PySpark | Code that reads the new tables and loads the final tables, and a column ledger | Gate 7 | To build |

Gates and slices keep their old numbers (1, 2, 3, 5, 7) so that code and records stay valid. The old steps 6 (design, stories, test plan) and 6a (readiness) are parked.

The Operator starts each step by hand; starting the next is the approval of the last. Deploying (8) and testing against data (9) come after phase 1.

## 2. Words used

- **Knowledge Base**: what the jar reads from one tool's export. Written once as CSV tables, loaded into one SQLite database, never edited.
- **Group**: the mappings a developer chose to take together, usually one dimension or fact, with everything they depend on.
- **Slice**: the group's share of the Knowledge Base for one step, with its own database.
- **Packet**: one unit of work of a slice, already joined, small enough for one agent turn.
- **R12 list**: every R12 column the group reads.
- **HCM mapping**: for each column of the R12 list, the Fusion table and column that hold it. Made elsewhere.
- **Gate**: a jar command that counts and checks a step's output, and records that it passed.

## 3. Requirements

### The Knowledge Base

- **FR-1, FR-2 (built).** The jars read a full PowerCenter XML export with its parameter files, and a full ODI 12c export.
- **FR-3 (built).** Expressions, filters, SQL and parameter values are kept character for character.
- **FR-4 (built).** For each target column, the lineage back to its source columns, with the expression at each hop.
- **FR-5, FR-26 (built).** What could not be read is listed, never dropped. A report compares the counts with the export. The Operator still has to confirm both reports.
- **FR-6, FR-7, FR-8 (built).** The Knowledge Base describes its own tables and columns; row identifiers are the same on every run; credentials are withheld.
- **FR-28: One database to query (built).** Each Knowledge Base and each slice is a SQLite database, loaded from the CSV tables.
  - A changed CSV file is noticed and loaded again before the next query.
  - A query is one `SELECT`. Nothing can be changed through it.
  - A row identifier prints as a citation ready to copy, and the full row count is always given.
  - Agents read the schema from the database before their first query, and never open the CSV files.

### The source table list (to build)

- **FR-32: Every source table, with its columns and what reads it.** One list per tool, made from the Knowledge Base in one step (1f for Informatica, 2f for ODI). It is what the old-to-new mapping of step 2 is filled in from. Design: architecture AD-25.
  - The whole step is one item on the menu of a new agent, copied from Mary. The user chooses it, names the tool and answers questions; the user runs no command.
  - A script takes the tables the mappings read from the dependency records, which come from the mapping XML, and the tables of lookups.
  - An agent reads every SQL override, lookup query, filter, join, pre and post SQL and procedure call, because a table can be named only there. Each table it records has a quote from the SQL.
  - A script checks that nothing was left unread, made up or dropped before the list is written.
  - What the export does not settle (a name filled in at run time, a procedure without its code) is an open question, and the list is not complete until it is answered.
  - The list says where each table was found, and which tables our own mappings also load.

### Slices, workflows, gates

- **FR-9 (built).** The jar cuts a slice per step, with packets of at most 100,000 characters.
- **FR-10 (built for steps 1, 2, 3, 5).** Each step is a workflow on the menu of a BMAD agent, run in GitHub Copilot. It reads files, writes files and runs local commands.
- **FR-11 (built).** Anything the export does not answer becomes a numbered open question. No step closes while one is open. Answers are recorded only from what a person says.
- **FR-24 (built for steps 1, 2, 3, 5).** Every step closes with a gate.
- **FR-25 (built).** Every output can be reviewed in a new chat against the rows it cites; `audit` re-checks a whole group.

### Steps 1 to 3

- **FR-12 (built).** Developers name the mappings; Mary records them and proposes nothing. The jar adds what they depend on.
- **FR-13 (built).** The handout gives, for each target column, its sources and logic, each line cited, and the R12 list.
- **FR-14 (built).** The owner confirms, corrects or leaves open each line, and gives a verdict on each finding.

### The HCM mapping, an input

- **FR-29: Send the request (built).** After gate 2 the jar writes the group's R12 columns to `handover/r12-columns.csv`. A person gives it to the HCM project.
- **FR-30: Take the mapping back (built).** A person copies the returned `mapping.csv` (and `mapping.md`) into `inputs/hcm/`.
  - It is a table of the step-5 slice's database, joined to the source columns.
  - The HCM team's correction, when there is one, is what counts.
  - Gate 5 fails when it is missing, lacks a needed column, or does not hold every column of the R12 list.
  - No step here proposes, changes or re-decides a mapping row. A row with no decision is an open question.

### Step 5

- **FR-19 (built).** The as-is describes everything the group does, so that a developer never opens Informatica or ODI. It does not wait for the HCM mapping.
- **FR-20 (built).** The to-be gives each target column one rule, written on the Fusion columns the HCM mapping ends on, beside the expression it replaces.

### The new source tables (to build)

- **FR-31.** From the mapping, one table definition per new source table, with every new column the group reads. A column whose data type is not given is an open question.

### PySpark (to build), and what is parked

FR-21, FR-22 and FR-27 are parked. FR-23 works from the to-be, one target table at a time, not from stories. What the design would have settled and the code cannot do without (load type, surrogate keys, history, run order) comes from the export; where the export does not say, it is an open question.

- **FR-21.** The design: which PySpark programs, how each table is loaded, the run order, and each item of the design checklist settled or marked not applicable. The checklist: incremental loads and Fusion-side deletes; orchestration; parameters and environments; surrogate keys; slowly changing dimensions and merges; logging and rejects; safe reruns; lookup code translation; libraries.
- **FR-22.** User stories from the design. A test case for every filter, every branch of a condition, every lookup with no match and every update path.
- **FR-27.** The readiness check: could a developer implement every story without asking or guessing anything?
- **FR-23.** PySpark, one target table at a time, with a ledger row per target column: the original expression, the code that implements it, and the row it cites.

## 4. Requirements that apply everywhere

- **NFR-1, NFR-2.** The jars need Java 11 and nothing else. `tools/kb.py` needs Python 3.8 with `sqlite3`, and nothing installed with `pip`.
- **NFR-3.** No AI takes part in extracting, loading, slicing or gating.
- **NFR-4.** Any step can be run again and gives the same result on the same input.
- **NFR-6, NFR-8.** Nothing connects to Informatica, ODI, R12, Fusion or Azure. No agent sees HR data.
- **NFR-7.** Workflows work one unit at a time and can stop and resume.
- **NFR-9.** No agent guesses, at any step.
- **NFR-10.** Like for like: the migration changes how logic runs, never what it computes.

## 5. How we know it works

| | Measure | State |
|---|---|---|
| SM-0 | The Operator has confirmed both extractor reports | Waiting for Kamal |
| SM-1 | One group has a confirmed handout made from the Knowledge Base alone | Test data only |
| SM-2 | One Informatica and one ODI group reach PySpark that passes its gates and reviews | Not started |
| SM-3 | Someone who knows the source tool finds an as-is and its code right | Needs a person |

## 6. Open questions

1. **Answered 2026-12-17:** the target machine has Python with `sqlite3`. The jar's `find` can be retired.
2. **When is the real old-to-new mapping provided?** The test groups use the one made before the reboot. A real group's to-be waits for a real one.
3. **When is a real Informatica and ODI export available, and which group goes first?** Until then everything runs on public samples.
4. **Answered 2026-12-17:** the code reads the new source tables, by the table and column names the mapping gives.
5. **A load-plan group** has never been taken through: it needs a real ODI export.
