---
title: Migration plan — Informatica and ODI to PySpark on Azure
date: 2026-11-26
status: final
---

# Migration plan — Informatica and ODI to PySpark on Azure

**What this covers:** how one group of Informatica (or ODI) mappings goes from the XML export to tested PySpark on Azure, reading Oracle Fusion HCM in place of E-Business Suite R12: the steps, who does each, what each hands to the next, and what closes each step.
**Who it is for:** anyone who needs the whole picture without reading the PRD or the code.
**What it is not:** a schedule. It carries no dates or effort figures.

It follows the product brief (`briefs/brief-POC-Inf2PySpark-2026-11-26/brief.md`) and the brainstorm on the steps (`../brainstorming/brainstorm-migration-steps-2026-11-26/.memlog.md`). The pattern is the one used in POC-OBIEE-2-PBI; the HCM step follows Kamal's design note for the R12 to Fusion HCM mapping agent.

## 1. The plan in one paragraph

We export the full Informatica estate and the full ODI estate as XML, and a jar reads each into its own set of CSV tables, a **Knowledge Base**. This happens **once**, with no AI involved, and is the only step a program does on its own. Then we **pick a group**: the Informatica mappings, with their sessions, workflows and everything they need, that together load one entity, such as a dimension. The group goes **step by step** through the rest, each step a workflow run by one of the AI agents we already have in GitHub Copilot. First comes a handout of the group's source-to-target mappings with their logic, plus the list of every R12 table and column the group reads, and someone confirms it. On that list we collect the HCM inputs, map each R12 column to Fusion HCM and design the extract; the HCM team confirms and completes it, so we know **how the files will be provided**. Then come the as-is and the to-be, the design, user stories and test plan, the PySpark, a manual deploy to Azure, and the test. Each step slices the Knowledge Base for the data it needs, and each closes with a **jar gate** (a mechanical count) and a **review** (a judgement of meaning and of how the documents fit together). Then the next group starts. **Nothing counts as migrated until its numbers match.**

## 2. The steps

```mermaid
flowchart TD
    X["0 · Export + extract<br/>jar, once per estate"] --> KB[("Knowledge Bases<br/>kb/ESTATE, one per estate")]
    KB --> S1["1 · Pick a group<br/>one entity, e.g. a dimension"]
    S1 --> S2["2 · Source-to-target handout<br/>+ R12 tables and columns"]
    S2 --> C1{{"3 · Confirm"}}
    C1 --> S4["4 · HCM mapping + extract design"]
    S4 --> C2{{"HCM team confirms<br/>and completes"}}
    C2 --> S5["5 · As-is + to-be"]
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
| 1 | **Pick a group** | The jar writes the estate inventory; Mary proposes groups and their order; a person chooses | Knowledge Base: which mappings load which targets, with a complexity score per entity | The group: one entity's mappings, with their sessions, workflows, worklets, mapplets, lookups and parameters. The Knowledge Base lineage fills in everything the chosen mappings depend on | A person has chosen the group; the jar gate finds nothing the group depends on that is left out |
| 2 | **Source-to-target handout** | Mary | Slice: the group | A handout: for each target column, where it comes from and the logic that fills it (filters, joins, lookups, expressions as written). With it, **the list of every R12 table and column the group reads** | Every target column and every R12 column read is listed; every line cites a Knowledge Base row |
| 3 | **Confirm** | The group's owner; Mary records what they say | The handout | `handout-confirmations.csv`: each line confirmed, corrected or open | Every line is confirmed, corrected or marked open |
| 4 | **HCM mapping** (extract design after phase 1) | Mary, then the HCM team | The R12 list; the HCM inputs (section 5) | For each R12 column: its Fusion table and column, with filter and status, in the master mapping sheet. After phase 1 also the database item (DBI) and the HCM extract, block and CSV column it lands in | The HCM team has confirmed the group's mapping. After phase 1, also how the files will be provided |
| 5 | **As-is and to-be** | Winston | Slice: the group; the confirmed handout; the HCM mapping | One **as-is** for the group: what happens today, so well that a developer never needs to open Informatica or ODI. One **to-be**: each target on Azure and the rule that fills each column, written against the Fusion tables and columns of the confirmed HCM mapping | Every statement cites a Knowledge Base row or the HCM mapping; every target column has a rule or an open question |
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

**1 · Pick a group.** The jar first writes an estate inventory: every entity the estate loads, the mappings behind it, and a complexity score made of counts (transformations, lookups, expressions, SQL overrides, custom knowledge modules, parameters). It is the estate-wide assessment that common practice starts with, and it is used to choose groups and their order. A group is one entity: for example everything that loads one dimension. It follows the R12 to Fusion note's advice on vertical slices: start small, with a dimension that has some lookups and an update strategy, so the whole chain is proven quickly; dimensions before facts, because facts carry keys to the dimensions.

**2 · Source-to-target handout.** Short and easy to check, for someone who knows the workflows to confirm before any deeper work. The R12 list is made for this group only, not for the whole estate. A column read by several groups is mapped once in step 4 and reused.

**4 · HCM mapping.** The method of Kamal's R12 to Fusion HCM note, run on this group's R12 columns. Section 4 has the detail. Fusion often holds data at another grain (pre-joined views, date-effective records, one R12 table split over several objects), so a row records the join, filter and change of grain, never a plain column-to-column match, and always goes to review.

**5 · As-is and to-be.** The as-is always covers, where the group has them: incremental loads (watermarks such as `$$LastRunDate`, mapping variables, ODI journalising), orchestration (dependencies, restart, schedules), parameter files and environment settings, sequences, update strategies, and reject handling. Written after the HCM mapping, so the to-be can name the Fusion tables and columns the code will read. In phase 1 the code reads them as if landed on Azure under those names; the HCM extract and CSV layer is added after phase 1. Where the export does not answer a question (the SQL of a custom ODI knowledge module, a parameter file not exported), the as-is says so as a numbered open question.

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
| 4 HCM mapping | an R12 column on the list has no row; a Fusion table or column named does not exist in the inputs (the DBI is checked after phase 1); two R12 columns land on one Fusion column without a note |
| 5 As-is and to-be | a transformation, port, filter, lookup or link of the group is not described; a target column has no rule or open question |
| 6 Design and tests | a mapping belongs to no program; a design item has no story; a rule in the as-is has no test case |
| 7 Implement | a target column is never written; a code block cites nothing; the column ledger does not match the code |

## 4. Step 4 in detail: the HCM mapping

From Kamal's design note for the R12 to Fusion HCM mapping agent (November 2026), run on one group's R12 columns at a time.

```mermaid
flowchart LR
    L["R12 tables and columns<br/>from step 2"] --> T["Triage"]
    IN["HCM inputs<br/>new-sources/hcm/ESTATE"] --> R
    T --> R["Rule match"]
    R -->|"no rule fired"| C["Candidates (jar)<br/>+ Mary picks one"]
    R -->|"rule fired"| G["Name and type check (jar)"]
    C --> G
    G --> G1{{"Review gate 1<br/>review CSV"}}
    G1 --> D["DBI lookup (jar)<br/>after phase 1"]
    D --> G2{{"Review gate 2<br/>DBI exceptions<br/>after phase 1"}}
    G2 --> E["Extract design<br/>after phase 1"]
    E --> HT{{"HCM team confirms<br/>and completes"}}
    G1 & G2 -->|"corrections"| RC["Rule catalogue<br/>+ golden mappings"]
    RC --> R
```

| Part | What happens |
|---|---|
| **Triage** | Only R12 columns the group's mappings actually read are in scope; the Knowledge Base knows which ports are connected. A column already mapped for an earlier group is reused. Audit (WHO) and technical columns go through standard rules |
| **Rule match** | The rule catalogue, kept as a versioned CSV, runs in order; the first rule that fires sets the target and records its rule id. Groups from the note: human decisions (H), triage (T), special routing for custom, DFF and KFF columns (X), curated renames (C), table splits (S), table renames (R), exact match (E), flexfield segment match (F). Guard rules (G) run after every match |
| **Candidates** | For a column no rule matched, the jar ranks the Fusion columns from the published Tables and Views by name, description and data type. Mary chooses only among those candidates and records confidence, reason and sources. She may answer "no equivalent" |
| **Name and type check** | The jar confirms that the Fusion table and column exist in the pinned release and that the data types are compatible. A failure goes to review with the reason |
| **Review gate 1** | A review CSV: functional and technical reviewers work the rows routed to review (Accept, Change, Reject, Needs functional input) and spot-check the rest. The jar validates the returned file |
| **DBI lookup** (after phase 1) | Deterministic: the jar reads the DBI dictionary and finds the DBI and user entity for each approved Fusion column. **Review gate 2**: the extract team reviews the rows with no DBI, several DBIs or a derived DBI |
| **Extract design** (after phase 1) | One extract per entity: blocks, records, parameters, filters, the CSV template and its column names. **The HCM team confirms and completes it**; this settles how the files will be provided |
| **Learning** | Accepted and changed rows become human-decision rules and golden mappings, so each group runs faster than the last |

The **master mapping sheet** is one file across all groups. Each step adds columns and never overwrites earlier ones: identity, the Fusion match, review gate 1, the DBI, review gate 2, the extract and CSV column, and the test verdict of step 9.

## 5. Files and folders

### Folder layout

```
estates/
  <informatica-estate>/   the full Informatica export: every folder of the repository, as XML
    parameters/           the .prm parameter files the sessions use
  <odi-estate>/           the full ODI 12c export: work and master repository, as XML
new-sources/
  hcm/
    <estate>/             step 4 for one estate (each estate has its own; files and writers in the architecture, AD-17)
      inputs/             R12 metadata, saved Tables and Views for HCM pages, flexfields, lookups, conventions
      rules/              the rule catalogue (people) and learned rules (the jar)
      golden/             hand-confirmed mappings: the answer key that sets the confidence threshold
      reviews/            review packs out, review CSVs back from the HCM team
      mapping-sheet.csv   the master mapping sheet, written only by the jar
kb/
  <informatica-estate>/   written by the Informatica jar
  <odi-estate>/           written by the ODI jar
work/
  <estate>/
    <group>/              one folder per group: slices per step, handout, as-is, to-be, design, stories, test plan, code, gate records
      supplied/           what the user provides to answer open points (procedure code, parameter files, documents)
```

- **One estate per tool.** Each tool has its own jar; it reads one estate folder per run and writes one Knowledge Base. A third jar runs the steps common to both (gates, HCM, readiness). Estates never refer to each other.
- **The estate name** is lower-case letters, digits and hyphens (`infa-prod`, `odi-prod`). It becomes the first part of every Row identifier, so choose it once and keep it.
- **The HCM inputs are kept apart from the estates.** They describe Fusion and R12, not the old code, and people collect them over time. The note's input table (section 3 there) lists each one, with its priority and how to get it. No agent connects to any system: every input is a file someone hands over.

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
| The HCM inputs (the note's "Must" list) | HCM team, R12 and Fusion owners | Step 4 | No HCM mapping, so no to-be |
| Confirmation and completion of the extract design | HCM team | How the files will be provided | Steps 5 onwards cannot name their inputs |
| Azure environment and deployment process | Data Engineering | Step 8 | Code cannot run |
| People to run test scripts beside old and new data | Database owners | Step 9 | **Nothing can be proven** |

## 10. Where we are today

*26 November 2026.*

| Item | State |
|---|---|
| Brief | Final |
| Steps | Agreed in this plan, from the brainstorm |
| Step 0 | Not started. Public samples with a licence exist for both formats (see the brief's addendum) |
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
| A wrong Fusion column is accepted | The right logic runs on the wrong data | Candidates only from the published Tables and Views; the jar checks names and types; Gates 1 and 2; golden set |
| The HCM inputs come late | Step 4 cannot finish, so nothing after it can start | Steps 1 to 3 need no HCM input; the "Must" list is asked for on day one |
| History is lost | Fusion may hold less history than R12, so some old results cannot be rebuilt from the HCM files | Decide history per field in the extract design; plan a one-off R12 historical load where needed |
| The ODI reader misreads the export | ODI's XML has no public schema | Everything not read is listed; tested on several public samples |
| Logic sits outside the export | Custom knowledge modules, stored procedures and parameter files are not in the mapping | Listed as open questions; parameter files collected at export |
| The documents drift apart | The design no longer matches the as-is, or the code no longer matches the stories | The review checks cohesion across the documents at every step |

## 13. Open decisions

1. **Which group goes first?** A small dimension, as the R12 to Fusion note suggests (Job or Grade)?
2. **Who confirms the handout** in step 3?
3. **Use of Oracle documentation in an AI tool** (Tables and Views for HCM): confirmed with information governance, as the note asks.
