---
title: PRD — R12 to Fusion HCM Mapping Assistant, phase 1
status: draft
created: 2026-12-12
working_name: POC-R12-2-FusionHCM
---

# PRD — R12 to Fusion HCM Mapping Assistant, phase 1

## 0. Purpose of this document

This PRD says what phase 1 of the carved-out HCM project must do. It is for Kamal, who owns and builds it, and for whoever writes the architecture next. The stages are set out in `migration-plan.md` in this folder, which this PRD follows. The method is Kamal's design note for the R12 to Fusion HCM mapping agent (`docs/reference/r12-to-fusion-mapping-agent.md`, "the note"), as POC-Inf2PySpark simplified it in decisions D135 and D136. This PRD cites them and does not copy them.

Requirements are numbered FR-1 to FR-19. Lines marked `[ASSUMPTION]` are inferred and are listed again in section 9.

## 1. Vision

Any project that reads R12 HR data and is moving to Fusion HCM can send the list of R12 columns it reads. For each column it gets back where Fusion holds it, decided by the HCM team, with every reason quoted from a real source. It then gets back how the data will be delivered: which extract, file and column. A column is decided once, and every later request from any project reuses that decision.

Two parts do the work, as in POC-Inf2PySpark. **A jar** does what must be exact: it imports metadata, finds database items, and checks that every name exists and every quote is real. **Agent workflows** do the analyst's work: they search the sources, propose, write the pack and design the extract. They run in GitHub Copilot on the BMAD agents (Mary).

Phase 1 is finished when:

- step 4 of POC-Inf2PySpark runs here and no longer there, with no group of POC-Inf2PySpark broken;
- one request has gone from the R12 column list to a confirmed extract design with a database item for every column.

## 2. Users

- **The Operator**, today Kamal: copies requests in and responses out, runs the jar, starts the agent workflows, gets the confirmations.
- **The HCM team** (functional and technical seniors): decides each mapping row; confirms and completes the extract design; builds the extract.
- **The extract team**, often the same people: decides the database item exceptions.
- **Requesters:** the teams that send requests and read the answers. In phase 1: POC-Inf2PySpark's Informatica team and ODI team.
- **The people who hand over inputs:** R12 DBA, Fusion technical team, R12 functional team, data engineering (CSV conventions).

### The main journey

1. A requester writes `r12-columns.csv` for one unit of its work. The Operator copies it into `requests/<requester>/<request>/inputs/`.
2. The jar checks the request and marks each column already decided for an earlier request.
3. Mary maps the rest, one R12 table at a time, and writes the pack. The jar checks names and quotes.
4. The HCM team decides each row in the sheet. Mary records the decisions once for all requesters. The mapping response goes back.
5. The jar finds the database item for each decided Fusion column. The extract team decides the exceptions.
6. Mary writes the extract design. The HCM team confirms it, fills the delivery columns and builds the extract. The delivery response goes back.

**Edge case:** every column of a request was decided before. Stages 2 and 3 have nothing to do, and the mapping response goes back at once.

## 3. Glossary

- **Requester** — a project or team that sends requests. It has a short name used in paths (`inf2py-infa`).
- **Request** — the R12 columns one unit of a requester's work reads (a POC-Inf2PySpark group; a report's fact or dimension).
- **Estate** — one R12 instance and the Fusion pod that replaces it, with one set of collected inputs.
- **Pack** — `mapping.md`, the document the HCM team decides from.
- **Sheet** — `mapping.csv`: Mary's proposal on the left, the HCM team's decision on the right.
- **Decision register** — `master/decisions.csv`: every decided row, once per R12 column.
- **DBI** — a database item: Fusion's name for a value an HCM Extract can read. It belongs to a **user entity**, which reads it through a **route** (SQL).
- **Extract design** — what the HCM team builds from: blocks, records, parameters, filters, the files and their columns.
- **Mapping response, delivery response** — the two hand-backs (migration plan, section 5).

## 4. Features

### 4.1 Requests and responses

**FR-1: Take a request from any requester.** The jar reads `inputs/r12-columns.csv` in the contract of the migration plan, section 5: the columns POC-Inf2PySpark's `hcm-request` writes today. It treats `source_column_id`, `source_id` and `mappings` as opaque and copies them back unchanged. It fails on a missing column of the contract and on an R12 column listed twice.

**FR-2: Reuse every earlier decision.** A column already in the decision register, from any requester, is marked decided, with the register row as its source. It is not proposed again, and it is not sent to the HCM team again.

**FR-3: Hand back the mapping as soon as it is decided.** `respond --mapping` writes `mapping.md` and `mapping.csv` to `handover/hcm/`, with the columns of today's POC-Inf2PySpark hand-over. It refuses while a row is undecided, unless the Operator passes `--draft`. A draft says, at the top of the document and in the summary line, how many rows are undecided.

**FR-4: Hand back the delivery once the extract is confirmed.** `respond --delivery` writes `extract-design.md` and `delivery.csv` (`source_column_id, fusion_table, fusion_column, extract, block, file, file_column, format, held_from`). It refuses while a delivery column is empty.

**FR-5: Never read a requester's folder.** No command reads or writes outside this project's folders. Files go each way by hand.

### 4.2 Inputs

**FR-6: Collect from files only.** Every input is a file a person hands over under `knowledge/estates/hcm/`, produced from the queries and templates in `queries/`. These are the inputs of POC-Inf2PySpark's step 4 unchanged, plus three: the DBI dictionary, the existing extract definitions and the CSV conventions (migration plan, stage 0). Every query returns metadata or configuration, never HR data.

**FR-7: Import the Fusion column list.** `import-fusion` builds `knowledge/kb/hcm/fusion/columns.csv` from the export, as `hcm-import-fusion` does today. It is the only list of Fusion names any stage may use.

**FR-8: Import the DBI dictionary.** `import-dbi` reads `fusion/dbi-export.csv` and writes `knowledge/kb/hcm/fusion/dbi-index.csv`: for each `TABLE.COLUMN`, the DBIs that read it, with user entity, data type and whether the DBI is derived. It follows the note's section 10. It maps each route's aliases to tables, resolves each definition to `TABLE.COLUMN`, and marks a definition that is an expression as derived. **A route or definition it cannot resolve is written to `dbi-errors.csv` with the reason, and is never guessed.**

**FR-9: Read existing extract definitions.** Once a real exported definition is available (open question 3), the jar reads the exported XML files into `extracts.csv`: each extract with its blocks, records and the DBI behind each attribute. Until then, this requirement is not built, and Mary lists existing extracts only from a source she can quote.

### 4.3 Column mapping and decision (POC-Inf2PySpark step 4, carried over)

**FR-10: Map by checklist, from every source.** Mary follows today's checklist (`skills/migration-hcm-mapping/SKILL.md`, D135, D136): take stock of the sources and say what is missing; give each R12 table a join path; give each column a row with outcome, rows that count, what to do, sureness (`sure`, `likely`, `unsure`), reason and quoted sources; put what needs a senior first. For "no equivalent", she says where she looked. She never names a Fusion table or column that is not in the column list, and never picks because a name looks alike.

**FR-11: The two checks an author cannot make alone.** Gate `map` fails when a Fusion table or column (proposed, corrected, on a join path, in the extract design) is not in the Fusion column list, or when a quote is not in its file by the rule of D134. An Oracle document may be quoted only in `evidence-ref.csv`, which is never committed. The gate also fails while a question is open.

**FR-12: Record every decision once.** When the HCM team's decisions come back, Mary adds each decided row to the decision register (`r12_table, r12_column, part, fusion_table, fusion_column, outcome, rows_that_count, what_to_do, decided_by, decided_on, requester, request`). A `change` takes the HCM team's correction, which the gate checks like a proposal.

### 4.4 DBI lookup

**FR-13: Find the DBI of every needed column.** `dbi <request>` writes `dbi.csv` with one row for each Fusion column the request needs: every column the mapping ends on, joins on or filters on. Each row is one of: `one` (the DBI), `several` (all of them listed), `none`, `derived`, or `unresolved` (the route could not be read, from `dbi-errors.csv`). This is the note's section 10, steps 4 and 5, with no AI involved.

**FR-14: The extract team decides the exceptions.** Rows `several`, `none`, `derived` and `unresolved` go to the extract team in `dbi.csv`'s decision columns (`choice`, `decided_by`, `comment`). `choice` is a DBI from the dictionary, or `derive` or `not_delivered`, each with a reason. Gate `dbi` fails while one of these rows is undecided, or when a chosen DBI is not in the dictionary.

### 4.5 Extract design

**FR-15: Design the extract from the decided mapping.** Mary writes `extract-design.md` and `extract-design.csv`. They say: one extract per request, or an existing one reused; blocks that follow the user entities (person, work relationship, assignment, ...); for each block the rows needed, the link to its parent, the filters and the history date; the parameters (effective date, changes only, scope); and the files, each with its columns in order, header and format, as the CSV conventions set them. This replaces today's extract request (D136). Every column the request needs appears exactly once in a file. She writes no DBI, extract or file name from memory: a DBI comes from `dbi.csv`, an existing extract from a source she can quote, a file name from the conventions.

**FR-16: Nothing in the design is guessed.** Each point the mapping cannot settle is an open question naming who knows: full or changes only, how often, history, languages, codes or meanings, the key map where keys were regenerated, the file format. These were the "what is not known yet" table of D136. Gate `extract` fails while one is open, when a needed column is in no file, or when a DBI it names is not in the dictionary.

**FR-17: The HCM team confirms and completes.** The HCM team fills the delivery columns of `extract-design.csv` (`extract, block, file, file_column, format`, and `confirmed_by`). Building the extract in Fusion is theirs, outside this project. `respond --delivery` then writes the delivery response (FR-4).

### 4.6 Reviews, audit and the carve-out

**FR-18: Review what an agent wrote.** The pack and the extract design each have a review workflow on Mary's menu, run in a new chat. It reads the output against its sources, as POC-Inf2PySpark's migration review does.

**FR-19: Carry step 4 over without breaking a group.** The three requests of POC-Inf2PySpark (`job-d`, `wf-nightly-sales`, `account-d`) are carried over. Run here, gate `map` passes on each, and `respond --mapping` writes a `mapping.csv` byte-identical to the one POC-Inf2PySpark holds today. Copied back, the response lets POC-Inf2PySpark's gate 5 pass on all three tool groups (migration plan, section 7, step C4).

## 5. Requirements that apply everywhere

- **NFR-1.** No agent guesses, at any stage. Anything not settled by a collected source, a recorded decision or a recorded answer is an open question, and no stage proceeds while one is open.
- **NFR-2.** One jar, built with a JDK 11 or later and nothing else: no build tool, no external library, no network. `[ASSUMPTION]` the same constraints as POC-Inf2PySpark, since the same target system runs it.
- **NFR-3.** Nothing connects to R12, Fusion, Azure or the web. Every input is a file a person hands over.
- **NFR-4.** No agent sees HR data, only metadata, configuration and the HCM team's documents.
- **NFR-5.** Oracle's text is never committed: `ref/` and `evidence-ref.csv` are git-ignored, and documents name an Oracle document and its section, never its words. Governance approved the use of Oracle documentation on 2026-11-27.
- **NFR-6.** Every file has one writer; every command rewrites only its own files. Rerunning on unchanged inputs writes the same bytes.
- **NFR-7.** The agents run in GitHub Copilot agent mode, one R12 table or one block at a time, within a 128K-token context. `[ASSUMPTION]` the same model and Copilot setup as POC-Inf2PySpark.
- **NFR-8.** Every document is plain language a senior can decide from without opening another file. Every file it names is linked.

## 6. Scope

**In phase 1:** FR-1 to FR-19, on the three carried-over requests and on one fixture request, marked as test data, that has a hand-made DBI dictionary and CSV conventions. No real DBI export is available yet.

**Out of phase 1 (migration plan, section 9):** reconciliation beside the data; generated extract definition XML, CSV templates and fast formulas; a release re-check after each quarterly Fusion release; choosing history per field; any requester other than POC-Inf2PySpark, unless one is named in time (open question 2).

**Never:** building or importing an extract into Fusion; reading HR data; connecting to any system.

## 7. How we know it works

- **SM-1.** The carve-out is clean. The three carried-over requests pass gate `map` here, their `mapping.csv` is byte-identical, and POC-Inf2PySpark's gate 5 passes on all three tool groups with the new responses. POC-Inf2PySpark's full test run passes after its step 4 is removed. Validates FR-1, FR-3, FR-5, FR-10, FR-11 and FR-19.
- **SM-2.** A column decided once is not asked again: a second request sharing columns with the first sends none of them to the HCM team. Validates FR-2 and FR-12.
- **SM-3.** On the fixture, every needed column ends with a DBI or a decided exception, and every route the fixture makes unreadable on purpose is listed, not guessed. Validates FR-8, FR-13 and FR-14.
- **SM-4.** A person who builds HCM Extracts reads one extract design and says they could build from it without asking anything the design does not raise as a question. Validates FR-15 to FR-17.

**Do not optimise:** the share of rows the HCM team accepts without change, or the share of `sure` rows. A workflow that always sounds confident would score well on both and be worse.

## 8. Open questions

1. The project's name and repository (migration plan, open decision 1).
2. Which second requester, and when (open decision 3)? Until one is named, "any requester" is proven only by the contract, not by use.
3. Can the HCM team give one exported extract definition, so FR-9 is written from a real file (open decision 5)?
4. Rename `mappings` in the request to a neutral name (open decision 2)?
5. Which legislations' user entities are in scope for the DBI lookup (open decision 8)?
6. Who agrees the CSV conventions: data engineering alone, or with the HCM team and each requester?

## 9. Assumptions

- `[ASSUMPTION]` The new project runs under the same constraints as POC-Inf2PySpark: Java 11, no libraries, Copilot agent mode, the same model (NFR-2, NFR-7).
- `[ASSUMPTION]` Mary stays the agent for the mapping and the extract design; no new BMAD agent is created.
- `[ASSUMPTION]` The note's section 3.4 query is the starting point for the DBI dictionary export; the Fusion technical team checks its table names against the deployed release before running it.
- `[ASSUMPTION]` One estate in phase 1: one R12 and one Fusion pod.
