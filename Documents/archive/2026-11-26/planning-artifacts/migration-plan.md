---
title: Migration plan — Informatica and ODI to PySpark on Azure
date: 2026-11-26
updated: 2026-11-27
status: final
---

# Migration plan — Informatica and ODI to PySpark on Azure

**What this covers:** how one group of Informatica (or ODI) mappings goes from the XML export to tested PySpark on Azure, reading Oracle Fusion HCM in place of E-Business Suite R12: the steps, who does each, what each hands to the next, and what closes each step.
**Who it is for:** anyone who needs the whole picture without reading the PRD or the code.
**What it is not:** a schedule. It carries no dates or effort figures.

It follows the product brief (`briefs/brief-POC-Inf2PySpark-2026-11-26/brief.md`) and the brainstorm on the steps (`../brainstorming/brainstorm-migration-steps-2026-11-26/.memlog.md`). The pattern is the one used in POC-OBIEE-2-PBI; the HCM step follows Kamal's design note for the R12 to Fusion HCM mapping agent.

## 1. The plan in one paragraph

We export the full Informatica estate and the full ODI estate as XML, and a jar reads each into its own set of CSV tables, a **Knowledge Base**. This happens **once**, with no AI involved, and is the only step a program does on its own. Then we **pick a group**: the Informatica mappings, with their sessions, workflows and everything they need, that together load one entity, such as a dimension. The group goes **step by step** through the rest, each step a workflow run by one of the AI agents we already have in GitHub Copilot. First comes a handout of the group's source-to-target mappings with their logic, plus the list of every R12 table and column the group reads, and someone confirms it. On that list we collect the HCM inputs, map each R12 table and column to Fusion HCM and design the extract; the HCM team confirms and completes it, so we know **how the files will be provided**. The as-is does not need Fusion, so it is written while the HCM team works; the to-be waits for the confirmed mapping. Then come the as-is and the to-be, the design, user stories and test plan, the PySpark, a manual deploy to Azure, and the test. Each step slices the Knowledge Base for the data it needs, and each closes with a **jar gate** (a mechanical count) and a **review** (a judgement of meaning and of how the documents fit together). Then the next group starts. **Nothing counts as migrated until its numbers match.**

## 2. The steps

```mermaid
flowchart TD
    X["0 · Export + extract<br/>jar, once per estate"] --> KB[("Knowledge Bases<br/>knowledge/kb/ESTATE, one per estate")]
    KB --> S1["1 · Pick a group<br/>one entity, e.g. a dimension"]
    S1 --> S2["2 · Source-to-target handout<br/>+ R12 tables and columns"]
    S2 --> C1{{"3 · Confirm"}}
    C1 --> S4["4 · HCM mapping + extract design"]
    S4 --> C2{{"HCM team confirms<br/>and completes"}}
    C1 -->|"as-is starts, in parallel"| S5
    C2 -->|"to-be"| S5["5 · As-is + to-be"]
    S5 --> S6["6 · Design, user stories, test plan"]
    S6 --> RD{{"6a · Readiness check<br/>PASS / CONCERNS / FAIL"}}
    RD -->|"FAIL: each finding to its step"| S5
    RD -->|"PASS"| S7["7 · Implement + code audit"]
    S7 --> S8["8 · Deploy to Azure<br/>by hand"]
    S8 --> S9["9 · Test"]
    S9 -->|"mismatch"| S6
    S9 -->|"next group"| S1
```

| # | Step | Done by | Reads | What comes out | Done when |
|---|---|---|---|---|---|
| 0 | **Export and extract** | Source owners export; Kamal runs the jar | The full Informatica export and the full ODI export, each in its own estate folder | One Knowledge Base per estate, with schema files, an errors list and a not-read list | The errors list is empty or every entry is explained; the not-read list has been looked at |
| 1 | **Pick a group** | The developers name the mappings of the group; Mary records it (she proposes nothing, D130) | Knowledge Base: which mappings load which targets, with a complexity score per entity | The group: one entity's mappings, with their sessions, workflows, worklets, mapplets, lookups and parameters. The Knowledge Base lineage fills in everything the chosen mappings depend on | A person has chosen the group; the jar gate finds nothing the group depends on that is left out |
| 2 | **Source-to-target handout** | Mary | Slice: the group | A handout: for each target column, where it comes from and the logic that fills it (filters, joins, lookups, expressions as written). With it, **the list of every R12 table and column the group reads** | Every target column and every R12 column read is listed; every line cites a Knowledge Base row |
| 3 | **Confirm** | The group's owner; Mary records what they say | The handout | `handout-confirmations.csv`: each line confirmed, corrected or open | Every line is confirmed, corrected or marked open |
| 4 | **HCM mapping** (extract design after phase 1) | Mary, by checklist, one R12 column at a time from every source there is (D135), then the HCM team | The R12 columns handed over by the tool's team; the R12 and Fusion column lists; any evidence the HCM team has (section 5) | For each R12 table: its join path to Fusion (which Fusion tables, how they join, which date-effective and language rows count). For each R12 column: its Fusion table and column, with filter, status and confidence, in the master mapping sheet. After phase 1 also the database item (DBI) and the HCM extract, block and CSV column it lands in | The HCM team has confirmed the group's mapping. After phase 1, also how the files will be provided |
| 5 | **As-is and to-be** | Winston | Slice: the group; the confirmed handout; the HCM mapping (to-be only: the as-is starts once the handout is confirmed, while step 4 runs) | One **as-is** for the group: what happens today, so well that a developer never needs to open Informatica or ODI. One **to-be**: each target on Azure and the rule that fills each column, written against the Fusion tables and columns of the confirmed HCM mapping | Every statement cites a Knowledge Base row or the HCM mapping; every target column has a rule or an open question |
| 6 | **Design, user stories, test plan** | Winston (design), John (stories and test plan) | As-is, to-be | The design: which PySpark programs, how each table is loaded (overwrite, append, merge, SCD2), run order. User stories with acceptance criteria. A test plan with a case for every filter, every branch of every `IIF` or `DECODE`, every lookup with no match, every update path | Every design item has a story; every rule in the as-is has a test case |
| 6a | **Readiness check** | The jar, then John with our readiness agent workflow (adapted from `bmad-sprint-planning`'s readiness gate), in a new chat | Every output of steps 1 to 6 for the group, its answers and supplied material | A readiness report: PASS, CONCERNS or FAIL, with findings | PASS, or CONCERNS the Operator has accepted by answering the open question the check raises. On FAIL the findings go back to the step they belong to |
| 7 | **Implement and audit** | Amelia, then the code review | One story at a time, the design, the to-be | PySpark and a **column ledger**: for each target column, the Knowledge Base row behind it, the original expression character for character, the PySpark that implements it, and a status | Every target column is written by the code; every block cites its rows; gate and code review pass |
| 8 | **Deploy to Azure** | Data Engineering, **by hand** | The code | The code running on Azure | Deployed to the test environment |
| 9 | **Test** | Data Engineering, with scripts the agents generate | Old and new results, beside the data | Pass, fail or could not run, per test | Zero failures, or a recorded override with a reason |

Steps 0 to 7 (with 6a), for one Informatica group and one ODI group, are phase 1. Steps 8 and 9 are planned in detail once phase 1 has run.

### Step notes

**Decided in the design step, per group (step 6):** the shape of the code (notebook per mapping or per program, Fabric or Synapse, whether the run order becomes a pipeline), and how logic that needs particular work in PySpark is handled (stored procedures, Java transformations, custom knowledge module SQL): the as-is shows what is needed, and the design plans it. **Expressions** are translated by the agent from the slice; there is no fixed function table.

**In phase 1, step 4 is done when the HCM team has confirmed the group's mapping.** The DBI lookup and the full extract design follow the note, but are not needed to close the step.

**0 · Export and extract.** The whole estate, in one go, and once: it is run again only when a new export arrives. Informatica and ODI are separate estates, each with its own folder and its own Knowledge Base. It is a jar command, not a workflow. It keeps expressions and SQL character for character and never guesses; anything it cannot read is listed. Section 5 gives the export commands.

**1 · Pick a group.** *Changed 2026-12-08 (D130): the developers decide the groups, from the dimensions and facts they know, and give Mary the list of mappings; Mary no longer proposes groups or an order. The rest of this paragraph is the first plan, kept for the reasoning.* The jar first writes an estate inventory: every entity the estate loads, the mappings behind it, and a complexity score made of counts (transformations, lookups, expressions, SQL overrides, custom knowledge modules, parameters). It is the estate-wide assessment that common practice starts with, and it is used to choose groups and their order. A group is one entity: for example everything that loads one dimension. It follows the R12 to Fusion note's advice on vertical slices: start small, with a dimension that has some lookups and an update strategy, so the whole chain is proven quickly; dimensions before facts, because facts carry keys to the dimensions.

**2 · Source-to-target handout.** Short and easy to check, for someone who knows the workflows to confirm before any deeper work. The R12 list is made for this group only, not for the whole estate. A column read by several groups is mapped once in step 4 and reused.

**2 and 3 · The handout and its confirmation, sub-step by sub-step.** Paths are in the group folder `<tool>/<group>/` (layout in section 5).

| Sub-step | Who | What happens | Where it lands |
|---|---|---|---|
| 2.1 | Operator | Starts "Source-to-target handout" on Mary's menu (M2), in a new chat | — |
| 2.2 | Mary | Checks gate 1, cuts the step-2 slice, and writes the handout mapping by mapping in the fixed table layout: overview, source columns, how the sources are read, lookups, row logic, target columns, variables, parameters. Anything the export does not hold (a stored procedure's code, a parameter's run value, a user function) becomes a numbered open question | `handout.md`, `source-to-target.csv`, `data/handout.csv`, `data/r12-list.csv` |
| 2.3 | Mary | Runs gate 2. It fails while a question is open | `checks/gate-2.csv` |
| 2.4 | Operator | Answers each open question **in the chat**, or puts the file asked for (procedure code, `.prm` file) in `supplied/` and names it in the chat. Mary records the answer word for word, applies it to the lines it concerns, and runs gate 2 again. Repeat until it passes | `inputs/answers/handout.answers.md`, `inputs/supplied/` |
| 2.5 | Operator (optional) | Runs "Review an output" (MV) on the handout in a new chat | `checks/handout.review.csv`; the status line becomes "reviewed" |
| 3.1 | Operator | Sends `handout.md` to the owner of the group's workflows, asking for each line: right as written, wrong (and what is right), or not known (and who knows); and for each **finding** (behaviour fully described that needs a decision): keep, change (and how), or decide in the design (and by whom) | — |
| 3.2 | Group owner, then Operator | The owner replies. The Operator saves the reply **as a file**, word for word: the email text, a marked-up handout, or meeting notes written down. A reply given only aloud is written down first. A reply pasted in the chat is not enough: each confirmation must cite something the owner said, and the file is that record | `inputs/supplied/handout-response.md` (any name) |
| 3.3 | Operator, then Mary | The Operator starts "Record handout confirmation" (M3). Mary reads the response and writes one row per handout line: `confirmed`, `corrected` (the owner's correction recorded as an answered question, in the owner's words), or `open` (a question naming who can answer); and one verdict per finding, in the owner's words | `data/handout-confirmations.csv`, `data/finding-verdicts.csv`, `questions/handout-confirmations.questions.md`, `inputs/answers/handout-confirmations.answers.md` |
| 3.4 | Operator | For each open line, gets the answer from the person named, and gives it in the chat or as a file in `supplied/`. Mary records it and turns the line into `confirmed` or `corrected` | as 3.3 |
| 3.5 | Mary (the jar) | Runs gate 3. It passes when every line is confirmed or corrected, every correction cites its answer, every finding has a verdict, and no question is open. Then step 4 (the HCM mapping) and the as-is may start | `checks/gate-3.csv`, `checks/gate-3.record.csv` |

The handout itself is never edited in step 3: corrections live in `data/handout-confirmations.csv` and its answers, and every later step reads both, taking a corrected line in its corrected form.

**4 · HCM mapping.** The method of Kamal's R12 to Fusion HCM note, run on this group's R12 columns. Section 4 has the detail. Fusion often holds data at another grain (pre-joined views, date-effective records, one R12 table split over several objects), so a row records the join, filter and change of grain, never a plain column-to-column match, and always goes to review. For the same reason the work starts per R12 table, with its **join path** to Fusion, and the columns are mapped inside it.

**4 runs beside 5.** The HCM team works on its own timetable, often for days. The as-is needs nothing from Fusion, so Winston writes it once gate 3 has passed; only the to-be waits for gate 4. Gate 5 still closes both together.

**5 · As-is and to-be.** The as-is always covers, where the group has them: incremental loads (watermarks such as `$$LastRunDate`, mapping variables, ODI journalising), orchestration (dependencies, restart, schedules), parameter files and environment settings, sequences, update strategies, and reject handling. Written after the HCM mapping, so the to-be can name the Fusion tables and columns the code will read. In phase 1 the code reads them under the **landing layout** written when step 4 closes (one entry per Fusion table and column the group uses); the HCM extract added after phase 1 delivers files in that layout. Where the export does not answer a question (the SQL of a custom ODI knowledge module, a parameter file not exported), the as-is says so as a numbered open question.

**6 · Design checklist.** The design settles each of these, or marks it not applicable with a reason: incremental loads and Fusion-side deletes; orchestration (dependencies, restart, schedules); parameter files and environment settings; surrogate keys and sequences; slowly changing dimensions and merge rules; logging, reject rows and alerting; safe reruns; lookup code translation; and which libraries the code may use (nine items, as in PRD FR-21). The readiness check (6a) fails while any item is open.

**6 · Test plan.** Derived from the as-is, not written from scratch, so the jar can count that every rule has a test.

**6a · Readiness check.** Before any code is written, the whole group is checked once more, as one piece, so that nothing found during implementation could have been found earlier. Two parts:

- **Mechanical, by the jar:** every gate of steps 1 to 6 has passed on the current files; every item of the design checklist is settled or marked not applicable; every open question has an answer; everything a citation points at is present, including supplied material; nothing has changed since it was confirmed.
- **Judgement, by the readiness gate:** reading the handout, the HCM mapping, the as-is, the to-be, the design, the stories and the test plan together, could a developer implement each story without asking anything or guessing anything?

**7 · Implement.** The column ledger lets a reviewer check the code target column by target column instead of reading it end to end.

**9 · Test.** The AI never sees data. The agents generate paired queries for old and new and a comparison script; people run them beside the data, and only the results come back: per check and per column, pass or fail with mismatch counts, never the data itself. A matching number shows two things at once: the HCM files carry the same data as R12, and the new code computes the same result as the old mapping.

## 3. How every step closes

Each agent step ends with two checks. Both are needed: they catch different things.

| Check | Done by | What it does | What it cannot do |
|---|---|---|---|
| **Jar gate** | The jar, run by the agent | Counts. Everything in the group is covered; every cited Knowledge Base row exists; nothing appears that is not in the group. It writes a short findings CSV and passes or fails. The agent fixes its work until the gate passes | Tell whether a statement means the right thing |
| **Review** | Our own review agent workflow, adapted from `bmad-review` (documents) and `bmad-code-review` (code) with a migration lens, on every agent's menu, run in a new chat | Reads the work against the Knowledge Base slice and the earlier documents: the to-be covers what the as-is describes, the design implements the to-be, every story traces to the design, nothing is lost or invented between steps | Count reliably on a mapping with hundreds of ports |

**No agent guesses, at any step.** Everything an agent writes rests on a Knowledge Base row, a confirmed earlier output, supplied material or a recorded answer, and cites it. **Open points stop the chain.** Where none of these settles a point, or something cannot be converted from what the export holds, the agent does not carry on: it asks the user for what is missing, by name (the code of a stored procedure, a parameter file, the SQL of a custom knowledge module). **No step proceeds until every open point has been answered.** The jar gate fails while any open question is unanswered, and the next workflow refuses to start. What the user supplies goes in the group's `supplied/` folder and is cited like a Knowledge Base row.

The jar gate never builds or changes a Knowledge Base. It only reads it. A review can be run at any time, on any step; that is what an audit is.

| Step | The jar gate fails when |
|---|---|
| 1 Group | a chosen mapping depends on a session, mapplet, lookup or parameter that is not in the group |
| 2 Handout | a target column or an R12 column read by the group is not listed; a citation names no Knowledge Base row |
| 4 HCM mapping | an R12 table of the group has no confirmed join path; an R12 column on the list has no row with a final status; a routed row has no HCM team action; a Fusion table or column named does not exist in the inputs (the DBI is checked after phase 1); a flexfield column cites no flexfield definition; two R12 columns land on one Fusion column without a note |
| 5 As-is and to-be | a transformation, port, filter, lookup or link of the group is not described; a target column has no rule or open question |
| 6 Design and tests | a mapping belongs to no program; a design item has no story; a rule in the as-is has no test case |
| 7 Implement | a target column is never written; a code block cites nothing; the column ledger does not match the code |

## 4. Step 4 in detail: the HCM mapping

From Kamal's design note for the R12 to Fusion HCM mapping agent (November 2026), run on one group's R12 columns at a time.

```mermaid
flowchart LR
    L["R12 tables and columns<br/>from step 2"] --> T["Triage"]
    IN["HCM inputs<br/>inputs/hcm/ESTATE"] --> R
    T --> J["Join path per R12 table<br/>Mary"]
    J --> R["Rule match (jar)<br/>HDL mapping, rules"]
    R -->|"no rule fired"| C["Candidates (jar)<br/>+ Mary picks one"]
    R -->|"rule fired"| G["Name and type check (jar)"]
    C --> G
    G --> S["Confidence score<br/>+ routing (jar)"]
    S --> G1{{"Review gate 1<br/>review CSV"}}
    G1 --> D["DBI lookup (jar)<br/>after phase 1"]
    D --> G2{{"Review gate 2<br/>DBI exceptions<br/>after phase 1"}}
    G2 --> E["Extract design<br/>after phase 1"]
    E --> HT{{"HCM team confirms<br/>and completes"}}
    G1 & G2 -->|"corrections"| RC["Rule catalogue<br/>+ golden mappings"]
    RC --> R
```

| Part | What happens |
|---|---|
| **Triage** | Only R12 columns the group's mappings actually read are in scope; the Knowledge Base knows which ports are connected. A column already mapped for an earlier group is reused. Audit (WHO) and technical columns go through standard rules; columns flagged always null or single-valued (if the profile flags were given) are proposed out of scope |
| **Join path** | Per R12 table, Mary records which Fusion tables hold its data, how they join, and which date-effective and language rows count (for example `PER_JOBS` to `PER_JOBS_F` and `PER_JOBS_F_TL`, effective on the run date, language `US`), citing the inputs. It is always reviewed. The columns are then mapped inside it |
| **Rule match** | The rule catalogue, kept as a versioned CSV, runs in order; the first rule that fires sets the target and records its rule id. Groups from the note: human decisions (H, including the decisions of the HDL data migration mapping once the HCM team accepts them), triage (T), special routing for custom, DFF and KFF columns (X), curated renames (C), table splits (S), table renames (R), exact match (E), flexfield segment match (F, using the R12 and Fusion flexfield definitions). Guard rules (G) run after every match |
| **Candidates** | For a column no rule matched, the jar ranks the Fusion columns of the Fusion column list by name, description and data type. Mary chooses only among those candidates and records her rating, reason and sources. She may answer "no equivalent" |
| **Name and type check** | The jar confirms that the Fusion table and column exist in the pinned release and that the data types are compatible. A failure goes to review with the reason |
| **Confidence score and routing** | The jar, not Mary, scores each row, as in the note (section 9): the base confidence of the rule that fired, the margin between the first and second candidate, Mary's rating, and the guard results, combined with the weights the HCM team sets in `settings.csv`. **Mary's rating is never used alone.** The threshold is set from the golden mappings: the lowest score at which rows agree with the answer key. Rows below it go to review; splits, merges, grain changes, "no equivalent", open and unverified-rule rows always go to review; a sample of the rest is spot-checked. Lookup columns are flagged for value translation (with the HCM team's lookup code map, where given). After phase 1, a passed data test (step 9) raises a row's score, a failed one sends it back to review |
| **Review gate 1** | A review CSV: functional and technical reviewers work the rows routed to review (Accept, Change, Reject, Needs functional input) and spot-check the rest. The jar validates the returned file |
| **DBI lookup** (after phase 1) | Deterministic: the jar reads the DBI dictionary and finds the DBI and user entity for each approved Fusion column. **Review gate 2**: the extract team reviews the rows with no DBI, several DBIs or a derived DBI |
| **Extract design** (after phase 1) | One extract per entity: blocks, records, parameters, filters, the CSV template and its column names. **The HCM team confirms and completes it**; this settles how the files will be provided |
| **Learning** | Accepted and changed rows become human-decision rules and golden mappings, so each group runs faster than the last |

The **master mapping sheet** is one file across all groups. Each step adds columns and never overwrites earlier ones: identity, the Fusion match, review gate 1, the DBI, review gate 2, the extract and CSV column, and the test verdict of step 9.

## 5. Files and folders

### Folder layout

```
knowledge/                  collected and built once, before any group starts; then left alone
  estates/
    infa/                   every Informatica file: the repository exports as XML, the .prm parameter files
    odi/                    every ODI 12c file: work and master repository, as XML
    hcm/                    every HCM file collected for step 4 (files in the architecture, AD-17)
      r12/  fusion/         R12 and Fusion metadata: columns, flexfields, lookups, release, the Fusion column export
      fusion-pages/         an offline copy of Tables and Views for HCM (git-ignored)
      hdl/                  the data migration (HDL) mapping
      rules/  golden/       the rule catalogue and lookup code map; hand-confirmed mappings (the answer key)
      settings.csv          score weights, thresholds, spot-check rate
      reviews/              review CSVs back from the HCM team
      queries/  ref/        the SQL and templates; downloaded Oracle reference documents (git-ignored)
  kb/
    infa/                   written by the Informatica jar
    odi/                    written by the ODI jar
    hcm/                    the Fusion column list, written by hcm-import-fusion
infa/  odi/                 one folder per tool team
  <group>/                  one folder per group; the documents (groups, handout, as-is, to-be, design, ...) at the top
    inputs/                 what people hand over for the group
      supplied/             the owner's response, procedure code, parameter files, documents
      answers/              answers to open questions, as people give them
      hcm/                  the HCM team's mapping for the group, copied from hcm/<group>/handover/hcm/
    handover/               r12-columns.csv, to give to the HCM team
    questions/              the open questions of a CSV output
    data/                   the steps' CSV outputs (group, handout, R12 list, confirmations, to-be, ...)
    parts/                  what the agents write the documents from
    checks/                 gate findings and records, reviews, audit
    slice/                  each step's slice
hcm/                        the HCM team
  <group>/                  step 4 for one group: the request in inputs/, mapping.md (the pack), mapping.csv (the sheet
                            the HCM team decides in), join-paths.csv, evidence.csv, checks/, handover/hcm/
  master/decisions.csv      every decision the HCM team has made, so no later group asks again
```

**When to open which folder:**

| When you want to ... | Open |
|---|---|
| read what a step produced, or send it to someone (the owner, the HCM team, a developer) | the documents at the top: `groups.md`, `handout.md`, `as-is.md`, `to-be.md` |
| filter or sort the source-to-target mapping in a spreadsheet: which target column comes from which source column, its types, kind, rule and the owner's verdict | `source-to-target.csv` (written by `assemble-doc` with the handout; never edit it) |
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

You only ever **write** into `inputs/` (a supplied file, or the other team's hand-over). Answers go in the chat, and the agent records them; everything else is written by the agents and the jar.

- **One dump per tool (D129).** Everything Informatica is in `knowledge/estates/infa/`, everything ODI in `knowledge/estates/odi/`. Each tool has its own jar, which reads its dump and writes one Knowledge Base. A third jar runs the steps common to both (gates, HCM, readiness).
- **The first part of every Row identifier** is the tool: `infa` or `odi`.
- **Three teams, one folder each (D129).** The Informatica team works in `infa/`, the ODI team in `odi/`, the HCM team in `hcm/`, one folder per group. No step reads another team's folder: the group's R12 columns go to the HCM team, and the mapping comes back, as files a person copies (`hcm-request`, `hcm-response`).
- **The knowledge is built once.** The exports, the HCM files and the two Knowledge Bases are collected and built before the first group and then left alone; nothing enforces it.
- **The HCM files are one set, in `knowledge/estates/hcm/`.** They describe Fusion and R12, not the old code, and serve every group of both tools; their decisions for all groups are in `hcm/master/decisions.csv`.

### The HCM inputs: what to provide and how

Everything below goes in `knowledge/estates/hcm/`. The queries and templates are in `knowledge/estates/hcm/queries/`, with its `README.md` giving the file rules. Every query returns metadata or configuration, never HR data, and runs once per estate (and, for Fusion, once per release).

| Input | Who | How | Phase 1 |
|---|---|---|---|
| R12 column metadata | R12 DBA | `r12-columns.sql`: `FND_TABLES`, `FND_COLUMNS`; custom tables from `ALL_TAB_COLUMNS` | **Must** |
| R12 flexfield definitions (DFF and KFF) | R12 DBA | `r12-flexfields.sql` | **Must** |
| Fusion release | Fusion technical team | *About This Application* | **Must** |
| Fusion flexfield configuration | Fusion technical team | `fusion-flexfields.sql` as a BI Publisher data model | **Must** |
| The Fusion column list (the only names Mary may pick from) | Fusion technical team, Operator | **Option B (main):** `fusion-columns.sql`, the column list exported from Fusion itself through BI Publisher. **Option A (optional, adds descriptions):** an offline copy of Oracle's Tables and Views for HCM for the release, made once by a person | **Must** (option B) |
| Rules, golden mappings, settings | HCM team | the note's seed rules; hand-confirmed mappings; the score weights, G3 threshold and spot-check rate | **Must** |
| Reviews of each group's routed rows | HCM team | the to-review CSV, returned with an action per row | **Must** |
| HDL data migration mapping | HCM team, data migration team | the R12 to Fusion decisions already made for the data load, on a template | Recommended, high value |
| R12 and Fusion lookup values; which R12 column uses which lookup type; the lookup code map | R12 DBA, R12 functional team, Fusion technical team, HCM team | `r12-lookup-values.sql`, `fusion-lookup-values.sql`, two templates | Recommended |
| R12 profile flags (always null, single value) | R12 DBA, beside the data | the note's aggregate query; only the flags are handed over | Optional |
| How far back Fusion holds each date-effective table | HCM team, with the data migration lead | `history.csv` (`fusion_table, held_from, note, confirmed_by`), one row per date-effective Fusion table on an accepted join path | **Must**, per group |
| Reference documents (HCM Cloud Solution Library, HDL templates, white papers) | Operator downloads; Mary drafts facts; HCM team accepts | into `knowledge/estates/hcm/ref/`; Mary's "Reference facts" workflow writes `hcm/master/facts.csv`, one row per point with a word-for-word quote; `hcm-merge` checks each quote is in its document and each Fusion name exists; only facts the HCM team accepts in `fact-decisions.csv` are used, cited `[ref:<fact_id>]` | Optional |

The R12 column list the note starts from is not an input here: step 2 writes it from the code (`r12-list.csv`). After phase 1 the HCM extract design needs more (the DBI dictionary, existing extract definitions, the CSV conventions, the OLAP model with history per field); its queries are added then.

### Exporting Informatica: the full repository

The commands are a starting point; check them against the installed version.

- **Repository Manager:** select every folder, then **Repository → Export Objects**, keeping dependencies.
- **Command line,** with `pmrep`: list every object, then export the list in one call.

```sh
pmrep connect -r <repository> -d <domain> -n <user> -X <PASSWORD_ENV_VAR>
pmrep executequery -q <query-returning-all-workflows> -u all_objects.txt
pmrep objectexport -i all_objects.txt -m -s -b -r -u <estate>.xml
```

| Flag | Meaning |
|---|---|
| `-i` | Export every object listed in the input file, in one go |
| `-m` | Include primary key and foreign key dependencies |
| `-s` | Include objects referred to by shortcuts |
| `-b` and `-r` | Include non-reusable and reusable dependent objects (sessions, worklets, mappings, mapplets, sources, targets) |
| `-X` | Read the password from an environment variable, so it does not end up in the command history |

- **Also copy the parameter files** (`.prm`) into `parameters/`. They live on the Integration Service host, not in the repository, and hold the values of `$$` parameters.

### Exporting ODI 12c: the full repository

- **ODI Studio:** **File → Export → Export the Work Repository**, and **Export the Master Repository** for the topology (data servers, logical schemas, contexts). Unpack the result into the estate folder.
- Export **without cipher data**, so connection passwords are not in the files.
- Note which knowledge modules are custom. A standard knowledge module maps to a known load pattern; a custom one may need reading by hand.

## 6. After phase 1

Found by comparing this plan with common practice (PRD addendum, section C). None is rejected; each is planned once phase 1 has run.

| Item | Why |
|---|---|
| Retire dead code | Mappings that have not run for months are not migrated. Needs the repository's run history, an extra export |
| Parallel run, performance targets, cutover and rollback | Old and new run side by side, with exit criteria, before R12 and the old jobs are switched off |
| R12 history | Fusion may hold less history than R12; decide what is loaded once from R12 |
| Security on Azure | Managed identity, Key Vault, and personal data in the HCM files |
| Fusion release changes | Fusion changes each quarter; re-check the HCM mapping after each release |
| Optimisation | After like for like, rewrite where Spark needs it, so that "no redesign" is a first step, not a permanent rule |

## 7. What is done once, and what repeats

| How often | Work |
|---|---|
| **Once per estate** | Export the whole estate · extract. A Knowledge Base is never edited afterwards |
| **Once per R12 column** | The HCM mapping. A later group reuses the decision |
| **Once per group** | Pick · handout · confirm · HCM mapping of its new columns · as-is and to-be · design, stories, test plan · implement · deploy · test |
| **As often as needed** | Slice (inside each step) · review |

One group goes through every step before the next one starts.

## 8. Where the workflows live

No new agents are created. Each step is a workflow (a skill) added to the menu of an agent we already have, through an override in `_bmad/custom/`, so the agents themselves are not edited.

| Agent | Workflows added |
|---|---|
| Mary, analyst | 1 Pick a group · 2 Source-to-target handout · 3 Record handout confirmation · 4 HCM mapping |
| Winston, architect | 5 As-is and to-be · 6 Design |
| John, product manager | 6 User stories and test plan (on top of the existing story workflow) · 6a Readiness check (on top of the existing readiness gate) |
| Amelia, developer | 7 Implement (on top of the existing dev workflow) |
| All | Review, with the migration lens |

Step 0 is a jar command. In step 3 the group owner decides and Mary records it; steps 8 and 9 are done by people. **Every step is started by hand**: the Operator triggers it, and starting the next step is the approval of the last. No approval mechanism is designed or built.

**Every agent runs in GitHub Copilot**, in agent mode. That sets three rules for building the workflows:

- The agents are the files in `.github/agents/`; each loads its skill from `.agents/skills/`. New workflows are skills there, and they are added to an agent's menu through `_bmad/custom/`.
- A workflow runs the jar itself (`slice`, the jar gates) from Copilot's terminal. It needs nothing beyond Java 11 and the files in the repository.
- A review runs in a new Copilot chat, so it reads the work without the context of the chat that wrote it.

The model is **GPT-5.6 Sol**, with a 128K-token context. Every workflow still works one unit at a time, can stop and resume, and never needs a whole slice or document in context; the jar cuts the small inputs. `[ASSUMPTION]` Copilot on the target system can run terminal commands in agent mode; this is checked on the first group.

## 9. What we need from others

| Ask | From | Unlocks | Without it |
|---|---|---|---|
| A full Informatica export with parameter files, and a full ODI export | Source owners | Step 0 on our own estate | Development runs on public samples only |
| A first group, and someone who knows its workflows | Workflow owner | Steps 1 to 3 | We choose one from the samples |
| The HCM inputs (section 5, "The HCM inputs") | HCM team, R12 DBA, Fusion technical team | Step 4 | No HCM mapping, so no to-be |
| The HDL data migration mapping, if one exists | Data migration team | Faster, better-evidenced step 4 | More rows go to review |
| Confirmation and completion of the extract design | HCM team | How the files will be provided | Steps 5 onwards cannot name their inputs |
| Azure environment and deployment process | Data Engineering | Step 8 | Code cannot run |
| People to run test scripts beside old and new data | Database owners | Step 9 | **Nothing can be proven** |

## 10. Where we are today

*27 November 2026.*

| Item | State |
|---|---|
| Brief, PRD, architecture, epics | Final |
| Steps | Agreed in this plan, from the brainstorm |
| Step 0 | Built and tested on the public samples (Epics 1 and 2): the Informatica and ODI jars; awaiting the Operator's confirmation reports |
| Step 4 inputs | Queries and templates written (`knowledge/estates/hcm/queries/`); not yet run |
| Steps 1 to 9 | Not started |

## 11. Order of work

1. PRD, architecture, epics and stories for phase 1, as in POC-OBIEE-2-PBI.
2. Build the jar's extract for Informatica, then for ODI 12c, on the public samples.
3. Build the workflows for steps 1 and 2, and produce a handout for one sample group. This is the first result.
4. Build the HCM mapping workflow, its rule catalogue and the jar's checks for it.
5. Build the as-is and to-be, design, stories and implement workflows, each with its jar gate and review lens.
6. Take one Informatica group and one ODI group from export to PySpark. That is the end of phase 1.
7. Repeat on a real export as soon as one is available, then plan steps 8 and 9.

## 12. Risks

| Risk | Why it matters | What limits it |
|---|---|---|
| The handout or as-is misses a rule | The code is built on an incomplete picture and gives a plausible, wrong number | The jar gate counts every transformation and port; the test plan has a case per rule; step 9 is the final net |
| A wrong Fusion column is accepted | The right logic runs on the wrong data | Candidates only from the Fusion column list; the jar checks names and types; the score never rests on Mary's rating alone; Gates 1 and 2; golden set |
| The HCM inputs come late | Step 4 cannot finish, so nothing after it can start | Steps 1 to 3 need no HCM input; the "Must" list is asked for on day one |
| History is lost | Fusion may hold less history than R12, so some old results cannot be rebuilt from the HCM files | `history.csv` records how far back each Fusion table goes (gate 4); the to-be states every gap as an open question; a one-off R12 historical load is planned where needed |
| The ODI reader misreads the export | ODI's XML has no public schema | Everything not read is listed; tested on several public samples |
| Logic sits outside the export | Custom knowledge modules, stored procedures and parameter files are not in the mapping | Listed as open questions; parameter files collected at export |
| The documents drift apart | The design no longer matches the as-is, or the code no longer matches the stories | The review checks cohesion across the documents at every step |

## 13. Open decisions

1. **Which group goes first?** A small dimension, as the R12 to Fusion note suggests (Job or Grade)?
2. **Who confirms the handout** in step 3?
3. ~~Use of Oracle documentation in an AI tool~~ **Decided 2026-11-27:** governance approves the use of Oracle documentation and downloaded reference documents.
4. ~~The Fusion column list~~ **Decided 2026-11-27:** option B (the BI Publisher export) is the main source; option A is optional, for descriptions.
5. **Does an HDL data migration mapping exist, and who owns it?** (the note's first open question).
6. ~~What does the phase-1 code read?~~ **Decided 2026-11-27:** a landing layout. When step 4 closes, `hcm-merge` writes `landing-layout.csv` from the confirmed mapping: one entry per Fusion table and column the group uses. The to-be and the code read the data under exactly those names, and the HCM extract designed after phase 1 must deliver that layout, so phase-1 code does not change.
7. ~~History~~ **Decided 2026-11-27 (Kamal left the call to the build):**
   - **What each target keeps is like for like.** In phase 1 each target keeps exactly the history the old mapping keeps (overwrite, append, SCD type 2, snapshot), as the as-is states it from the Knowledge Base. No new per-field choice is made in phase 1; the note's per-field choice (full, snapshot, current) belongs to the HCM extract design after phase 1.
   - **How far back Fusion goes is recorded, never assumed.** For every date-effective Fusion table on an accepted join path (a table with an `EFFECTIVE_START_DATE` column), the HCM team, with the data migration lead, records in `knowledge/estates/hcm/history.csv` (`fusion_table, held_from, note, confirmed_by`) the earliest date from which Fusion holds its rows. Gate 4 fails while such a table has no row; `held_from` is carried into the landing layout.
   - **A gap is stated, not hidden.** Where a target keeps history from before `held_from`, the to-be says so as an open question to the Operator, answered one of two ways: accept that the new code rebuilds history only from `held_from`, or plan the one-off load of older history from R12 (after phase 1, section 6). Step 9 compares old and new only from `held_from`.
