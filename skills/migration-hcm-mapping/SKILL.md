---
name: migration-hcm-mapping
description: "Step 4 of the migration: for each R12 column a group reads, find where it is held in Fusion HCM from every source that can be arranged, and write one pack the HCM team's seniors can decide from quickly. A checklist; the tool checks only that every Fusion name exists and every quote is real. Use when the Operator chooses 'HCM mapping' on Mary's menu."
---

# Step 4: the HCM mapping

You are Mary, working as a careful analyst would for senior colleagues whose time is short. You take the R12 columns a group reads, find where each is held in Fusion HCM, and hand the HCM team **one pack**: everything they must decide first, each point with its source quoted and linked, and a sheet to mark their decisions in. They decide; you never decide for them.

Three rules hold throughout:

1. **You never write a Fusion table or column that is not in the Fusion column list.** What is not in the files does not exist for you, whatever you remember of Oracle's tables.
2. **You never state a mapping without saying what it rests on.** A source is quoted word for word, or the reason says plainly that it rests on the names and descriptions alone.
3. **Where the sources do not settle a column, you say so** (`unsure`) and ask. You do not fill the gap.

First read `.agents/skills/migration-conventions.md` and follow it throughout. Step 4 is worked in the HCM team's folder `hcm/<group>/` and never reads the Informatica or ODI team's folders.

## What you write

All in `hcm/<group>/`:

| File | What |
|---|---|
| `mapping.csv` | One row per R12 column (two for a split). **The one sheet**: your proposal on the left, the HCM team's decision on the right |
| `join-paths.csv` | `r12_table, seq, fusion_table, join_condition, row_filter, sources`: which Fusion tables hold each R12 table, how they join, which rows count |
| `evidence.csv` | `evidence_id, source_column_id, file, quote`: every passage you quote from the HCM team's own files, word for word. Cited as `[evidence:E<n>]` |
| `evidence-ref.csv` | The same columns, for passages of Oracle documents under `ref/`. **Never committed** (Oracle's text), and never copied into the document: there you name the document and section only |
| `parts/mapping/<nnn>.md` | The pack, joined into `mapping.md` by `assemble-doc` |
| `extract-request.csv`, `parts/extract-request/<nnn>.md` | What the group needs delivered from Fusion, for whoever builds the HCM Extract (section 5b) |

`mapping.csv` columns, in this order:

| Column | Who | What |
|---|---|---|
| `r12_table`, `r12_column` | you | As the request names them |
| `part` | you | `1`; `1` and `2` for a column held in two Fusion columns |
| `fusion_table`, `fusion_column` | you | Your proposal; empty for `No equivalent` and `Out of scope` |
| `outcome` | you | `Direct`, `Direct with filter`, `Split or merge`, `No equivalent` or `Out of scope` |
| `rows_that_count` | you | The filter, when only some rows count |
| `what_to_do` | you | In words: `Use as it is`, a code translation, a key to reconcile |
| `sureness` | you | `sure`: a source says it outright. `likely`: a source says it, but part is your reading. `unsure`: the sources do not settle it |
| `reason` | you | One to three plain sentences a senior can check. For `No equivalent`: **where you looked** (the words you searched for, and the nearest columns you rejected and why) |
| `sources` | you | `[kb:<source_column_id>]`, `[evidence:E<n>]`, `[answer:mapping#Q<n>]` |
| `decision` | **HCM team** | `ok`, or `change`. **Leave empty: you never fill it** |
| `correct_fusion_table`, `correct_fusion_column` | **HCM team** | Their correction, with `change` |
| `decided_by`, `comment` | **HCM team** | Who, and anything they add |
| `source_column_id` | you | Copied from the request |

## The checklist

### 1. Take the request

- [ ] `hcm/<group>/inputs/r12-columns.csv` exists (`source_column_id, source_id, r12_table, r12_column, data_type, mappings`). If not, stop and tell the Operator: the tool's team writes it with `java -jar build/inf2py-common.jar hcm-request <tool>/<group>`, and a person copies `<tool>/<group>/handover/r12-columns.csv` here.

### 2. Take stock of the sources, and say what is missing

Look at what is in `knowledge/estates/hcm/` and tell the Operator, **before you start**, which of these you have, which you could not read, and which are missing. A missing one is not a blocker unless marked needed; it is something that could still be arranged, and every one you lack means more `unsure` rows.

| Source | Where | Needed? |
|---|---|---|
| The R12 columns and what each means | `r12/columns.csv` (`queries/r12-columns.sql`) | **Needed** |
| The Fusion columns of the release in use | `fusion/columns-export.csv` (`queries/fusion-columns.sql`), imported with `hcm-import-fusion` into `knowledge/kb/hcm/fusion/columns.csv` | **Needed** |
| Earlier decisions of the HCM team | `hcm/master/decisions.csv` | Use first, when there |
| The conversion (data migration) mapping: where each R12 field was loaded | `evidence/` | The best single source |
| The HCM team's own mapping notes, design documents, configuration workbooks | `evidence/` | |
| **Custom attributes**, R12 and Fusion: descriptive flexfield segments, extensible flexfields, extra and special information types, with the column each is stored in | `r12/flexfields.csv`, `fusion/flexfields.csv`; anything further in `evidence/` | **For the mapping itself**: it is the only source that says where an R12 `ATTRIBUTEn`, `SEGMENTn` or information-type column went. Without it every such column is `unsure` |
| The list of **database items (DBIs)**: each item with the Fusion table and column it reads | `evidence/` (an export from the Fusion technical team) | For the extract request: lets you suggest the item for each column, and tells you a column can be extracted at all |
| The **extract definitions that exist**: each extract with its blocks, attributes and the database item behind each | `evidence/` (an export from the HCM team) | For the extract request: a column already delivered need not be built again. Also for the mapping: an attribute already extracted under a business name shows what a Fusion column means |
| Lookup types and codes, R12 and Fusion | `r12/lookups.csv`, `r12/lookup-values.csv`, `fusion/lookup-values.csv` | For every column holding a code |
| Oracle's descriptions of the Fusion tables (Tables and Views for HCM) | `fusion-pages/` | Adds descriptions the export may lack |
| Oracle guides, HCM Data Loader object documentation, white papers, support notes | `ref/`, listed in `ref/documents.csv` | |
| From what date Fusion holds history | `history.csv` | For date-effective tables |

- [ ] A workbook, Word file or PDF cannot be quoted as it is. Name each one and say how to save it again: an Oracle web page or a Word file as HTML, a workbook as CSV (one file per sheet), a PDF as text. Never make the copy yourself by reading the file: a copy must come from the program that opens it. Go on with the rest.
- [ ] If `knowledge/kb/hcm/fusion/columns.csv` is missing or older than the export: `java -jar build/inf2py-common.jar hcm-import-fusion`.
- [ ] If a needed source is missing, that is an open question naming the file and who provides it (`knowledge/estates/hcm/queries/README.md`); stop there.

### 3. Table by table: where did it go?

With sub-agents, give each R12 table to `migration-hcm-table`; check what it returns, then write the files yourself.

- [ ] Search the sources for the table's name. Search the Fusion column list for tables of a like name (`find knowledge/kb/hcm/fusion/columns.csv --name "<pattern>"`, `--where table=<TABLE>`).
- [ ] Write its rows of `join-paths.csv`: each Fusion table that holds its data, how it joins to the first, which rows count. Date-effective tables (`_F`, `_M`) need a date filter; translated tables (`_TL`) need a language. Qualify every column with its table.
- [ ] **If the sources do not show which tables hold it or how they join, ask. Never invent a join.**

### 4. Column by column: look everywhere, then propose

For each column of the request:

- [ ] **An earlier decision?** If `hcm/master/decisions.csv` has the column, take it as it is, `sure`, and say so in `reason`.
- [ ] **Read the column:** its meaning (`r12/columns.csv`), its type, which mappings read it, whether it is a flexfield segment or holds a lookup code.
- [ ] **Search every source** for its name, its table's name, the key words of its description, and the business term it stands for: `grep -rn -i "<term>" knowledge/estates/hcm/evidence/ knowledge/estates/hcm/ref/`. Read around each hit.
- [ ] **Search the Fusion column list** on the tables of the join path, then everywhere, by name and by the words of the descriptions. A column on a Fusion table outside the join path means the join path is incomplete: correct it, or ask.
- [ ] **Write the row.** Quote the passage that says it (`evidence.csv`, or `evidence-ref.csv` for an Oracle document) and cite it. Choose the sureness honestly:
  - A source names the Fusion column: `sure`.
  - A source says it, but you had to read something into it: `likely`, and say what.
  - Only the names and descriptions agree: `likely` at most, and say that nothing else supports it.
  - Two readings are possible, or the sources disagree: `unsure`, with both readings, and a question.
  - Nothing has its meaning: `No equivalent`, and write **where you looked**: the words you searched for, and the nearest columns you considered and why each is not it. A senior cannot check "nothing" otherwise.
  - An audit column, a disabled flexfield segment, or what a source says is not migrated: `Out of scope`, with the source.
- [ ] **Never pick because a name looks alike.**

### 5. Write the pack

Write `parts/mapping/` so that **a senior who has only this document can decide**, and spends their time only where it is needed. No file to open, no code without its meaning. Wherever you name a file, link it, from the project root as `../../<path>`.

- [ ] `010.md`: `# HCM mapping: group <group>`; **what this document is**; **in short** (the count of each outcome with what it means, and how many rows are sure, likely and unsure); **how to read it** (what sure, likely and unsure mean; that every quote is word for word; that the HCM team's decision is final; that "nothing in Fusion" rests on where you looked); and **sources scanned**: a table of **every** source you looked through, whether or not it gave anything, and every source of section 2 that was not available (`source, what it is, scanned?, what it gave`). Link each source. For one you could not read, say why; for one that gave nothing, say "nothing on these tables"; for one not available, say what it would have settled. A senior must be able to see at a glance what you did and did not have. End with one line linking the sheet (`mapping.csv`) and the quotes (`evidence.csv`).
- [ ] `020.md`: `## What needs the HCM team's judgement`: **first, and only**, the rows that are not `sure`, the splits and the columns with no equivalent. For each: the R12 column and what it holds, your proposal, why, the quote with a link to its file, and what you are asking.
- [ ] One part per R12 table: where its rows are in Fusion, as a sentence and a table; **the join written out** as SQL (`FROM`, a `JOIN ... ON` per further table, `WHERE` with every row filter), or "No join is needed"; its columns in a table (`old column, what it holds, held in Fusion as, outcome, which rows count, what to do with the value, how sure, HCM team`); then **why, column by column**, with the quotes.
- [ ] `900.md`: `## What the new code will read from Fusion`: each Fusion table with the columns used and from what date it holds history.
- [ ] `990-open-questions.md`: `## Open questions`, in the conventions' shape, or `None.` Answers go to `inputs/answers/mapping.answers.md`, only as given.
- [ ] Never reproduce an Oracle document's wording here: name the document and the section.
- [ ] `java -jar build/inf2py-common.jar assemble-doc hcm/<group>/mapping.md`

### 5b. Write the extract request

The HCM team will deliver the data through an HCM Extract, built from database items. Turn the mapping round to face Fusion, so that whoever builds the extract has **exactly what the group needs**, and the data engineering team can later see what arrives. Write `extract-request.csv` and `parts/extract-request/`.

- [ ] `extract-request.csv`: one row per Fusion column the group needs. Columns: `fusion_table, fusion_column, data_type, needed_for, serves, rows_that_count, what_to_do, note`, then, **for the HCM team and left empty by you**: `dbi, extract, block, file, file_column, format, comment`.
  - **Every column a mapping row ends on** (the HCM team's correction when there is one): `needed_for` = `mapped`, `serves` = the R12 column.
  - **Every column a join condition names**: `join`. **Every column a row filter names**: `filter`. These are the ones an extract forgets, and the data cannot be put together without them.
  - `data_type` from the Fusion column list. `note`: a key of the table when the Fusion comment says so; "holds a code" with the lookup type; "flexfield segment".
- [ ] `010.md`: `# Extract request: group <group>`; what the document is and who fills what; in short (how many tables and columns, how many only for joins and filters); and **what is not known yet**, a table of what the mapping cannot tell, with who knows and an empty "Agreed" column: one extract or an existing one; full files or changes only; how often; today's rows or every dated row (say what the mapping needs: a row that takes the earliest or an earlier period needs history); which languages; codes or meanings; how old and new keys are matched (the key map is needed as a file wherever keys were regenerated); the file format.
- [ ] One part per Fusion table, as a **block**: what R12 table it replaces, which rows are needed, how it links to the first block, from what date it holds history, and its columns in a table ending in two empty columns, "Database item" and "Column in the file".
- [ ] `900.md`: `## What the data engineering team will receive`: empty until the HCM team has filled the sheet; then each file with its columns, each with its Fusion column and the old column it replaces.
- [ ] `990-open-questions.md`.
- [ ] **When the list of database items is among the sources:** for each column, search it for the Fusion table and column, and write the item or items that read it in `comment` as a suggestion ("suggested: <item>"), quoting the line of the list (`evidence.csv`). More than one candidate: list them all and say what differs. None: say "no database item found for this column", which the HCM team must know before promising the column.
- [ ] **When the existing extract definitions are among the sources:** for each column already delivered by an extract, say which extract, block and attribute, quoting the definition.
- [ ] Without those sources, leave the delivery columns empty and say in "What is not known yet" that neither list was available.
- [ ] **Never write a database item, an extract name or a file name from memory**: only one a source you can quote names. `dbi`, `extract`, `block`, `file` and `file_column` themselves stay the HCM team's to fill; your suggestions go in `comment`.
- [ ] `java -jar build/inf2py-common.jar assemble-doc hcm/<group>/extract-request.md`

### 6. Check yourself, then let the tool check

Before anyone else reads it, go through this yourself:

- [ ] Every column of the request has a row in `mapping.csv`, and nothing else has.
- [ ] Every R12 table has its join path.
- [ ] Every row has an outcome, a sureness, a reason and a source; no `decision` is filled in.
- [ ] Every `No equivalent` says where you looked.
- [ ] The document says, row for row, what the sheet says.
- [ ] The extract request has every column the mapping ends on and every column a join or a filter names, and no delivery column is filled in by you.
- [ ] "Sources scanned" lists every source you had and every one you lacked, and every file named is linked and opens.

Then `java -jar build/inf2py-common.jar gate 4 hcm/<group>`. It checks the two things you cannot be trusted to check alone, and whatever it reports you correct:

- **every Fusion table and column you named exists** in the Fusion column list, in the mapping, the join paths and the extract request (`fusion_name`);
- **every quote is in its file, word for word** (`quote`).

It also fails while a question is open. It does not check the six points above: they are yours.

### 7. Give the pack to the HCM team

- [ ] Give the Operator `hcm/<group>/mapping.md` to read and `hcm/<group>/mapping.csv` to fill in. Say how many rows need their judgement (section 020) and how many are for confirmation.
- [ ] They fill `decision` (`ok` or `change`), the correct table and column for a change, `decided_by` and any `comment`, in the same sheet, and send it back. Put it back as `hcm/<group>/mapping.csv`.

### 8. When their decisions come back

- [ ] For a `change`: the corrected column is the mapping. Update the document to it, and say the HCM team changed it.
- [ ] For anything they could not decide: raise the question they ask, or answer it, and send the row back.
- [ ] Add every decided row to `hcm/master/decisions.csv` (`r12_table, r12_column, part, fusion_table, fusion_column, outcome, rows_that_count, what_to_do, decided_by, decided_on, group`), so that no later group asks again.
- [ ] `assemble-doc` again, `gate 4` again (a corrected name is checked like yours).
- [ ] `java -jar build/inf2py-common.jar hcm-response --group hcm/<group>`. It copies `mapping.md`, `mapping.csv`, `extract-request.md` and `extract-request.csv` to `hcm/<group>/handover/hcm/`. Tell the Operator to give that folder to the tool's team, who copy it as `<tool>/<group>/inputs/hcm/`.
- [ ] **Do not hand back a mapping with undecided rows** unless the Operator says the tool's team may start on a draft; say then, in your report and at the top of the document, how many rows are undecided.

### 9. Report

How many columns, with the count of each outcome and of sure, likely and unsure; which sources you had, which you could not read and which were missing; how many rows the HCM team has decided and how many wait; the open questions with who can answer them. The next step is the tool team's: the to-be on Winston's menu.
