---
title: Migration plan — R12 to Fusion HCM mapping, as its own project
date: 2026-12-12
status: draft
working_name: POC-R12-2-FusionHCM
---

# Migration plan — R12 to Fusion HCM mapping, as its own project

**What this covers:** how a list of R12 columns, sent by any project that reads E-Business Suite R12 HR data, becomes a decided mapping to Fusion HCM and an extract design that says how the data will be delivered; and how step 4 of POC-Inf2PySpark moves out into this project without breaking the groups already through it.
**Who it is for:** anyone who needs the whole picture without reading the PRD or the code.
**What it is not:** a schedule. It carries no dates or effort figures.

It follows Kamal's design note for the R12 to Fusion HCM mapping agent (`docs/reference/r12-to-fusion-mapping-agent.md`, "the note") and what POC-Inf2PySpark built and learned in its step 4 (decisions D129 to D136 in its build report). The working name of the project is **POC-R12-2-FusionHCM**; the name is open question 1.

## 1. The plan in one paragraph

Several projects need to know where an R12 HR column lives in Fusion HCM. Today the Informatica and ODI migration needs it, and reports or OLAP feeds may need it later. Each one sends a **request**: a file listing the R12 columns it reads. Mary works the request **one R12 column at a time, from every source that can be arranged**, and writes one pack the HCM team can decide from quickly, as POC-Inf2PySpark's step 4 does today. The HCM team decides each row. A decision is recorded **once per R12 column** and reused by every later request, from any requester. The project then goes further than step 4 goes today. **A jar finds the database item (DBI) that exposes each decided Fusion column**, without guessing. **Mary writes the extract design**: blocks, records, filters, parameters and the CSV file layout. The HCM team confirms and completes the design and builds the extract. The requester gets two answers back: the **mapping** (which Fusion table and column), as soon as it is decided, and the **delivery** (which file and column the data arrives in), once the extract design is confirmed. Every input is a file a person hands over. Nothing connects to R12, Fusion or the web, and no agent sees HR data.

## 2. Who sends requests

| Requester | What it reads from R12 | What a request covers | Today |
|---|---|---|---|
| POC-Inf2PySpark, Informatica team | the R12 columns a group of mappings reads | one group (`infa/<group>`) | Live: `hcm-request` writes the file |
| POC-Inf2PySpark, ODI team | the same, for ODI | one group (`odi/<group>`) | Live |
| A report inventory or OLAP model (the note's ~8,000 columns) | the R12 columns the current reports use | one fact or dimension, as the note's vertical slices | Not yet; open question 3 |
| POC-OBIEE-2-PBI, or any other project | whatever its own tool finds | whatever unit that project works in | Not yet; open question 3 |

A requester needs only to write the request file (section 5). It never reads this project's folders, and this project never reads the requester's. Files go each way by hand, as between the teams of POC-Inf2PySpark today (D129).

## 3. The stages

```mermaid
flowchart TD
    K0["0 · Collect<br/>once per estate, again each Fusion release"] --> KB[("knowledge/<br/>R12 and Fusion metadata, DBI dictionary,<br/>extract definitions, evidence, ref")]
    RQ["Requester writes<br/>r12-columns.csv"] -- "a person copies" --> S1["1 · Take the request<br/>reuse earlier decisions"]
    KB --> S2
    S1 --> S2["2 · Column mapping<br/>Mary, by checklist"]
    S2 --> C2{{"3 · HCM team decides<br/>each row"}}
    C2 --> R1["Mapping response<br/>mapping.md, mapping.csv"]
    R1 -- "a person copies" --> RQ2["Requester can start<br/>(e.g. Inf2PySpark to-be)"]
    C2 --> S4["4 · DBI lookup<br/>jar, deterministic"]
    S4 --> C4{{"Extract team decides<br/>the DBI exceptions"}}
    C4 --> S5["5 · Extract design<br/>Mary, by checklist"]
    S5 --> C5{{"6 · HCM team confirms,<br/>completes and builds"}}
    C5 --> R2["Delivery response<br/>extract-design.md, delivery.csv"]
    R2 -- "a person copies" --> RQ3["Requester knows which<br/>file and column to read"]
    C2 -- "every decided row" --> D[("decisions.csv<br/>once per R12 column")]
    D --> S1
```

| # | Stage | Done by | Reads | What comes out | Done when |
|---|---|---|---|---|---|
| 0 | **Collect** | R12 DBA, Fusion technical team, HCM team; Operator runs the imports | The queries in `knowledge/estates/hcm/queries/` | The R12 column list, the Fusion column list and release; **new:** the DBI dictionary and the existing extract definitions; any evidence | The three needed files are there and imported; what is missing is listed |
| 1 | **Take the request** | Operator copies the file; the jar checks it | `requests/<requester>/<request>/inputs/r12-columns.csv`; `master/decisions.csv` | The request in the right layout, and each column marked with any earlier decision | The file has the agreed columns; every column is either decided already or still to map |
| 2 | **Column mapping** | Mary, by checklist (today's step 4, D135) | The request; every source collected | `mapping.md` (the pack), `mapping.csv` (the sheet), `join-paths.csv`, `evidence.csv` | Gate `map` passes: every Fusion name exists; every quote is in its source; no question is open |
| 3 | **Decide** | The HCM team, in `mapping.csv`; Mary records it | The pack | Every row `ok` or `change`; each decision added to `master/decisions.csv` | Every row is decided; the **mapping response** is handed back |
| 4 | **DBI lookup** | The jar, then the extract team for exceptions | The decided Fusion columns; the DBI dictionary | `dbi.csv`: for each Fusion column, its DBI and user entity, or an exception (no DBI, several, derived, a route the jar could not read) | Gate `dbi` passes: every needed column has one DBI, or an exception with the extract team's decision |
| 5 | **Extract design** | Mary, by checklist | `mapping.csv`, `join-paths.csv`, `dbi.csv`, the extract definitions that exist, the CSV conventions | `extract-design.md`, `extract-design.csv`: one extract (or an existing one reused), blocks by user entity, records, parameters, filters, the CSV layout | Gate `extract` passes: every needed column is in a block and a file column; every DBI named exists; every "not known yet" point is answered |
| 6 | **Confirm and build** | The HCM team | The extract design | The design confirmed, with the delivery columns filled in; the extract built in their test environment (outside this project) | The HCM team says the extract delivers the design; the **delivery response** is handed back |
| — | **Later** | | | Reconciliation (the note's section 13), generated extract definitions and fast formulas (section 11), a check after each Fusion release | Planned once phase 1 has run (section 9) |

Stages 0 to 6, on the test requests carried over from POC-Inf2PySpark and on one new fixture with DBI and extract data, are phase 1.

### Stage notes

**0 · Collect.** These are the inputs of POC-Inf2PySpark's step 4, unchanged (its `knowledge/estates/hcm/queries/README.md`), plus two new ones for stages 4 and 5:

| Input | Who | How | Phase 1 |
|---|---|---|---|
| DBI dictionary | Fusion technical team | `fusion-dbi.sql` as a BI Publisher data model: the note's section 3.4 query on the fast formula tables (DBI name, data type, definition text, user entity, route name and route SQL). It still has to be checked against the deployed release before it is run | **Must** for stage 4 |
| Existing extract definitions | HCM team | *Data Exchange → Extract Definitions → export*, one XML file per extract | Recommended; the reader needs a real sample first (open question 5) |
| CSV conventions | Data engineering, with the HCM team | A short agreed sheet: delimiter, encoding, header, date and number formats, file naming, full or changes-only. Its template is in `queries/templates/` | **Must** for stage 5 |

**1 · Take the request.** A request names the R12 columns one unit of the requester's work reads. It is mapped for that unit only. A column already decided for any earlier request, from any requester, is taken as decided and not asked again. This is the note's "shared columns are mapped once", carried across projects.

**2 and 3 · Column mapping and decision.** These are exactly POC-Inf2PySpark's step 4 since D135 (checklist in `skills/migration-hcm-mapping/SKILL.md`). Mary takes stock of the sources and says what is missing. She records each R12 table's join path. She proposes a row for each column, with its sureness, its reason and the quoted source. She puts what needs a senior first. The HCM team decides. The jar checks the two things an author cannot check alone: every Fusion name exists, and every quote is in its file.

**The mapping response goes back as soon as stage 3 closes.** The requester does not wait for the extract. POC-Inf2PySpark writes its to-be against Fusion tables and columns, so it can carry on while stages 4 to 6 run, often for weeks.

**4 · DBI lookup.** This is deterministic code, as the note's section 10 says: the jar reads each route's SQL, maps its aliases to tables, resolves each DBI's definition to `TABLE.COLUMN`, and inverts that into an index. Each decided Fusion column gets one DBI, several (the extract team chooses by the user entity that fits the grain), none, or a derived one. **A route or definition the jar cannot read is listed for a person, never guessed.** The jar reads no more SQL than it needs (architecture AD-7).

**5 · Extract design.** Today's extract request (D136) grows into a design. Its blocks follow the Fusion user entities. One file per requester unit (the note's "the OLAP model decides the outputs"). Its columns are every column the mapping ends on, joins on or filters on. The "what is not known yet" table of the extract request becomes open questions: one extract or an existing one, full or changes-only, how often, history, languages, codes or meanings, the key map, the file format. They are open questions because the no-guessing rule applies: the design does not pass while one is open.

**6 · Confirm and build.** The HCM team builds the extract in Fusion. Nothing in this project builds or imports it in phase 1. Then they fill the delivery columns: extract, block, file, file column, format. The jar writes `delivery.csv` from them. That is what a requester's code reads in place of Fusion table and column names.

## 4. How every stage closes

As in POC-Inf2PySpark: a **jar gate** (counts and name checks) and, where an agent wrote the output, a **review** in a new chat. **No agent guesses, at any stage.** Anything not settled by a collected source, a recorded decision or a recorded answer becomes an open question, and no stage proceeds while one is open.

| Gate | Fails when |
|---|---|
| `request` | the request file lacks a column of the contract, or repeats an R12 column |
| `map` | a Fusion table or column named (proposed, corrected, on a join path, in the extract design) is not in the Fusion column list; a quote is not in its file; a question is open |
| `dbi` | a decided Fusion column has no DBI row; a DBI named is not in the dictionary; an exception has no decision from the extract team |
| `extract` | a needed column (mapped, joined on or filtered on) is in no block or no file column; a DBI named is not in the dictionary; a "not known yet" point is unanswered |
| `respond` | the response would hand back an undecided row (mapping response) or an empty delivery column (delivery response) |

## 5. What passes between a requester and this project

**The request** (requester → here): `r12-columns.csv`, copied by a person to `requests/<requester>/<request>/inputs/`.

| Column | Meaning |
|---|---|
| `source_column_id` | the requester's own identifier for the column; opaque here, copied back in every answer |
| `source_id` | the requester's identifier for the table; opaque |
| `r12_table`, `r12_column` | the R12 names |
| `data_type` | as the requester knows it |
| `mappings` | what reads it, in the requester's own terms (mappings, reports, OLAP objects) |

These are exactly the columns POC-Inf2PySpark's `hcm-request` writes today, so that project changes nothing. Whether to rename the last column to something neutral is open question 2.

**The mapping response** (here → requester), written by `respond --mapping` to `requests/<requester>/<request>/handover/hcm/`: `mapping.md` and `mapping.csv`, with the same columns as today. POC-Inf2PySpark's gate 5 and its `[map:<source_column_id>]` citations read them unchanged.

**The delivery response**, written by `respond --delivery` to the same folder: `extract-design.md` and `delivery.csv` (`source_column_id, fusion_table, fusion_column, extract, block, file, file_column, format, held_from`). It replaces today's `extract-request.md` and `.csv`, which no gate of POC-Inf2PySpark reads. Whether POC-Inf2PySpark's to-be and code move from Fusion names to file columns is that project's decision (open question 4).

## 6. Files and folders

```
knowledge/                       collected and built once per estate; again each Fusion release
  estates/hcm/                   as in POC-Inf2PySpark today, moved here unchanged:
    r12/  fusion/                R12 and Fusion metadata; fusion/ gains dbi-export.csv and extract-definitions/
    evidence/                    anything the HCM team has, in any text form
    ref/                         downloaded Oracle documents (git-ignored)
    queries/                     the SQL and templates (gains fusion-dbi.sql and the CSV conventions template)
    history.csv  csv-conventions.csv
  kb/hcm/                        built by the jar: fusion/columns.csv (import-fusion), fusion/dbi-index.csv (import-dbi)
requests/<requester>/<request>/  one folder per request (was hcm/<group>/)
  inputs/r12-columns.csv         the request, copied by a person
  inputs/answers/                answers to open questions
  mapping.md  mapping.csv  join-paths.csv  evidence.csv  evidence-ref.csv (git-ignored)
  dbi.csv                        stage 4
  extract-design.md  extract-design.csv
  parts/  checks/
  handover/hcm/                  the mapping response and the delivery response, to give back
master/decisions.csv             every decision of the HCM team, once per R12 column, all requesters
```

`<requester>` is a short name agreed per requester: `inf2py-infa` and `inf2py-odi` for the two POC-Inf2PySpark teams. Putting it in the path ends a clash that exists today: an Informatica group and an ODI group with the same name would share `hcm/<group>/`.

## 7. Moving step 4 out of POC-Inf2PySpark

The carve-out comes **before** any new stage is built, so the new project starts from something that works.

| # | Step | Who | Done when |
|---|---|---|---|
| C1 | **Freeze step 4 in POC-Inf2PySpark.** No step-4 work there until C5 | Operator | Said in its sprint status |
| C2 | **Create the repository**, install the same BMAD version, and add Mary's menu entry for stage 2 (was M4) | Operator | The new repository builds an empty jar |
| C3 | **Copy, don't move** (table below). Rename `hcm/<group>/` to `requests/<requester>/<group>/` and `hcm/master/` to `master/` | Build | Every file listed is in the new repository |
| C4 | **Prove parity.** In the new repository, run gate `map` and `respond --mapping` on the three carried-over requests (`job-d`, `wf-nightly-sales`, `account-d`). The handed-back `mapping.csv` files are byte-identical to today's. `mapping.md` differs only in its link paths. Then copy each response into its POC-Inf2PySpark group: gate 5 still passes | Build, Operator | All three requests pass; gate 5 passes on all three tool groups |
| C5 | **Cut over in POC-Inf2PySpark**, through its correct-course workflow: delete what moved; keep `hcm-request` and gate 5; step 4 becomes "send the request, wait for the response"; update its README, migration plan (sections 2, 4, 5), PRD (FR-15 to FR-18) and spine (AD-17, AD-15's step 4) | Build, through `bmad-correct-course` | Its full test run passes; no file there names `hcm/<group>/` except as history |
| C6 | **Unfreeze.** Step 4 work happens only in the new repository from now on | Operator | — |

**What is copied, and what stays:**

| Today in POC-Inf2PySpark | In the new project | Stays in POC-Inf2PySpark |
|---|---|---|
| `src/main/java/inf2py/hcm/` (`HcmFiles`, `ImportFusionCommand`, `Inputs`, `ResponseCommand`) | the jar's `hcm` package | `RequestCommand` (`hcm-request`): it reads the tool's slice |
| `Checks.stepFour` and its helpers in `gate/Checks.java` | the `map` gate | gate 5's `hcm_mapping_missing`, `hcm_mapping_stale` and `[map:]` checks |
| `core/Quotes`, `Cli`, `Command`, `Options`, `Text`, `UsageException`, `Layout` (HCM paths only); `in/kb/CsvReader`, `out/CsvWriter`; `gate/GateCommand`, `Records`, `Questions`, `Cites`, `GroupFolder`, `AssembleDocCommand`, `AuditCommand` | copied, then trimmed to what the HCM side uses | the originals, unchanged |
| `HcmTest`, `QuotesTest`, and the parts of `CsvTest` and `GateTest` they rely on | the new test suite | `StepFiveGateTest` and the rest |
| `hcm/job-d/`, `hcm/wf-nightly-sales/`, `hcm/account-d/`, `hcm/master/decisions.csv` | `requests/inf2py-infa/job-d/`, `requests/inf2py-infa/wf-nightly-sales/`, `requests/inf2py-odi/account-d/`, `master/decisions.csv` | the tool groups' `handover/` and `inputs/hcm/` copies |
| `knowledge/estates/hcm/` (all of it) | `knowledge/estates/hcm/` | nothing |
| `skills/migration-hcm-mapping/`, `.github/agents/migration-hcm-table.agent.md`, Mary's M4 in `_bmad/custom/bmad-agent-analyst.toml` | the stage-2 skill, its helper agent, Mary's menu | nothing (M4 removed) |
| the conventions the skill relies on (`skills/migration-conventions.md`: citations, open questions, answers) | a trimmed copy for this project | the original |
| `docs/hcm-step-4-where-everything-comes-from.md`, `docs/reference/r12-to-fusion-mapping-agent.md` | `docs/` | the design note stays too, as a reference (open question 6) |

## 8. What is done once, and what repeats

| How often | Work |
|---|---|
| **Once per estate**, and again after each Fusion release | Collect · `import-fusion` · `import-dbi` |
| **Once per R12 column**, whatever the requester | The mapping decision |
| **Once per request** | Take · map the new columns · decide · DBI lookup · extract design · confirm · respond |
| **As often as needed** | Review · audit |

## 9. After phase 1

| Item | Why |
|---|---|
| Reconciliation (note, section 13) | Proves the extract carries the same data as R12, beside the data, pass or fail only. Needs a mock conversion in a test environment |
| Generated extract definition XML and CSV template (note, section 11) | Saves the HCM team the build. The note itself calls it an experiment; the design and a build checklist come first |
| Draft fast formulas for "no DBI" rows | Only once the extract team decides to derive such columns |
| Release re-check | After each quarterly Fusion release: re-import the column list and the DBI dictionary, and list every decided row whose table, column or DBI changed |
| History per field (note, section 12) | Full, snapshot or current per field, for requesters that are reports rather than code migrations |

## 10. What we need from others

| Ask | From | Unlocks | Without it |
|---|---|---|---|
| The three needed files (R12 columns, Fusion columns, release) | R12 DBA, Fusion technical team | Stage 2 on real data | Test requests only |
| The DBI dictionary export | Fusion technical team | Stage 4 | No DBI lookup: stage 5 can name only Fusion columns |
| A sample export of an existing extract definition | HCM team | Reading existing extracts (stage 5 reuse) | Reuse is listed by hand |
| The CSV conventions | Data engineering, HCM team | Stage 5's file layout | The design stops at blocks |
| A second requester and its first request | Its owner (open question 3) | Proof that the project is not tied to POC-Inf2PySpark | Phase 1 proves it with POC-Inf2PySpark only |

## 11. Risks

| Risk | Why it matters | What limits it |
|---|---|---|
| The carve-out breaks a POC-Inf2PySpark group | Its to-be and gate 5 rest on the returned mapping | Copy before delete; parity check C4 on all three groups; the request and response files keep their columns |
| A route SQL the jar cannot read | No DBI for a column, or a wrong one | The jar lists what it cannot read for a person and never guesses; gate `dbi` fails on any unresolved exception |
| A decision made for one requester is wrong for another | The Fusion column is the same, but the rows or history needed may differ | Decisions are per R12 column (stage 1 to 3). Rows, history and DBI choice are per request (stages 4 and 5) |
| The two copies of the core code drift | A fix in one is missing in the other | The copy is small and only what the HCM side uses; a fix to `Quotes` is noted in both build reports |
| Oracle text leaks into a committed file | Licence and governance | `ref/` and `evidence-ref.csv` stay git-ignored; the pack names the document and section, never its words |

## 12. Open decisions

1. **The project's name and where its repository lives.** Working name POC-R12-2-FusionHCM, beside the other projects in `~/office-work/`.
2. **Request columns.** Keep `mappings` (no change to POC-Inf2PySpark), or rename it `used_by` in both projects?
3. **The second requester.** Which one, and when: a report inventory (the note's ~8,000 columns) or POC-OBIEE-2-PBI?
4. **Does POC-Inf2PySpark's code read file columns** (`delivery.csv`) once they exist, or keep Fusion table and column names? This is that project's decision.
5. **Existing extract definitions:** can the HCM team give one exported XML, so the jar's reader is written from a real file and not from a guess at its schema?
6. **The design note:** move it here and leave a pointer, or keep a copy in both?
7. **Git history:** start the new repository fresh, or carry the HCM files' history over?
8. **Legislations:** the note's DBI query keeps only legislation `GB` and global user entities. Which legislations are in scope?
