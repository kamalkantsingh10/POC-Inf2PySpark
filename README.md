# POC-Inf2PySpark

Migrates Informatica PowerCenter and ODI 12c mappings to PySpark on Microsoft Fabric / Synapse, reading Oracle Fusion HCM in place of E-Business Suite R12.

1. A Java jar reads the XML exports once into a **Knowledge Base**, which is loaded into one **SQLite database** per tool.
2. Agent workflows take one group of mappings step by step: handout, confirmation, as-is, to-be, design, code. Each queries its own slice with SQL.
3. The **R12 to Fusion HCM mapping is made in a separate project**. This one sends it the R12 columns a group reads, and takes the mapping it returns as an input of the to-be.

The project was rebooted on 2026-12-16. The current plan is in `Documents/planning-artifacts/`: `brief.md`, `prd.md`, `architecture.md`, `epics.md`. The first plan, with its build report, is in `Documents/archive/2026-11-26/`.

Built so far: both extractors, slices and packets, the database and `sql`, the gates and workflows of steps 1, 2, 3 and 5.

## What you need

- A JDK 11 or later (`java` and `javac` on the path). No Maven, Gradle or downloaded library.
- Python 3.8 or later with its built-in `sqlite3`, for `tools/kb.py`. Nothing is installed with `pip`. Check with `python -c "import sqlite3"`. The commands below say `python`; where only `python3` exists, use that.
- The jars run on any Java 11+ runtime. They never use the network.

## Build the jars

```bash
./build.sh            # Linux / macOS: compiles, builds the three jars, runs every test
build.cmd             # Windows (written, not yet tested on Windows)
```

This writes:

| Jar | Commands |
|---|---|
| `build/inf2py-infa.jar` | `extract`, `slice`, `find` for Informatica PowerCenter |
| `build/inf2py-odi.jar` | `extract`, `slice`, `find` for ODI 12c |
| `build/inf2py-common.jar` | `gate`, `find`, `assemble-doc`, `audit`, `hcm-request` |

And one Python tool, `tools/kb.py`: `load` and `sql` (step 4 below).

Other build targets:

```bash
./build.sh jars            # build the jars without running the tests
./build.sh test <text>     # run only tests whose name contains <text>
./build.sh confirm-infa    # write Documents/implementation-artifacts/kb-confirmation-infa.md
./build.sh confirm-odi     # write Documents/implementation-artifacts/kb-confirmation-odi.md
./build.sh skills          # copy the agent workflows of skills/ to .agents/skills/ (edit them only under skills/)
```

## Folders: one for the knowledge, one per team

```
knowledge/                   built once, before any group starts; then left alone
  raw-inputs/
    infa/                    every PowerCenter file handed over (XML exports, .prm files), in any sub-folders
    odi/                     every ODI Smart Export file handed over, in any sub-folders
  csv/                       git-ignored: rebuild it with extract
    infa/  odi/              the CSV tables extract writes
  kb/                        git-ignored: rebuild it with tools/kb.py load
    infa.sqlite              the Informatica Knowledge Base, the database you query
    odi.sqlite               the ODI Knowledge Base

infa/<group>/                the Informatica team: one folder per group
odi/<group>/                 the ODI team: one folder per group
```

There is one dump per tool. A group is a set of mappings taken out of a dump.

**The HCM mapping goes out and comes back by hand.** No command here reads the HCM project's folders:

| When | What | File |
|---|---|---|
| after gate 3 (or gate 2, to start early) | `hcm-request <tool>/<group>` writes the R12 columns the group reads; a person gives the file to the HCM project | `<tool>/<group>/handover/r12-columns.csv` |
| before the to-be | a person copies the returned mapping in | `<tool>/<group>/inputs/hcm/mapping.csv`, with `mapping.md` (the same in words) |

`mapping.csv` needs at least the columns `source_column_id, fusion_table, fusion_column, decision, correct_fusion_table, correct_fusion_column`. Gate 5 fails while it is missing, lacks one of them, or does not hold every column of the group's R12 list as it is now (so a handout corrected after the request means a new request).

## Inputs

Every input is a file someone hands over; neither the jars nor the agents connect to Informatica, ODI, R12, Fusion or Azure.

**Needed now (Epics 1 and 2, the Knowledge Base):**

| Input | Where it goes | How to get it |
|---|---|---|
| The full PowerCenter repository export: every folder, with dependencies, as XML | `knowledge/raw-inputs/infa/` | Repository Manager → Export Objects, or `pmrep objectexport -i <list> -m -s -b -r` (archived migration plan, section 5) |
| The PowerCenter parameter files (`.prm`) the sessions use | `knowledge/raw-inputs/infa/parameters/` | Copied from the Integration Service host; they are not in the repository |
| The full ODI 12c export: work repository (projects, models, mappings, packages, scenarios, load plans, knowledge modules, variables) and master repository (topology) | `knowledge/raw-inputs/odi/` | ODI Studio → Export the Work Repository and Export the Master Repository, **without cipher data** |

Leave passwords out of the exports where the tool allows it. Any credential or cipher text that does arrive is withheld by the jars and never written.

**Needed for each group:**

| Input | Where it goes | Step | Who provides it |
|---|---|---|---|
| The choice of a group (which mappings to take) | `<tool>/<group>/` | 1 | Operator |
| Confirmations and corrections of the source-to-target handout | recorded by Mary | 3 | Owner of the group's workflows |
| **The R12 to Fusion HCM mapping** of the group's columns | `<tool>/<group>/inputs/hcm/` | 5, to-be | The HCM project |
| Anything the export does not hold that a step asks for: stored procedure code, custom knowledge module SQL, a missing mapping, a sequence definition | `<tool>/<group>/inputs/supplied/` | 2 to 7 | Operator |
| Answers to open questions | `<tool>/<group>/inputs/answers/<output>.answers.md` | every step | Operator or the person named in the question |

No step goes on while one of its open questions has no answer: missing material is asked for, never guessed.

## Step 1: put the exports in the knowledge folder

Everything Informatica goes under `knowledge/raw-inputs/infa/`, everything ODI under `knowledge/raw-inputs/odi/`, in any sub-folders. Each is extracted as one whole, so every row identifier starts with `infa::` or `odi::`.

- **Informatica:** the PowerCenter XML exports (`.xml`), with parameter files (`.prm`) in `parameters/`.
- **ODI:** the Smart Export XML files (`SunopsisExport`), in any sub-folders.

**ODI: export what the load plans run, not just the load plans.** A load plan does not name mappings. Each run-scenario step names a scenario and its version, and the scenario names the mapping or package it was generated from. The extractor follows that chain (load plan step → scenario → package or mapping → package steps → mappings), so every link must be in the export:

| Export | Why |
|---|---|
| The load plans (`LP_*.xml`) | The run order, serial and parallel branches, restart and exception settings |
| **The scenarios the load plans and packages run** | The link from a step to what it runs. Without one, the step leads nowhere |
| The projects holding those packages and mappings | The logic itself |
| The models of every datastore they read or write, and the master repository (topology) | Tables, columns, keys, schemas |

**Export from one repository where you can.** ODI's internal numbers are unique only inside one repository. If the files come from more than one (say development and production), the extractor resolves each number through the file's own cross-references. Where those do not settle it, it reports the number rather than guess.

A step whose scenario is not exported becomes an `unresolved_reference` row in `errors.csv`, naming the scenario and version to ask for. Version `-1` means "the latest". It is followed only when the export holds one version of that scenario. With several versions it is reported, because the export does not say which one is the latest. `knowledge/csv/odi` has one such row: its `Test Load Plan` runs scenario `TEST_PACKAGE` version `001`, which the public sample does not include. That is why the phase-1 ODI group is a mapping, not a load plan (decision D74).

Other files (such as `LICENSE`) are skipped and listed in the manifest.

## Step 2: extract the Knowledge Base

Run from the project root:

```bash
java -jar build/inf2py-infa.jar extract knowledge/raw-inputs/infa
java -jar build/inf2py-odi.jar  extract knowledge/raw-inputs/odi
```

The Knowledge Base is written to `knowledge/csv/<tool>/` (git-ignored). Options:

| Option | Meaning |
|---|---|
| `--out <folder>` | write somewhere else than `knowledge/csv/<tool>/`; refused if the folder is inside the estate |
| `--timestamp <value>` | the time written in `manifest.csv`; give a fixed value to get byte-identical reruns |

The command prints one summary line, for example:

```
extract infa-sample: read 2 files, skipped 1, 1451 rows, 4 not-read rows, 7 errors -> knowledge/csv/infa
```

Exit codes:

| Code | Meaning |
|---|---|
| `0` | done, no errors |
| `2` | wrong command line, or the output folder is not empty and was not written by these jars; nothing is written |
| `3` | done, with rows in `errors.csv`; read them before using the Knowledge Base |

Rerunning `extract` into the same folder replaces its own files and leaves anything else there alone.

For large exports, give Java more memory, as each file is read whole:

```bash
java -Xmx4g -jar build/inf2py-infa.jar extract knowledge/raw-inputs/<tool>
```

## Step 3: read what was extracted

Start with these files in `knowledge/csv/<tool>/`:

| File | What it tells you |
|---|---|
| `schema_tables.csv` | every table: what it holds, what one row means, its key and layer |
| `schema.csv` | every column: its meaning and what it refers to |
| `manifest.csv` | jar, version, time, source files with their SHA-256, source versions, row counts |
| `coverage.csv` | per object type: how many the export holds and how many rows were written |
| `errors.csv` | what should have been captured and was not (bad XML, unresolved references, duplicates, lineage breaks) |
| `unparsed.csv` | what is in the export and was not read, with counts |

The shared tables, the same for both tools, are `objects`, `dependencies`, `entities`, `target_columns`, `source_columns` and `column_lineage`.

Credentials and cipher text are never written: the value is left empty and the row's `withheld` column is `true`.

## Step 4: query it with SQL

Nobody queries the CSV files. `tools/kb.py` loads a Knowledge Base or a slice into a SQLite database (`knowledge/kb/<tool>.sqlite`, or beside the slice) and runs one read-only `SELECT`:

```bash
python tools/kb.py sql knowledge/csv/infa "SELECT name, rows FROM kb_tables WHERE rows > 0" --step 1
python tools/kb.py sql knowledge/csv/infa "SELECT column_name, meaning, ref_table, note FROM schema WHERE table_name = 'column_lineage'" --step 1
python tools/kb.py sql infa/wf-nightly-sales/slice/5 "SELECT hop, from_object_id, expression FROM column_lineage WHERE target_column_id = 'infa::tcol::SALES_DW.DIM_CUSTOMER.EMAIL' ORDER BY CAST(hop AS INTEGER)"
```

- It loads the database by itself when it is missing or the CSV files changed. `python tools/kb.py load <folder>` does only that.
- A row identifier prints as its citation, `[kb:...]`. 50 rows are printed (`--limit`), long values are cut (`--full`), and the count is always of all rows.
- A whole Knowledge Base needs `--step 1`: every other step queries its own slice.
- In a slice, the table `hcm_mapping` is the group's returned HCM mapping, ready to join.
- `python tools/kb.py --help` lists the tables the loader adds. Any SQLite program opens the `.sqlite` files too.

The jars still write and read the CSV files (the gates and `slice` do); their `find` command stays as a fallback for a machine without Python.

## Step 5: cut a slice for a group

Each agent step works on a **slice**: only the group's rows, cut into units of work with one packet each. The group is the mappings listed in `<tool>/<group>/data/group.csv` (one column, `mapping_id`).

```bash
java -jar build/inf2py-infa.jar slice knowledge/csv/infa --step 2 --group infa/wf-nightly-sales
java -jar build/inf2py-odi.jar  slice knowledge/csv/odi  --step 2 --group odi/account-d
```

This writes `<tool>/<group>/slice/<step>/`: the Knowledge Base's tables with the group's rows only, `group_members.csv` (why each object is in), `units.csv` and `packets/0001.txt`, ... (everything about one unit, each fact with its citation, at most 100,000 characters; `--packet-limit` changes it). Step 4's slice (`--step 4 --r12-list <tool>/<group>/data/r12-list.csv`) holds the R12 columns the group reads; `hcm-request` writes the hand-over file from it; `--rows <csv>` takes named rows. Steps 1 to 5 and 6-design can be cut in this version. Re-cutting on unchanged input writes the same bytes. Exit code `3` means a selected row was not found or a packet is over the limit (see the slice's `errors.csv`).

## Step 6: run the agent steps in Copilot

Each migration step is a workflow on an existing BMAD agent's menu in GitHub Copilot (agent mode). Start each one by hand; starting the next step is the approval of the last.

| Agent | Menu | Step | Writes (in `<tool>/<group>/` unless said) |
|---|---|---|---|
| Mary | M1 | 1 Pick a group: you give the list of mappings and a name; Mary records it and never proposes one | `data/group.csv`, `groups.md` |
| Mary | M2 | 2 Source-to-target handout | `handout.md`, `data/handout.csv`, `data/r12-list.csv` |
| Mary | M3 | 3 Record the owner's confirmation | `data/handout-confirmations.csv` |
| a person | | 4 The HCM mapping, made in the HCM project: send the request, copy the result in | `handover/r12-columns.csv`, `inputs/hcm/` |
| Winston | W5, W6 | 5 As-is, to-be | `as-is.md`, `to-be.md`, `data/as-is-not-described.csv`, `data/to-be.csv` |
| every agent | MV | Review an output, in a new chat | `checks/<output>.review.csv` |

**A group folder** looks like this. Open the four documents at the top; the folders are what you put things into, or what the agents and the jar use:

```
infa/wf-nightly-sales/
  groups.md  handout.md  as-is.md  to-be.md    the documents: read them, send them on
  source-to-target.csv                          the handout as a mapping sheet, one row per source and target column (open in Excel)
  inputs/      what people hand over for the group:
    supplied/    files you hand over: the owner's response, a stored procedure's code, a parameter file
    answers/     answers to the open questions (groups.answers.md, handout.answers.md, ...)
    hcm/         the mapping the HCM project returned: read mapping.md
  handover/    r12-columns.csv: what you give the HCM project (written by hcm-request)
  questions/   the open questions of a CSV output (handout-confirmations.questions.md)
  data/        the same content as data, for the gates and the next steps (handout.csv, r12-list.csv, ...)
  parts/       what the agents write the documents from (you never need to open these)
  checks/      gate findings (gate-<step>.csv: only a header means passed), gate records, reviews, audit.csv
  slice/       each step's share of the Knowledge Base, cut again when needed
```

**When to open which folder:**

| When you want to ... | Open |
|---|---|
| read what a step produced, or send it to someone (the owner, a developer) | the documents at the top: `groups.md`, `handout.md`, `as-is.md`, `to-be.md` |
| filter or sort the source-to-target mapping in a spreadsheet: which target column comes from which source column, its types, kind, rule and the owner's verdict | `source-to-target.csv` (written by `assemble-doc` with the handout; never edit it) |
| see what needs the owner's decision (behaviour fully described that may be wrong or cannot be copied as it is) | the handout's `## Findings for the owner` section, and `data/findings.csv`; the owner's verdicts in `data/finding-verdicts.csv` after step 3 |
| see which questions are open, and what is asked | the `## Open questions` section at the end of the document (for step 3: `questions/handout-confirmations.questions.md`) |
| check an answer you gave, or what the owner's correction says | `inputs/answers/<output>.answers.md` |
| give a file a question asks for (procedure code, a `.prm` file), or save the owner's reply to the handout | `inputs/supplied/`: put the file there and tell the agent its name |
| know whether a step passed, and if not why | `checks/gate-<step>.csv`: only a header means passed; otherwise one row per problem, with the file and row it concerns |
| see every step at once (passed, changed since, failed, not reached) | `checks/audit.csv`, after `audit` |
| see what a review found, and whether a document counts as reviewed | `checks/<output>.review.csv` |
| look a line up by id, filter or sort (in a spreadsheet), or hand rows to another tool | `data/`: `handout.csv` (one row per handout line), `r12-list.csv` (every source column read), `handout-confirmations.csv`, `to-be.csv` |
| see which mappings make up the group | `data/group.csv` |
| find what the agent read for a unit of work, or why an object is in the group | `slice/<step>/packets/` and `slice/<step>/group_members.csv` (never edit: cut again with `slice`) |
| find which piece of a document a gate finding points at | `parts/<output>/`, the part named in the finding (normally never: the agents write these) |

**`source-to-target.csv`** has one row per source column of each handout line: `line_id, mapping, target_table, target_column, target_type, kind, source_table, source_column, source_type, through, rule, description, also_depends_on, sql_override, confirmation, owner_note, lineage`. `description` is the rule in plain words; `also_depends_on` lists the other tables and columns that decide the value or which rows reach it (lookup tables, filter, join, router and group-by columns); `sql_override` names the SQL override item that fills the column; `lineage` is the whole path from the source column to the target, every port and transformation, with each expression where it is applied, through mapplets too. It is rebuilt with the handout, so it never differs from it.

You only ever **write** into `inputs/` (a supplied file, or the returned HCM mapping). Answers go in the chat, and the agent records them; everything else is written by the agents and the jar.


Each workflow checks the previous step's record, cuts its own slice, works one unit at a time, writes parts that `assemble-doc` joins, raises open questions instead of guessing, and ends with its gate:

```bash
java -jar build/inf2py-common.jar gate 2 infa/wf-nightly-sales          # check a step and record it
java -jar build/inf2py-common.jar gate --check 2 infa/wf-nightly-sales  # is the record still valid?
java -jar build/inf2py-common.jar assemble-doc infa/wf-nightly-sales/handout.md
java -jar build/inf2py-common.jar audit infa/wf-nightly-sales           # every step: passed, changed since, failed, not reached
```

**Sub-agents (decisions D121, D123).** The agents hand one unit at a time to helper agents in `.github/agents/` (hidden from the agent picker), each with a fresh context, and keep only what they return:

| Helper | Used by | Does |
|---|---|---|
| `migration-handout-unit` | Mary, step 2 | drafts one mapping's handout part in the table layout and returns its lines |
| `migration-flow-check` | Mary, step 2 | the deep pass over one mapping's whole flow: descriptions, depends-on, corrections, findings, questions |
| `migration-as-is-unit` | Winston, step 5 | writes one unit's as-is part (a mapping, mapplet or workflow) and returns the rows left out and its questions |
| `migration-quote-check` | Mary step 2, Winston step 5 | checks one part against its packet: every quote character for character, every citation |

A helper never answers a question and never writes `data/`, `questions/`, `checks/` or anything under `inputs/`; the calling agent checks what it returns, writes the files and gates as usual. Turn sub-agents on once:

- **VS Code:** in the chat's *Configure Tools*, tick **Run Subagent** (the `agent` tool) for the BMAD agents. If custom agents cannot be called as sub-agents, turn on the setting `chat.customAgentInSubagent.enabled` (it was needed up to v1.109; current documentation no longer mentions it).
- **JetBrains:** Settings > Chat > **Enable Subagent** (custom agents are in public preview there).
- The BMAD agent files in `.github/agents/` are left as the installer wrote them: with no `tools` or `agents` field they may call every agent, using the tools ticked in the picker. Adding a `tools:` line would limit them to the tools it lists.

Without sub-agents, Mary does the deep pass herself; the gates are the same either way.

**Steps 2 and 3, as the Operator** (the full sub-steps are in the archived migration plan, section 2):

1. Start "Source-to-target handout" (M2). Mary writes `handout.md` and raises open questions.
2. Answer the questions **in the chat**, or put a requested file (procedure code, parameter file) in `inputs/supplied/` and name it. Mary records your words and gates again.
3. Send `handout.md` to the owner of the workflows, asking them to check each line **and to give a verdict on each finding** (its "Findings for the owner" section): keep, change (and how), or decide in the design (and by whom). Save their reply **as a file** in `inputs/supplied/`, word for word (a reply pasted in the chat is not enough: the confirmations and verdicts must cite it).
4. Start "Record handout confirmation" (M3). Mary marks each line confirmed, corrected or open. Get each open line answered by the person named, in the chat or as a file.
5. When gate 3 passes, the as-is can start. For the HCM mapping, cut slice 4, run `java -jar build/inf2py-common.jar hcm-request <tool>/<group>` and give `handover/r12-columns.csv` to the HCM project (after gate 2 already, to let it start early). The to-be starts when the mapping is back in `inputs/hcm/`.

A step does not pass while one of its questions is open. Answers are recorded in `inputs/answers/<output>.answers.md`, only from what a person says.

The test runs are in `infa/wf-nightly-sales/` and `odi/account-d/` (the two phase-1 groups, on public samples) and `infa/job-d/` (a hand-made export on R12 HR tables). Their HCM mappings in `inputs/hcm/` are test data made before the HCM step moved out; links inside them to `knowledge/raw-inputs/hcm/` no longer lead anywhere. Every answer and confirmation in them is test data, marked `TEST`.

## Step 7: confirm the extractor (once per estate type)

```bash
./build.sh confirm-infa
./build.sh confirm-odi
```

Each report compares the export with the Knowledge Base object type by object type, explains every difference, checks byte-identical reruns, and ends with a section where the Operator records the confirmation. `confirm-odi` also checks `~/etl-corpus/checkmate-odi` when that folder exists, and reports it as skipped when it does not.

## Folders

| Folder | What it holds |
|---|---|
| `src/main/java/inf2py/` | the jars' source |
| `src/test/java/inf2py/`, `src/test/fixtures/` | tests and small hand-made test exports |
| `knowledge/raw-inputs/` | the licensed sample exports and the hand-made fixture `infa-r12-fixture` (test data; see `knowledge/raw-inputs/README.md`) |
| `skills/`, `.agents/skills/`, `_bmad/custom/` | the agent workflows (edited in `skills/` only), their copies for Copilot, the agents' menus |
| `infa/`, `odi/` | each tool team's groups, step by step (slices git-ignored) |
| `knowledge/csv/`, `knowledge/kb/` | the CSV tables `extract` writes, and the databases `kb.py` loads from them (git-ignored) |
| `docs/workflow-to-execute.md` | the commands to run, step by step, from raw files to Knowledge Base |
| `tools/` | `kb.py`: the SQLite database and `sql`; its tests |
| `docs/reference/` | the design note for the R12 to Fusion HCM mapping, which the HCM project follows |
| `Documents/planning-artifacts/` | the current plan: brief, PRD, architecture, epics; `hcm-carve-out/` is the plan for the HCM project |
| `Documents/implementation-artifacts/` | sprint status, the extractor confirmation reports |
| `Documents/archive/2026-11-26/` | the first plan and its build report |
