# POC-Inf2PySpark

Migrates Informatica PowerCenter and ODI 12c mappings to PySpark on Microsoft Fabric / Synapse. First a Knowledge Base (CSV tables with schema files) is built once from the XML exports by a Java jar; agent workflows then work step by step on slices of it. The plan is in `Documents/planning-artifacts/` (migration plan, PRD, architecture spine, epics).

Built so far: Epics 1 to 5: the Informatica and ODI extractors, slices and packets, the gates, the HCM mapping, and the agent workflows of steps 1 to 5. Progress, decisions and every test run are in `Documents/implementation-artifacts/build-report.md`.

## What you need

- A JDK 11 or later (`java` and `javac` on the path). Nothing else: no Maven, Gradle or downloaded library.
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
| `build/inf2py-common.jar` | `gate`, `find`, `assemble-doc`, `audit`, `hcm-import-fusion`, `hcm-request`, `hcm-response` |

Other build targets:

```bash
./build.sh jars            # build the jars without running the tests
./build.sh test <text>     # run only tests whose name contains <text>
./build.sh confirm-infa    # write Documents/implementation-artifacts/kb-confirmation-infa.md
./build.sh confirm-odi     # write Documents/implementation-artifacts/kb-confirmation-odi.md
./build.sh skills          # copy the agent workflows of skills/ to .agents/skills/ (edit them only under skills/)
```

## Folders: one for the knowledge, one per team

Four folders, and nothing else to look for (decision D129).

```
knowledge/                   collected and built once, before any group starts; then left alone
  estates/
    infa/                    every PowerCenter file handed over (XML exports, .prm files), in any sub-folders
    odi/                     every ODI Smart Export file handed over, in any sub-folders
    hcm/                     every HCM file collected for step 4: R12 and Fusion metadata, rules, golden mappings,
                             settings, reviews, the SQL that produces them (queries/), Oracle documents (ref/, git-ignored)
  kb/
    infa/                    the Informatica Knowledge Base, written by extract (git-ignored: rebuild it with extract)
    odi/                     the ODI Knowledge Base
    hcm/                     the Fusion column list, built from the Fusion export by hcm-import-fusion

infa/<group>/                the Informatica team: one folder per group (steps 1, 2, 3 and 5)
odi/<group>/                 the ODI team: one folder per group (steps 1, 2, 3 and 5)
hcm/<group>/                 the HCM team: one folder per group (step 4)
hcm/master/decisions.csv     every decision the HCM team has made, so no later group asks again
```

There is one dump per tool: everything Informatica in `knowledge/estates/infa/`, everything ODI in `knowledge/estates/odi/`, and one set of HCM files for both. A group is a set of mappings taken out of a dump; it has a folder with the same name under its tool's team and under `hcm/`.

**The three teams hand files to each other by hand.** No command of one team reads another team's folder:

| When | Who runs | It writes | A person copies it to |
|---|---|---|---|
| after gate 2 (better: after gate 3) | the tool's team: `hcm-request <tool>/<group>` | `<tool>/<group>/handover/r12-columns.csv`: the R12 columns the group reads | `hcm/<group>/inputs/r12-columns.csv` |
| after gate 4 | the HCM team: `hcm-response --group hcm/<group>` | `hcm/<group>/handover/hcm/`: `mapping.md` and `mapping.csv` (the mapping, for people and for the tools), `extract-request.md` and `extract-request.csv` (what will be delivered, file by file, once the HCM team has filled it in) | `<tool>/<group>/inputs/hcm/` |

Gate 5 fails while the mapping is not in `inputs/hcm/`, or does not hold every column of the group's R12 list as it is now (so a handout corrected after the request means a new request).

## Inputs

Every input is a file someone hands over; neither the jars nor the agents connect to Informatica, ODI, R12, Fusion or Azure.

**Needed now (Epics 1 and 2, the Knowledge Base):**

| Input | Where it goes | How to get it |
|---|---|---|
| The full PowerCenter repository export: every folder, with dependencies, as XML | `knowledge/estates/infa/` | Repository Manager → Export Objects, or `pmrep objectexport -i <list> -m -s -b -r` (migration plan, section 5) |
| The PowerCenter parameter files (`.prm`) the sessions use | `knowledge/estates/infa/parameters/` | Copied from the Integration Service host; they are not in the repository |
| The full ODI 12c export: work repository (projects, models, mappings, packages, scenarios, load plans, knowledge modules, variables) and master repository (topology) | `knowledge/estates/odi/` | ODI Studio → Export the Work Repository and Export the Master Repository, **without cipher data** |

Leave passwords out of the exports where the tool allows it. Any credential or cipher text that does arrive is withheld by the jars and never written.

**Needed later (the steps of Epics 3 to 7, not built yet):**

| Input | Where it goes | Step | Who provides it |
|---|---|---|---|
| The choice of a group (which mappings and workflows to take first) | `<tool>/<group>/` | 1 | Operator |
| Confirmations and corrections of the source-to-target handout | recorded by Mary | 3 | Owner of the group's workflows |
| The HCM files: R12 and Fusion metadata, the Fusion column list, the HCM team's rules, decisions and reviews (next section) | `knowledge/estates/hcm/` | 4 | R12 DBA, Fusion technical team, HCM team |
| The group's R12 columns, from the tool's team to the HCM team | `hcm/<group>/inputs/r12-columns.csv` | 4 | a person, copying `<tool>/<group>/handover/r12-columns.csv` |
| The group's HCM mapping, from the HCM team back to the tool's team | `<tool>/<group>/inputs/hcm/` | 5 | a person, copying `hcm/<group>/handover/hcm/` |
| Anything the export does not hold that a step asks for: stored procedure code, custom knowledge module SQL, a missing mapping, a sequence definition | `<tool>/<group>/inputs/supplied/` | 2 to 7 | Operator |
| Answers to open questions | `<group folder>/inputs/answers/<output>.answers.md` | every step | Operator or the person named in the question |

No step goes on while one of its open questions has no answer: missing material is asked for, never guessed.

### The HCM files (step 4)

Step 4 finds, for each R12 column a group reads, where it is held in Fusion HCM. **Mary works it from a checklist, as an analyst would for senior colleagues: one column at a time, from every source that can be arranged, ending in one pack the HCM team can decide from quickly.** The tool checks only two things: every Fusion name she writes exists, and every quote she gives is in its source (decision D135). Who does what is in [`docs/hcm-step-4-where-everything-comes-from.md`](docs/hcm-step-4-where-everything-comes-from.md).

Everything collected goes in `knowledge/estates/hcm/`: one set of files for every group of both tools.

**Needed, in a fixed layout** (all from queries we supply, in `knowledge/estates/hcm/queries/`):

| Who | Runs | File |
|---|---|---|
| R12 DBA | `r12-columns.sql` on a read-only account | `r12/columns.csv`: the R12 columns and what each means |
| Fusion technical team | `fusion-columns.sql` as a BI Publisher data model | `fusion/columns-export.csv`: the Fusion columns of your release, the only names that may be used |
| Fusion technical team | the release from *About This Application* | `fusion/release.txt` |

**Sources, in any text form** (none is required; each one missing means more columns marked "unsure"):

| Who | What | Where |
|---|---|---|
| HCM team | The conversion (data migration) mapping, their own mapping notes, design documents, configuration workbooks | `evidence/`, no fixed layout |
| Operator | Oracle guides, HCM Data Loader object documentation, white papers, support notes, downloaded by hand | `ref/` (git-ignored) |
| R12 DBA, Fusion technical team | Flexfield and lookup definitions | `r12/`, `fusion/` |
| Fusion technical team, R12 functional team | **Custom attributes**: extensible flexfields in Fusion, extra and special information types in R12, with what each holds and where it is stored. They decide where R12 custom columns went | `evidence/` |
| Fusion technical team, HCM team | The list of **database items (DBIs)**, and the **extract definitions that exist**: for the extract request | `evidence/` |
| HCM team | From what date Fusion holds history | `history.csv` |

A workbook, PDF or Word file cannot be quoted as it is: save an Oracle web page or a Word file as HTML, a workbook as CSV, a PDF as text (the table is in `knowledge/estates/hcm/queries/README.md`). Every query returns metadata or configuration, never HR data, and nothing in this project connects to R12, Fusion or the web. The HCM Extract itself is built by the HCM team; step 4 gives them the request to build it from (`extract-request.md`).

## Step 1: put the exports in the knowledge folder

Everything Informatica goes under `knowledge/estates/infa/`, everything ODI under `knowledge/estates/odi/`, in any sub-folders. Each is extracted as one whole, so every row identifier starts with `infa::` or `odi::`.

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

A step whose scenario is not exported becomes an `unresolved_reference` row in `errors.csv`, naming the scenario and version to ask for. Version `-1` means "the latest". It is followed only when the export holds one version of that scenario. With several versions it is reported, because the export does not say which one is the latest. `knowledge/kb/odi` has one such row: its `Test Load Plan` runs scenario `TEST_PACKAGE` version `001`, which the public sample does not include. That is why the phase-1 ODI group is a mapping, not a load plan (decision D74).

Other files (such as `LICENSE`) are skipped and listed in the manifest.

## Step 2: extract the Knowledge Base

Run from the project root:

```bash
java -jar build/inf2py-infa.jar extract knowledge/estates/infa
java -jar build/inf2py-odi.jar  extract knowledge/estates/odi
```

The Knowledge Base is written to `knowledge/kb/<tool>/` (git-ignored). Options:

| Option | Meaning |
|---|---|
| `--out <folder>` | write somewhere else than `knowledge/kb/<tool>/`; refused if the folder is inside the estate |
| `--timestamp <value>` | the time written in `manifest.csv`; give a fixed value to get byte-identical reruns |

The command prints one summary line, for example:

```
extract infa-sample: read 2 files, skipped 1, 1451 rows, 4 not-read rows, 7 errors -> knowledge/kb/infa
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
java -Xmx4g -jar build/inf2py-infa.jar extract knowledge/estates/<tool>
```

## Step 3: read what was extracted

Start with these files in `knowledge/kb/<tool>/`:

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

## Step 4: look rows up with `find`

Use `find` instead of opening a large CSV. It prints at most 50 rows, each with a `citation` column ready to copy, then `more: <n>` when more matched. On a whole Knowledge Base it needs `--step 1` (only step 1, picking a group, reads the whole estate); every other step uses `find` on its own slice (next section).

```bash
# by Row identifier
java -jar build/inf2py-infa.jar find knowledge/kb/infa sources --id "infa::source::SALES_DW.CRM_ORA.CUSTOMERS" --step 1

# by name, with * and ? (case is ignored)
java -jar build/inf2py-infa.jar find knowledge/kb/infa targets --name "dim_*" --step 1

# by one column's exact value
java -jar build/inf2py-infa.jar find knowledge/kb/infa column_lineage --where "target_column_id=infa::tcol::SALES_DW.DIM_CUSTOMER.EMAIL" --step 1

# ODI native tables name their objects in their own columns (table_name, col_name, ...): use --where,
# or search every object by name through the shared objects table
java -jar build/inf2py-odi.jar  find knowledge/kb/odi odi_datastores --where "table_name=CUSTOMER_D" --step 1
java -jar build/inf2py-odi.jar  find knowledge/kb/odi objects --name "*CUSTOMER*" --step 1
```

`--name` works on tables that have a `name` column; the shared `objects` table has one for every object of both tools. An unknown table or column makes `find` list the tables or columns that exist and exit with code `2`. Both jars' `find` work on any Knowledge Base.

## Step 5: cut a slice for a group

Each agent step works on a **slice**: only the group's rows, cut into units of work with one packet each. The group is the mappings listed in `<tool>/<group>/data/group.csv` (one column, `mapping_id`).

```bash
java -jar build/inf2py-infa.jar slice knowledge/kb/infa --step 2 --group infa/wf-nightly-sales
java -jar build/inf2py-odi.jar  slice knowledge/kb/odi  --step 2 --group odi/account-d
```

This writes `<tool>/<group>/slice/<step>/`: the Knowledge Base's tables with the group's rows only, `group_members.csv` (why each object is in), `units.csv` and `packets/0001.txt`, ... (everything about one unit, each fact with its citation, at most 100,000 characters; `--packet-limit` changes it). Step 4's slice (`--step 4 --r12-list <tool>/<group>/data/r12-list.csv`) holds the R12 columns the group reads; `hcm-request` writes the hand-over file from it; `--rows <csv>` takes named rows. Steps 1 to 5 and 6-design can be cut in this version. Re-cutting on unchanged input writes the same bytes. Exit code `3` means a selected row was not found or a packet is over the limit (see the slice's `errors.csv`).

## Step 6: run the agent steps in Copilot

Each migration step is a workflow on an existing BMAD agent's menu in GitHub Copilot (agent mode). Start each one by hand; starting the next step is the approval of the last.

| Agent | Menu | Step | Writes (in `<tool>/<group>/` unless said) |
|---|---|---|---|
| Mary | M1 | 1 Pick a group: you give the list of mappings and a name; Mary records it and never proposes one | `data/group.csv`, `groups.md` |
| Mary | M2 | 2 Source-to-target handout | `handout.md`, `data/handout.csv`, `data/r12-list.csv` |
| Mary | M3 | 3 Record the owner's confirmation | `data/handout-confirmations.csv` |
| Mary | M4 | 4 HCM mapping, in the HCM team's folder: a checklist, one R12 column at a time, from every source there is | `hcm/<group>/mapping.md`, `mapping.csv`, `join-paths.csv`, `evidence.csv`, then `hcm/<group>/handover/hcm/` |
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
    hcm/         the HCM team's mapping for the group, copied from hcm/<group>/handover/hcm/: read mapping.md
  handover/    r12-columns.csv: what you give the HCM team (written by hcm-request)
  questions/   the open questions of a CSV output (handout-confirmations.questions.md)
  data/        the same content as data, for the gates and the next steps (handout.csv, r12-list.csv, ...)
  parts/       what the agents write the documents from (you never need to open these)
  checks/      gate findings (gate-<step>.csv: only a header means passed), gate records, reviews, audit.csv
  slice/       each step's share of the Knowledge Base, cut again when needed
```

The HCM team's folder for the same group:

```
hcm/wf-nightly-sales/
  mapping.md                 the pack: read this (assembled from parts/mapping/, written by Mary)
  mapping.csv                the one sheet: Mary's proposal, and the HCM team's decision beside it
  join-paths.csv             which Fusion tables hold each old table, and how they join
  extract-request.md, .csv   what the group needs delivered from Fusion: for whoever builds the HCM Extract
  evidence.csv               every passage quoted, with its file
  inputs/r12-columns.csv     the R12 columns to map, copied from the tool team's handover/
  handover/hcm/              mapping.md and mapping.csv, to give back (written by hcm-response)
  checks/                    gate 4's findings and record
```

**When to open which folder:**

| When you want to ... | Open |
|---|---|
| read what a step produced, or send it to someone (the owner, the HCM team, a developer) | the documents at the top: `groups.md`, `handout.md`, `as-is.md`, `to-be.md` |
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

You only ever **write** into `inputs/` (a supplied file, or the other team's hand-over). Answers go in the chat, and the agent records them; everything else is written by the agents and the jar.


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
| `migration-hcm-table` | Mary, step 4 | one R12 table: its join path and a proposed row for each column, from every source |

A helper never answers a question and never writes `data/`, `questions/`, `checks/` or anything under `inputs/`; the calling agent checks what it returns, writes the files and gates as usual. Turn sub-agents on once:

- **VS Code:** in the chat's *Configure Tools*, tick **Run Subagent** (the `agent` tool) for the BMAD agents. If custom agents cannot be called as sub-agents, turn on the setting `chat.customAgentInSubagent.enabled` (it was needed up to v1.109; current documentation no longer mentions it).
- **JetBrains:** Settings > Chat > **Enable Subagent** (custom agents are in public preview there).
- The BMAD agent files in `.github/agents/` are left as the installer wrote them: with no `tools` or `agents` field they may call every agent, using the tools ticked in the picker. Adding a `tools:` line would limit them to the tools it lists.

Without sub-agents, Mary does the deep pass herself; the gates are the same either way.

**Steps 2 and 3, as the Operator** (the full sub-steps, with who does what, are in the migration plan, section 2, "The handout and its confirmation, sub-step by sub-step"):

1. Start "Source-to-target handout" (M2). Mary writes `handout.md` and raises open questions.
2. Answer the questions **in the chat**, or put a requested file (procedure code, parameter file) in `inputs/supplied/` and name it. Mary records your words and gates again.
3. Send `handout.md` to the owner of the workflows, asking them to check each line **and to give a verdict on each finding** (its "Findings for the owner" section): keep, change (and how), or decide in the design (and by whom). Save their reply **as a file** in `inputs/supplied/`, word for word (a reply pasted in the chat is not enough: the confirmations and verdicts must cite it).
4. Start "Record handout confirmation" (M3). Mary marks each line confirmed, corrected or open. Get each open line answered by the person named, in the chat or as a file.
5. When gate 3 passes, the as-is can start. For step 4, run `java -jar build/inf2py-common.jar hcm-request <tool>/<group>` and give `handover/r12-columns.csv` to the HCM team (it may already be given after gate 2, to let them start early).

**Step 4, as the HCM team:**

1. Collect what you can (see "The HCM files" above), then once: `java -jar build/inf2py-common.jar hcm-import-fusion`.
2. Copy the tool team's request to `hcm/<group>/inputs/r12-columns.csv` and start "HCM mapping" (M4). Mary first tells you which sources she has, which she cannot read and which are missing.
3. Read `hcm/<group>/mapping.md`. It starts with the rows that need your judgement, each with the source quoted and linked.
4. Open `hcm/<group>/mapping.csv` in Excel and fill the `decision` column (`ok` or `change`), the correct table and column for a change, and your name. Give it back to Mary.
4a. To build the HCM Extract, read `hcm/<group>/extract-request.md`: it lists every Fusion column the group needs, block by block, with the rows and the links between blocks, and what is still to be agreed. Fill the delivery columns of `extract-request.csv` (database item, extract, block, file, column in the file).
5. Mary records your decisions, runs `gate 4 hcm/<group>` and `hcm-response --group hcm/<group>`, and tells you to give `hcm/<group>/handover/hcm/` to the tool's team, who copy it as `<tool>/<group>/inputs/hcm/` before the to-be.

A step does not pass while one of its questions is open. Answers are recorded in `inputs/answers/<output>.answers.md`, only from what a person says. Step 4's inputs come from people: see "The HCM inputs" above and `knowledge/estates/hcm/queries/README.md`.

The test runs are in `infa/wf-nightly-sales/` and `odi/account-d/` (the two phase-1 groups, on public samples) and `infa/job-d/` (a hand-made export on R12 HR tables), with their step 4 in `hcm/<group>/`. **To see a real-looking HCM mapping, open [`hcm/job-d/mapping.md`](hcm/job-d/mapping.md)**: it has renamed tables, joins, a split, columns with no equivalent and columns out of scope; the two sample groups map each table to itself; every answer and confirmation in them is test data, marked `TEST`.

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
| `knowledge/estates/` | the licensed sample exports and the hand-made fixture `infa-r12-fixture` (test data; see `knowledge/estates/README.md`) |
| `skills/`, `.agents/skills/`, `_bmad/custom/` | the agent workflows (edited in `skills/` only), their copies for Copilot, the agents' menus |
| `infa/`, `odi/` | each tool team's groups, step by step (slices git-ignored) |
| `knowledge/kb/` | Knowledge Bases written by `extract` (git-ignored) |
| `knowledge/estates/hcm/` | the collected step-4 files, the SQL and templates that produce them (`queries/`), downloaded Oracle documents (`ref/`, git-ignored) |
| `hcm/` | the HCM team's groups (step 4), and `master/decisions.csv`, the HCM team's decisions for all groups |
| `Documents/planning-artifacts/` | brief, migration plan, PRD, architecture, epics |
| `Documents/implementation-artifacts/` | build report, build rules, confirmation reports, sprint status, test logs |
