---
title: PRD — Informatica and ODI to PySpark Migration Assistant, phase 1
status: final
created: 2026-11-26
updated: 2026-11-27
---

# PRD — Informatica and ODI to PySpark Migration Assistant, phase 1

## 0. Purpose of this document

This PRD says what phase 1 must do. It is for Kamal, who owns and builds it, and for whoever writes the architecture next. It builds on the product brief (`../../briefs/brief-POC-Inf2PySpark-2026-11-26/brief.md`) and does not repeat its reasoning. The steps are set out in `../../migration-plan.md`, which this PRD follows; where the brief's stage table and the plan differ, the plan wins.

The HCM mapping (section 4.6) follows Kamal's design note for the R12 to Fusion HCM mapping agent, kept at `docs/reference/r12-to-fusion-mapping-agent.md`. This PRD cites it and does not copy it.

Requirements are numbered FR-1 to FR-27 and keep their numbers. Lines marked `[ASSUMPTION]` are inferred and are listed again in section 9.

## 1. Vision

Given a group of Informatica or ODI mappings that loads one entity, Kamal ends up with PySpark for Azure that reads Fusion HCM in place of E-Business Suite R12. Every step on the way is a document a person can check, and every statement in it traces back to what the export holds.

Two parts do the work. A jar reads each estate's export into a Knowledge Base, once, with no AI involved. Agent workflows read slices of the Knowledge Base and write the documents and the code. They run in GitHub Copilot, on the BMAD agents we already have (Mary, Winston, John, Amelia). The jar also checks what they write.

Phase 1 is finished when one Informatica group and one ODI group have each gone from the export to PySpark that passes its jar gate and its review.

## 2. User

One user: **the Operator**, today Kamal. The Operator knows Informatica, ODI and Spark, runs the jar, starts the agent workflows, and gets the confirmations from the people named below.

Three groups of people confirm, and do nothing else in the tool:

- **The group owner**, who knows the workflows, confirms the source-to-target handout.
- **The HCM team** confirms the R12 to Fusion HCM mapping.
- **Reviewers** read the as-is and the generated code before they are shared.

The outputs are also read by ETL owners, who check the as-is, and by Data Engineering, who build and run the PySpark on Azure.

**Each step is started by hand.** The Operator triggers every step, and starting the next one is the approval of the last. No approval or sign-off mechanism is designed or built; the jar gates and the open questions (FR-11) are the only things that stop a step.

**UJ-1. The Operator takes one group from export to PySpark.**

The steps carry the numbers of the migration plan, and every "step N" in this PRD means that step.

- **Step 0.** Once per estate: the Operator runs the jar on the full Informatica export and on the full ODI export. Each gives a Knowledge Base and two lists: errors, and content not read. The Operator reads both and explains every error before step 1.
- **Step 1.** The Operator gives Mary the mappings of the group, as the developers decided it; Mary records it and gates it. (Until D130, 2026-12-08, Mary proposed groups; she no longer does.)
- **Step 2.** Mary writes the source-to-target handout for the group and the list of every R12 table and column the group reads.
- **Step 3.** The group owner confirms or corrects the handout.
- **Step 4.** Mary maps each R12 column on the list to Fusion HCM. The HCM team reviews the rows sent to review and confirms the mapping.
- **Step 5.** Winston writes the as-is and the to-be for the group.
- **Step 6.** Winston writes the design; John writes the user stories and the test plan.
- **Step 6a.** John runs the readiness check on the whole group.
- **Step 7.** Amelia implements the stories, one at a time, and the code review audits each one.

Each step slices the Knowledge Base for what it needs, closes with a jar gate and a review, and starts only when the step before it has passed.

**Edge case:** a column used by an earlier group was already mapped to Fusion. Step 4 reuses that decision and does not ask again.

## 3. Glossary

- **Estate** — one full export of one tool: all of an Informatica repository, or all of an ODI repository, under one name the Operator chooses. Informatica and ODI are always separate estates.
- **Knowledge Base** — the folder of CSV tables the jar writes from one estate. Built once; never edited.
- **Group** — the mappings, with their sessions, workflows, worklets, mapplets, lookups and parameters (in ODI: mappings, reusable mappings, packages, load plans, scenarios, variables and knowledge modules), that together load one entity, such as a dimension. The unit of work.
- **Slice** — a part of a Knowledge Base, cut by the jar for one step.
- **Handout** — the source-to-target mappings of a group with their logic, for a person to confirm.
- **R12 list** — every R12 table and column a group reads.
- **Master mapping sheet** — the file holding the R12 to Fusion HCM mapping across all groups.
- **As-is** — what the group does today, in plain language, so that a developer never needs to open Informatica or ODI.
- **To-be** — each target on Azure and the rule that fills each column, written against the Fusion tables and columns of the confirmed HCM mapping.
- **Design** — the PySpark programs to write, how each table is loaded, and in what order.
- **Column ledger** — beside the code: one row per target column, with the Knowledge Base row behind it, the original expression, the PySpark that implements it, and a status.
- **Agent workflow** — a skill, added to an existing BMAD agent's menu, that carries out one step. Plain "workflow" always means an Informatica workflow.
- **Jar gate** — a jar command that counts what an agent workflow wrote against the Knowledge Base and passes or fails.
- **Row identifier** — the stable name of one Knowledge Base row, prefixed with the estate name.

## 4. Features

### 4.1 Extract

The jar reads one estate and writes its Knowledge Base. Realizes step 0.

**FR-1: Read a full Informatica export.** The jar reads a PowerCenter repository exported as XML and writes its folders, sources, targets and their fields, mappings, mapplets, transformations and their ports, how ports are connected, sessions and their overrides, workflows, worklets, tasks and the links between them with their conditions, and parameters and variables.
- It also reads the parameter files (`.prm`) placed beside the export.
- A shortcut is resolved to the object it points at, and both are recorded.

**FR-2: Read a full ODI 12c export.** The jar reads an ODI 12c work and master repository export and writes its models, datastores and columns, mappings and their components, attribute expressions, joins, filters and lookups, reusable mappings, the knowledge modules and options each mapping uses, packages and their steps, scenarios, load plans and their steps, variables, sequences, user functions, and the topology (data servers, logical schemas, contexts).
- The ODI format has no public schema. Every object class and field seen in the export is either read or listed as not read (FR-5).

**FR-3: Keep expressions exactly.** Every expression, filter, join condition, SQL override, knowledge module text and parameter value is written character for character as the source holds it.
- A test compares extracted text with source text for at least one expression with leading spaces, one spread over several lines, and one starting with `-` or `=`.

**FR-4: Record lineage.** For each target column, the Knowledge Base holds the chain back to the source columns it comes from, through every transformation, mapplet or component in between, and the expression at each hop.
- A target column that reaches no source column (a constant, a sequence, a variable) still has a row, with the reason.
- Lineage stays inside one estate.

**FR-5: List what was not read.** Each run writes an errors list and a list of content present in the source that no table carries.
- The jar exits with a non-zero code when the errors list is not empty.
- Nothing is dropped silently: an unknown object type, class or field appears in the second list with a count.

**FR-6: The Knowledge Base describes itself.** Each Knowledge Base and slice contains a schema: one file listing every table with what it holds, and one listing every column with its meaning and the table and column it refers to.
- The schema is produced from the same definitions the jar writes the tables from.

**FR-7: Stable row identifiers.** Every row has a Row identifier that is the same on every run of the same estate.
- Two runs on the same input produce identical files.
- A Row identifier that would name two rows is reported as an error.

**FR-8: Keep credentials out.** A connection password, or a parameter or variable whose name contains `password`, `passwd`, `pwd`, `secret`, `token`, `credential`, `apikey` or `api key` (any letter case), is withheld: the row stays, with its value empty and marked as withheld.
- An ODI export holding cipher text is read, and the cipher text is not written.

### 4.2 Slice

**FR-9: Cut a slice for a step.** Given a group, an R12 list, or the rows a step names, the jar writes the Knowledge Base rows that step needs.
- A group's slice contains every row reachable from its mappings: sessions, workflows, links, mapplets, lookups, parameters; in ODI, packages, load plans, scenarios, knowledge modules and variables.
- A slice lists the errors and not-read content that fall inside it.
- A slice is cut into parts, each within a size budget set in the architecture for GPT-5.6 Sol (NFR-7). A test checks that no part exceeds it.

### 4.3 Agents and agent workflows

**FR-10: Agent workflows on the existing agents.** Each step from 1 to 7, and step 6a, is an agent workflow added to the menu of an existing BMAD agent, without editing the agent.

| Agent | Agent workflows |
|---|---|
| Mary, analyst | Pick a group · Source-to-target handout · Record handout confirmation · HCM mapping |
| Winston, architect | As-is and to-be · Design |
| John, product manager | User stories and test plan · Readiness check |
| Amelia, developer | Implement |

- Each agent workflow runs in GitHub Copilot and needs only the ability to read files, write files and run a local command.
- Each states the input files it needs and stops with a clear message if one is missing, or if the step before it has not passed its gate.
- Each runs the jar's `slice` and gate commands itself.
- An agent workflow never writes into a Knowledge Base, and reads only its slice, the earlier outputs of its group, supplied material and answers.

**FR-11: Open questions and answers.** Wherever a slice does not answer something, or the agent is unsure, the output has a numbered open question with an empty answer line. Where something cannot be converted from what the export holds, the question asks the user for what is missing, by name (for example the code of a stored procedure the mapping calls, the parameter file a session reads, or the SQL a custom knowledge module generates).
- **No step proceeds while an open question is unanswered.** The next agent workflow refuses to start until every open question of the outputs it reads has an answer.
- Material the user supplies (procedure code, parameter files, documents) is kept in the group's `supplied/` folder and cited like a Knowledge Base row.
- Answers are kept in a file of their own, are applied on every later run, and are never changed by an agent.
- A statement that rests on an answer says so.

### 4.4 Pick a group

**FR-12: Record the group.** *Changed 2026-12-08 (build decision D130): the developers decide the groups, by dimensions and facts, and name the mappings; Mary records them and proposes nothing. The estate inventory below is no longer written: the jar's `--inventory` option was removed with it.* First version: The jar writes an **estate inventory** from the Knowledge Base: each entity the estate loads (its target tables), the mappings and workflows behind it, and a complexity score built from counts (transformations, lookups, expressions, SQL overrides, custom knowledge modules, parameters). Mary proposes groups, and an order for them, from it: small groups first, and dimensions before the facts that carry their keys. Realizes step 1.
- The score is a count, not a judgement, and the inventory shows what it is made of.
- The inventory lists each knowledge module a mapping uses. Whether a knowledge module is standard or custom is taken from the export where it says so; otherwise it is an open question.
- The Operator chooses the group. The jar then adds everything the chosen mappings depend on.
- The gate fails when a mapping in the group depends on an object that is not in the group.

### 4.5 Source-to-target handout

**FR-13: Write the handout and the R12 list.** Mary writes, for each target column of the group, where it comes from and the logic that fills it (filters, joins, lookups, expressions as written). With it she writes the R12 list. Realizes step 2.
- Every line cites a Row identifier.
- The R12 list holds only the source columns the group actually reads, and marks the ones an earlier group has already mapped.
- The gate fails when a target column or a column read is missing.

**FR-14: The group owner confirms the handout.** Each line is confirmed, corrected or marked open. Realizes step 3.
- Later steps use the confirmed handout. A correction is kept as an answer (FR-11).

### 4.6 HCM mapping

This step follows the R12 to Fusion HCM note, run on one group's R12 list. It uses the note's inputs (section 3, with the golden set in 3.5), triage (6), column mapping (7), rule catalogue (8), confidence and routing (9), and master sheet (14). The note's DBI lookup (10) and extract design (11) come after phase 1. Realizes step 4.

**FR-15: Triage and rules first.** The jar runs triage and the rule catalogue, with no AI. Each column on the R12 list goes through triage, then the rule catalogue in its order; the first rule that fires sets the Fusion target and records its rule id.
- The rule catalogue is a versioned CSV, with the note's groups (H, T, X, C, S, R, E, F) and guard rules (G1 to G5). Each rule has an owner, a source and a verified flag; an unverified rule always sends its row to review.
- A change to a rule re-runs the rows it touched.
- A human decision is never overridden by a rule.
- A column mapped for an earlier group is reused (rule H1).
- A column with a lookup type carries the rule "lookup translation required", with the R12 and Fusion code values (rules X4, R8); where the HCM team's lookup code map covers its codes, "lookup translation available". A surrogate key is mapped as a key, and its values are marked as different in Fusion (rule E3).
- The decisions of the data migration (the HDL mapping), when the HCM team provides it, are applied as rules ahead of the catalogue and are unverified until the HCM team accepts them. Flexfield columns are matched with the flexfield definitions of both R12 and Fusion.
- Every input is a file a person hands over, one folder per estate under `knowledge/estates/hcm/`; the queries and templates that produce them are in `knowledge/estates/hcm/queries/`.

**FR-16: Join paths, candidates, then the agent picks.** *Changed 2026-12-08 (build decision D135): step 4 is now a checklist Mary follows, from every source that can be arranged, ending in one pack (`mapping.md`) and one sheet (`mapping.csv`) in which the HCM team records its decisions. The rule catalogue, the scoring, the threshold, the candidates, the master mapping sheet, the landing layout and the reference facts are removed; the tool keeps two checks (every Fusion name exists, every quote is in its source). What follows is the first version.* Mary works one R12 table at a time. She first records its join path: which Fusion tables hold its data, how they join, and which date-effective and language rows count; every join path goes to review. For a column no rule matched, the jar ranks candidate Fusion columns from the Fusion column list (an offline copy of Tables and Views for HCM, or the list exported from Fusion) by name, description and data type. Mary chooses only among those candidates, or answers "no equivalent", and records confidence, reason and sources.
- Reference documents downloaded by the Operator (Oracle's HCM guides, HDL templates, white papers) reach Mary as facts: she records each useful point with a word-for-word quote, the jar checks that the quote is in the document and that every Fusion name exists, and only facts the HCM team accepts are used, to rank candidates and as cited evidence. A fact never adds a Fusion name outside the column list.
- The jar checks every pick: the Fusion table and column exist in the pinned release, and the data types are compatible. A failure goes to review with the reason.

**FR-17: Route and confirm.** The confidence score combines the signals of the note's section 9 (the rule that fired, the margin between candidates, the agent's own rating, the guard results); the agent's rating is never used alone. The threshold is set from the golden set. Rows below it, and every split, merge, "no equivalent" or unverified-rule row, go to a review CSV. The HCM team works them (Accept, Change, Reject, Needs functional input) and confirms the mapping. The HCM team also spot-checks a sample of the rows above the threshold.
- The jar validates a returned review file before anything moves on: allowed values only, changed targets exist, no review row left without an action.
- The gate fails when a date-effective Fusion table on an accepted join path has no recorded start of history (`history.csv`), when an R12 table of the group has no accepted join path, an R12 column on the list has no row, an enabled flexfield column lands on no Fusion flexfield column without the status No equivalent or Out of scope, or two R12 columns land on one Fusion column without a note (guard G5).
- Accepted and changed rows become human-decision rules and golden mappings.
- Where Fusion holds the data at another grain (a pre-joined view, a date-effective record, one R12 table split over several Fusion objects), the row records the join, the filter and the change of grain; it is never written as a plain column-to-column match. Such rows always go to review.
- **Step 4 is done when the HCM team has confirmed the group's mapping.**

**FR-18: The master mapping sheet.** One file holds the mapping across all groups. Each stage adds columns and never overwrites earlier ones, as in the note's section 14. Its identity columns name the group and the mappings that read each R12 column (in place of the note's reports and OLAP object), and its statuses are the note's (Direct, Direct with filter, Split or merge, No equivalent, Out of scope, Open). When a group's step 4 closes, the jar writes the landing layout from the confirmed rows: each Fusion table and column the estate's groups use, with its type and length.

No public sample reads R12 HR tables. On a real estate, R12's column meanings come from read-only queries on R12's own dictionary (the content of eTRM), so eTRM itself is not needed. Step 4 is built and tested on a fixture, marked as test data, until a real export is available: the R12 side and a small mapping that reads it are written by hand (the job and grade tables); the Fusion side comes from Oracle's public Tables and Views for HCM; the rules and golden mappings are written from the note's seed catalogue (addendum D).

### 4.7 As-is and to-be

**FR-19: Write the as-is.** The as-is needs nothing from Fusion, so it may be written once the handout is confirmed, while step 4 runs; the to-be (FR-20) waits for the confirmed HCM mapping. Winston writes one as-is for the group: what happens to each target column, every filter, join, lookup, expression and update path, and how the workflows run the mappings (order, link conditions, parameters, failure and restart). Realizes step 5.
- A developer can build from it without opening Informatica or ODI.
- It always covers, where the group has them: incremental loads (watermarks such as `$$LastRunDate`, mapping variables, ODI journalising, deletes on the Fusion side), orchestration (dependencies, restart, schedules), parameter files and environment settings, surrogate keys and sequences, slowly changing dimensions and merge rules, logging, reject rows and alerting, and safe reruns.
- Every factual statement cites a Row identifier.
- It is complete: every transformation, port, filter, lookup and link in the slice is described, or listed as not described with the reason.
- Logic the export does not hold in full (a stored procedure call, a Java transformation, the SQL of a custom knowledge module) becomes an open question asking the user for it (FR-11). Once supplied, it is described like the rest, and flagged for the design.

**FR-20: Write the to-be.** Winston writes, for each target of the group, the table on Azure, its columns, and for each column the rule that fills it, written against the Fusion tables and columns of the confirmed HCM mapping. In phase 1 the code reads Fusion data under the landing layout: the Fusion tables and columns the confirmed mapping uses, written when step 4 closes. The HCM extract added after phase 1 must deliver files in that layout, so the phase-1 code does not change.
- Every target column has a rule or a constant. An open question stops the step until it is answered (FR-11).
- Each rule shows the expression it replaces, exactly as extracted.

### 4.8 Design, stories and test plan

**FR-21: Write the design.** Winston writes the PySpark programs the group needs: which mappings each covers, how each table is loaded (overwrite, append, merge, SCD2), and the run order. Realizes step 6.
- One design may cover several mappings and produce several programs. The gate fails when a mapping of the group belongs to no program, or a target is loaded by two.
- The design is like for like (NFR-10): it changes how the logic runs, never what it computes.
- The shape of the code (notebook per mapping or per program, which Azure service, whether the run order becomes a pipeline) is decided here, per group.
- The design plans the PySpark work for everything the as-is flagged.
- It settles each item of the **design checklist**: incremental loads (watermarks such as `$$LastRunDate`, mapping variables, ODI journalising, deletes on the Fusion side), orchestration (dependencies, restart, schedules), parameter files and environment settings, surrogate keys and sequences, slowly changing dimensions and merge rules, logging, reject rows and alerting, safe reruns, lookup code translation, and which libraries the code may use. An item the group does not need is marked as not applicable, with the reason.

**FR-22: Write user stories and the test plan.** John writes user stories from the design, each with acceptance criteria, and a test plan derived from the as-is.
- Every design item has a story.
- The test plan has a case for every filter, every branch of every conditional expression, every lookup with no match, and every update path, each citing its row.

### 4.9 Readiness check

**FR-27: Check the group is ready before implementation.** Before any code is written, the group's outputs of steps 1 to 6 are checked together. Realizes step 6a.
- **A jar command** checks that every gate of steps 1 to 6 passes on the current files, every open question has an answer, everything cited exists (Knowledge Base rows, supplied material, answers), and nothing has changed since its gate passed.
- The jar also fails the check when an item of the design checklist (FR-21) is neither settled nor marked not applicable.
- **John's readiness check**, our own agent workflow adapted from the readiness gate of `bmad-sprint-planning` and run in a new chat, reads the outputs together and answers one question: can a developer implement each story without asking anything or guessing anything?
- The verdict is PASS, CONCERNS or FAIL, with findings. On PASS the Operator starts step 7. On CONCERNS each finding becomes an open question to the Operator; answering them is the decision, and step 7 can then start. On FAIL each finding goes back to the step it belongs to.

### 4.10 Implement

**FR-23: Generate PySpark with a column ledger.** Amelia implements one story at a time. She translates each expression from the slice into PySpark and writes the column ledger beside the code. Realizes step 7.
- Every target column of the story is written by the code.
- Every transformation of the group is accounted for: implemented by a code block that cites it, or covered by the design with the reason.
- Every code block cites the rows it comes from, in a comment marker.
- The ledger and the code agree. The jar checks this by reading the code as text (markers, ledger rows, target columns), so the check needs nothing beyond Java.

### 4.11 Gates and reviews

**FR-24: A jar gate for every step.** Each step from 1 to 7 has a jar command that counts the step's output against the Knowledge Base and the earlier outputs.
- It reports what is missing, every citation of a row or answer that does not exist, and anything outside the group.
- It fails while any open question in the step's output, or in the outputs it reads, has no answer.
- It does not judge whether a statement is true.
- It writes its findings as a CSV, and its exit code says pass or fail.

**FR-25: Review every AI-written output.** Each output goes through our own review agent workflow, adapted from `bmad-review` (documents) and `bmad-code-review` (code) with a migration lens, on every agent's menu and run in a new chat. It does not depend on BMAD's customisation, which needs Python.
- The review reads the output against its slice and against the earlier outputs, and checks that they agree: the to-be covers the as-is, the design implements the to-be, every story traces to the design.
- **The migration lens** first runs the step's jar gate, then checks that each cited row says what the output says it does, and that nothing in the group is missing.
- The review passes when it has no open finding: each clear error is corrected and each unsettled point has become an open question (FR-11). Until then the output is a draft.
- **An audit** can be run at any time, on any step's output: it re-runs every jar gate of the group, checks that no cited Knowledge Base row or supplied file has changed since its gate passed, and runs the review.

### 4.12 Confirm the extractors

**FR-26: The Knowledge Base holds what the export holds.** On each sample estate, a count of objects in the source files is compared with the count in the Knowledge Base, object type by object type.
- Every difference is explained in the not-read list, or fixed.
- The Operator confirms the comparison report before the Knowledge Base work is called done.

There is no earlier extractor to compare with, as there was for OBIEE, so the export itself is the reference.

## 5. Requirements that apply everywhere

- **NFR-1.** The jar runs on Java 11 and uses nothing outside the Java standard library.
- **NFR-2.** The jars (one for Informatica, one for ODI, one for the steps common to both) are files copied to the target system, each complete on its own. No installer, no external library, no network access.
- **NFR-3.** No AI takes part in anything the jar does.
- **NFR-4.** Any step can be run again without manual clean-up, and gives the same result on the same input (wording of agent output excepted).
- **NFR-5.** Documents are markdown; tables are CSV. `[ASSUMPTION]`
- **NFR-6.** Neither the jar nor any agent connects to Informatica, ODI, R12, Fusion or Azure. Every input is a file someone hands over.
- **NFR-7.** The agent workflows run in GitHub Copilot with GPT-5.6 Sol, which has a 128K-token context. Every agent workflow works one unit at a time, can stop and resume, and never needs a whole slice or a whole document in context. The jar prepares the small inputs.
- **NFR-8.** No agent sees data from R12, Fusion or Azure. Agents work on metadata and code only.
- **NFR-9. No agent guesses, at any step.** Every statement, mapping, rule, design choice and line of code rests on a Knowledge Base row, a confirmed earlier output, supplied material or a recorded answer, and cites it. Where none of these settles a point, the agent raises an open question (FR-11) and the chain stops there until it is answered. A plausible default is not an answer.
- **NFR-10.** The migration is like for like: no table or rule is redesigned on the way. Optimisation is a later phase (section 6).

## 6. Scope

**In phase 1:** everything in section 4, proven on one Informatica group and one ODI group.

**Out of phase 1:**

- Deploying the code to Azure (a manual step) and testing it against data, steps 8 and 9 of the plan. When step 9 is planned, its results are reported per column (mismatch counts per column, never the data itself), not pass or fail alone.
- Retiring dead code: mappings that have not run for months, found from the repository's run history (an extra export).
- A parallel run with exit criteria, performance targets, cutover and rollback, and how R12 history is kept once Fusion is the source.
- Security on Azure (managed identity, Key Vault, personal data in HCM files) and tracking changes in each Fusion release.
- An optimisation phase after the like-for-like migration, so that "no redesign" is a first step and not a permanent rule.
- The DBI lookup, the extract design and the CSV layer of the HCM note (its sections 10 and 11). Phase 1 code reads the Fusion tables and columns of the confirmed mapping.
- ODI 11g interfaces and Informatica cloud (IICS) exports.
- Moving the source data itself, and any one-off historical load from R12.
- More than one Operator, and any user interface.

## 7. How we know it works

- **SM-0.** One Informatica estate and one ODI estate have a Knowledge Base whose comparison report (FR-26) the Operator has confirmed. Validates FR-1 to FR-8 and FR-26.
- **SM-1.** One group has a confirmed handout and R12 list, produced from the Knowledge Base alone. This is the first result. Validates FR-9 to FR-14.
- **SM-2.** One Informatica group and one ODI group have each been taken from the export to PySpark that passes its gates and reviews, using only the jar and the agent workflows. Validates all FRs.
- **SM-3.** Someone who knows the source tool has read one as-is and one set of generated code and found them correct enough to build on. Validates FR-19 and FR-23.
- **SM-4.** A spot check of twenty statements in an as-is finds each one supported by the row it cites. Validates FR-19.

**Do not optimise:** the share of HCM rows accepted without change, or the speed at which gates pass. An agent workflow that always sounds confident, or that writes to satisfy the gate, would score well on both and be worse.

## 8. Open questions

1. **When will a real Informatica and ODI export be available, with the HCM inputs?** Until then, SM-2 runs on public samples and step 4 on a hand-made R12 fixture.
2. **Which group goes first on the real estate?** The note suggests a small dimension (job or grade).
3. ~~May Oracle's documentation be used in an AI tool?~~ Decided 2026-11-27: yes, governance approves.
4. **Does Copilot on the target system run terminal commands in agent mode?** FR-10 assumes it does. If not, each agent workflow names the jar commands and the Operator runs them. Checked on the first group.

5. ~~The Fusion column list~~ Decided 2026-11-27: the export from Fusion through BI Publisher (option B) is the main source; an offline copy of Tables and Views (option A) is optional, for descriptions.
6. **Does an HDL data migration mapping exist, and who owns it?**
7. ~~What does the phase-1 code read?~~ Decided 2026-11-27: the landing layout written when step 4 closes (FR-18, FR-20).
8. ~~History~~ Decided 2026-11-27: like for like in phase 1 (each target keeps the history the old mapping keeps); how far back each date-effective Fusion table goes is recorded by the HCM team in `history.csv` and checked by gate 4; a gap becomes an open question in the to-be (migration plan, open decision 7).

None of these blocks the architecture or the start of the jar, except as noted in question 4.

## 9. Assumptions

- §5 NFR-5 — documents are markdown, tables are CSV.

Confirmed by Kamal on 2026-11-26, and no longer assumptions: the hand-made R12 fixture for step 4 (§4.6); the phase-1 groups on public data (addendum A); the export as the reference for checking the extractors (§4.12); the model, GPT-5.6 Sol (NFR-7); each step started by hand, with no approval mechanism built (§2).
