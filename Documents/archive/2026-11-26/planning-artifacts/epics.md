---
status: final
stepsCompleted: [1, 2, 3, 4]
inputDocuments:
  - Documents/planning-artifacts/prds/prd-POC-Inf2PySpark-2026-11-26/prd.md
  - Documents/planning-artifacts/prds/prd-POC-Inf2PySpark-2026-11-26/addendum.md
  - Documents/planning-artifacts/architecture/architecture-POC-Inf2PySpark-2026-11-26/ARCHITECTURE-SPINE.md
  - Documents/planning-artifacts/migration-plan.md
  - docs/reference/r12-to-fusion-mapping-agent.md
  - knowledge/estates/README.md
---

# POC-Inf2PySpark - Epic Breakdown

## Overview

This document breaks phase 1 of POC-Inf2PySpark into epics and stories. It draws on the PRD, the Architecture Spine and the migration plan. There is no UX design: the product has no user interface.

Phase 1 is finished when one Informatica group and one ODI group have each been taken from the export to PySpark that passes its gates and reviews (PRD SM-2). "Step N" means a step of the migration plan, with the tokens of AD-15.

## Requirements Inventory

### Functional Requirements

FR-1: The infa jar reads a full PowerCenter XML export (folders, sources, targets, mappings, mapplets, transformations and ports, port connections, sessions and overrides, workflows, worklets, tasks and links with conditions, parameters and variables), reads the `.prm` parameter files beside it, and resolves shortcuts.
FR-2: The odi jar reads a full ODI 12c export (models, datastores, columns, mappings and components, attribute expressions, joins, filters, lookups, reusable mappings, knowledge modules and options, packages and steps, scenarios, load plans and steps, variables, sequences, user functions, topology); every object class and field seen is read or listed as not read.
FR-3: Every expression, filter, join condition, SQL override, knowledge module text and parameter value is written character for character.
FR-4: For each target column, the Knowledge Base holds the chain back to its source columns through every transformation, with the expression at each hop; a column reaching no source still has a row with the reason.
FR-5: Each run writes an errors list and a not-read list; non-zero exit when errors exist; nothing dropped silently.
FR-6: Each Knowledge Base and slice contains schema files describing every table and column, generated from the same definitions as the tables.
FR-7: Every row has a Row identifier stable across runs; identical files on identical input; duplicate identifiers reported.
FR-8: Credentials are withheld (name patterns or cipher text); the row stays, marked withheld.
FR-9: The tool jar cuts a slice for a step (group, R12 list or named rows), with everything reachable from the group, its errors and not-read rows, split into parts within a size budget.
FR-10: Each of steps 1 to 7 and 6a is an agent workflow on an existing BMAD agent's menu (Mary: 1, 2, 4; Winston: 5, 6-design; John: 6-stories, 6a; Amelia: 7), running in Copilot with only read, write and run-a-command; it lists its inputs, stops if one is missing or the previous gate has not passed, runs the jar itself, never writes into a Knowledge Base, and reads only its slice, earlier outputs, supplied material and answers.
FR-11: Open questions with empty answer lines wherever something is unsettled; anything not convertible from the export is asked for by name; no step proceeds while a question is unanswered; supplied material kept in `supplied/` and cited; answers kept in their own file, never changed by an agent.
FR-12: The jar writes an estate inventory (entities, the mappings and workflows behind each, complexity counts); Mary proposes groups and an order (small first, dimensions before facts); the Operator chooses; the jar adds dependencies; the gate fails on a missing dependency.
FR-13: Mary writes the handout (each target column's source and logic, cited) and the R12 list (only columns actually read, marking those already mapped).
FR-14: The group owner confirms, corrects or marks open each handout line; corrections are kept as answers.
FR-15: The jar runs triage and the rule catalogue (versioned CSV, rule groups H T X C S R E F, guards G1 to G5, owner/source/verified, re-run on rule change, H1 reuse, lookup translation X4/R8, surrogate keys E3).
FR-16: Mary records a join path per R12 table (always reviewed); for unmatched columns the jar ranks Fusion candidates, helped by accepted reference facts (word-for-word quotes the jar checks); Mary picks only among them or answers "no equivalent", with confidence, reason and sources; the jar checks each pick exists and types are compatible.
FR-17: A multi-signal confidence with a threshold set from the golden set routes rows to a review CSV; the HCM team acts on them and spot-checks a sample; the jar validates returned reviews; grain changes are recorded and always reviewed; the gate fails on missing join paths, missing rows, unmapped enabled flexfield columns and G5; step 4 is done on HCM team confirmation.
FR-18: One master mapping sheet per estate, adding columns per stage, identity columns naming the group and mappings, the note's statuses.
FR-19: Winston writes the as-is (it may start once gate 3 passes, while step 4 runs): every target column, filter, join, lookup, expression, update path, and how the workflows run the mappings; always covers incremental loads, orchestration, parameters, keys and sequences, SCD, logging and rejects, reruns; cited; complete; unconvertible logic becomes an open question asking for it.
FR-20: Winston writes the to-be against the Fusion tables and columns of the confirmed mapping; every target column has a rule or a constant; each rule shows the expression it replaces.
FR-21: Winston writes the design: programs, mappings covered, load patterns, run order, code shape; settles every item of the design checklist or marks it not applicable; like for like; gate fails when a mapping belongs to no program or a target to two.
FR-22: John writes user stories with acceptance criteria and a test plan derived from the as-is: a case for every filter, branch, lookup miss and update path.
FR-23: Amelia implements one story at a time: PySpark translated from the slice, with a column ledger; every target column written; every transformation accounted for; every block cited; ledger and code checked as text.
FR-24: A jar gate per step counts outputs against the Knowledge Base and earlier outputs, fails on missing items, bad citations, unanswered questions; findings CSV; exit code says pass or fail.
FR-25: Every AI-written output goes through our own review agent workflow (adapted from bmad-review and bmad-code-review, with a migration lens) in a new chat; drafts until the review has no open finding; an audit re-runs every gate, checks nothing changed, and runs the review.
FR-26: Per sample estate, object counts in the source are compared with counts in the Knowledge Base; every difference explained or fixed; the Operator confirms.
FR-27: Before implementation the group is checked as a whole: a jar check (gates pass, questions answered, citations exist, nothing changed, checklist settled) plus John's readiness agent workflow; PASS, CONCERNS (Operator decides) or FAIL.

### NonFunctional Requirements

NFR-1: Java 11, nothing outside the Java standard library.
NFR-2: Three jars (Informatica, ODI, common), each a file complete on its own; no installer, no external library, no network.
NFR-3: No AI in anything a jar does.
NFR-4: Every step can be rerun without clean-up and gives the same result on the same input (agent wording excepted).
NFR-5: Documents are markdown; tables are CSV.
NFR-6: No jar or agent connects to Informatica, ODI, R12, Fusion or Azure; every input is a file someone hands over.
NFR-7: Agent workflows run in GitHub Copilot with GPT-5.6 Sol (128K context), one unit at a time, resumable, never a whole slice or document in context.
NFR-8: No agent sees data from R12, Fusion or Azure.
NFR-9: No agent guesses at any step; what is not settled becomes an open question and the chain stops.
NFR-10: Like-for-like migration; optimisation is a later phase.

### Additional Requirements

From the Architecture Spine:

- No starter template. Greenfield: one source tree building three jars with `build.sh` / `build.cmd` (`javac --release 11`, `jar`), a small test runner in the repo, no build tool or test library (AD-3, AD-22). Epic 1 Story 1 sets this up.
- Packages and dependency rules as in the spine: `core`, `shared`, `out`, `in.kb` in every jar; `in.powercenter`/`infa` only in the infa jar; `in.odi`/`odi` only in the odi jar; `gate`, `hcm`, `ready` only in the common jar; only the two XML adapters know XML (AD-3).
- One recording XML wrapper; `unparsed.csv`, `errors.csv`, `coverage.csv` (AD-6).
- One CSV writer, manifest with jar version and `--timestamp`, schema files generated from table definitions (AD-9, AD-10).
- Kind registry, parent chains, `_global`, `name@version`, escaping, exact case, files named by number (AD-8).
- Fixed shared layer: `objects`, `dependencies`, `entities`, `target_columns`, `source_columns`, `column_lineage` (AD-4); estates independent (AD-5).
- Slices per step under `<tool>/<group>/slice/<step>/` with `group_members.csv`, `units.csv`, packets of at most 100,000 characters split along structure with summaries of the other parts, `progress.csv` (AD-11).
- `find` in every jar: one filter, at most 50 rows, citation column, `more: <n>` (AD-12).
- Five citation forms, including `[answer:<output>#Q<n>]` and `[ref:<fact_id>]` (AD-13).
- Gate records with SHA-256 fingerprints over a fixed scope; `gate --check`; step tokens `1 2 3 4 5 6-design 6-stories 6a 7-<story>` (AD-14, AD-15).
- CSV companions for everything a gate counts; design checklist items fixed (AD-16).
- HCM files and writers: inputs handed over by people in `knowledge/estates/hcm/` (queries and templates in `knowledge/estates/hcm/queries/`, Oracle documents in `knowledge/estates/hcm/ref/`), jar and agent output in `hcm/master/`, with `hcm-import-fusion`, `hcm-calibrate`, `hcm-match`, `hcm-candidates`, `hcm-merge` (AD-17).
- Agent workflows authored in `skills/`, copied to `.agents/skills/` with a copy test, menus by `prompt` items in `_bmad/custom/`, no Python (AD-18).
- Our own `migration-review` and `migration-readiness` agent workflows; parts joined by `assemble-doc`, which writes the status line from the review file (AD-19).
- Generated code as `.py` text with `# [kb:…]` markers and one `ledger-<story id>.csv` per story, checked as text (AD-20).
- Command contract and exit codes 0 / 2 / 3 (AD-21).
- Version control: `knowledge/kb/` and `slice/` folders git-ignored; everything else kept.

Test data (addendum A and D, `knowledge/estates/README.md`):

- Informatica estates `knowledge/estates/infa` (phase-1 group `wf_NIGHTLY_SALES`) and `knowledge/estates/infa`; ODI estate `knowledge/estates/odi` (phase-1 group: one dimension with its load plan).
- Step 4 fixture, marked as test data: hand-written R12 side (job and grade tables) with a small mapping that reads it, Fusion side from saved public Tables and Views pages, hand-written rules and golden mappings.

### UX Design Requirements

None: no user interface.

### FR Coverage Map

FR-1: Epic 1 - read a full PowerCenter export
FR-2: Epic 2 - read a full ODI 12c export
FR-3: Epics 1 and 2 - expressions kept exactly
FR-4: Epics 1 and 2 - column lineage in the shared layer
FR-5: Epics 1 and 2 - errors and not-read lists
FR-6: Epics 1 and 2 - schema files (slices: Epic 3)
FR-7: Epics 1 and 2 - stable Row identifiers
FR-8: Epics 1 and 2 - credentials withheld
FR-9: Epic 3 - slices per step, packets, find
FR-10: Epic 3 - agent workflows on the existing agents (each later epic adds its own)
FR-11: Epic 3 - open questions, answers, supplied material
FR-12: Epic 3 - estate inventory and choosing a group
FR-13: Epic 3 - handout and R12 list
FR-14: Epic 3 - group owner confirms the handout
FR-15: Epic 4 - triage and rule catalogue
FR-16: Epic 4 - candidates and Mary's picks
FR-17: Epic 4 - confidence, routing, reviews, confirmation
FR-18: Epic 4 - master mapping sheet
FR-19: Epic 5 - as-is
FR-20: Epic 5 - to-be
FR-21: Epic 6 - design and checklist
FR-22: Epic 6 - user stories and test plan
FR-23: Epic 7 - PySpark and column ledger
FR-24: Epic 3 - gate machinery and gates 1 to 3 (each later epic adds its gates)
FR-25: Epic 3 - migration-review and audit
FR-26: Epics 1 and 2 - coverage report confirmed by the Operator
FR-27: Epic 6 - readiness check

## Epic List

### Epic 1: An Informatica estate becomes a Knowledge Base you can trust
The Operator runs the infa jar on a full PowerCenter export and gets native tables, the shared layer, schema files, errors, not-read and coverage reports, with credentials withheld, and can look rows up with `find`. Includes the build foundation: one source tree, three jars, build scripts, test runner.
**FRs covered:** FR-1, FR-3, FR-4, FR-5, FR-6, FR-7, FR-8, FR-26 (Informatica)

### Epic 2: An ODI estate becomes a Knowledge Base you can trust
The same for a full ODI 12c export, with the same shared layer, so every later step works for both tools.
**FRs covered:** FR-2, FR-3, FR-4, FR-5, FR-6, FR-7, FR-8, FR-26 (ODI)

### Epic 3: Pick a group and get a confirmed handout
Mary proposes groups from the estate inventory, the Operator picks one, Mary writes the handout and the R12 list, and the group owner confirms it: the first result. Brings in what every agent step needs: slices per step with packets, `find`, citations, open questions and answers, `assemble-doc`, gate records and `gate --check`, agent workflow packaging and menus, `migration-review` and `audit`.
**FRs covered:** FR-9, FR-10, FR-11, FR-12, FR-13, FR-14, FR-24, FR-25

### Epic 4: The group's R12 columns are mapped to Fusion HCM and confirmed
The HCM step on the hand-made R12 fixture: Fusion import, rules (with the HDL mapping and both sides' flexfields), join paths, candidates, Mary's picks, reference facts, threshold from the golden set, review pack, the HCM team's reviews merged into the mapping sheet, gate 4.
**FRs covered:** FR-15, FR-16, FR-17, FR-18

### Epic 5: A developer can understand the group without opening Informatica or ODI
Winston's as-is (started while step 4 runs) and to-be, written against the Fusion tables and columns of the confirmed mapping, gated and reviewed.
**FRs covered:** FR-19, FR-20

### Epic 6: The group is designed, planned and ready to build
Winston's design and its checklist, John's user stories and test plan, and the readiness check (`ready` plus `migration-readiness`).
**FRs covered:** FR-21, FR-22, FR-27

### Epic 7: PySpark for a group, end to end on both tools
Amelia implements story by story with the column ledger and gate 7; phase 1 ends with `wf_NIGHTLY_SALES` and one ODI dimension each taken from export to PySpark.
**FRs covered:** FR-23 (and SM-2, SM-3, SM-4)

## Epic 1: An Informatica estate becomes a Knowledge Base you can trust

The Operator runs the infa jar on a full PowerCenter export and gets native tables, the shared layer, schema files, errors, not-read and coverage reports, with credentials withheld, and can look rows up with `find`. Includes the build foundation for all three jars. Test estates: `knowledge/estates/infa`, `knowledge/estates/infa`.

### Story 1.1: Build three jars from one source tree

**Implements:** NFR-1, NFR-2, NFR-3, NFR-6

As the Operator,
I want one command that builds the infa, odi and common jars and runs every test,
So that I can build on any machine with only a JDK, and every later story has a place to put its code and tests.

**Acceptance Criteria:**

**Given** a machine with a JDK 11 or later and nothing else installed
**When** I run `./build.sh` (or `build.cmd` on Windows)
**Then** it compiles with `javac --release 11`, writes `build/inf2py-infa.jar`, `build/inf2py-odi.jar` and `build/inf2py-common.jar`, and runs every test with the project's own runner, printing `PASS`, `FAIL` or `SKIP` per test
**And** the build fails if any test fails, and `./build.sh test <text>` runs only tests whose name contains the text

**Given** the package layout of AD-3
**When** the jars are built
**Then** each jar contains only its own packages plus `core`, `shared`, `out` and `in.kb`, and a test fails if a tool package imports the other tool's packages or anything outside `java.base` and `java.xml`
**And** a test fails if any source uses `java.net`, `java.net.http`, `javax.script` or starts a process, so no jar reaches a network, a database or an AI (NFR-3, NFR-6)

**Given** any of the three jars
**When** I run it with no arguments or an unknown command
**Then** it prints its commands and exits with code `2`, writing nothing

### Story 1.2: Write CSV one way, with a manifest and schema files

**Implements:** FR-6

As an agent workflow reading the Knowledge Base,
I want every table written the same way and described by schema files,
So that I can find out what each table and column means before I query anything.

**Acceptance Criteria:**

**Given** a table definition (name, layer, what one row means, key, columns with meaning and references)
**When** the writer writes rows for it
**Then** the file is UTF-8 without a byte-order mark, RFC 4180 quoted, `\n` line ends, header row, columns in declared order, rows sorted by Row identifier
**And** `schema_tables.csv` and `schema.csv` are generated from the same definitions, and a test fails if a written table or column is missing from them or a declared reference does not resolve

**Given** an output folder
**When** a command writes into it
**Then** it writes `manifest.csv` listing every table, the jar and its version, and a timestamp (the value of `--timestamp` when given), and no other table holds a timestamp
**And** it refuses, with exit code `2`, a non-empty folder that has no `manifest.csv` written by these jars, and otherwise removes only its own top-level CSV files before writing

### Story 1.3: Build Row identifiers from one kind registry

**Implements:** FR-7

As an agent workflow citing a row,
I want every row named the same way on every run,
So that a citation I copy today still points at the same row after the next extract.

**Acceptance Criteria:**

**Given** the kind registry in `core`
**When** an identifier is built for an object
**Then** it is `<estate>::<kind>::<qualified name>` with names joined along the kind's parent chain, parent first, with `.`, exact case kept, and `\`, `.` and `:` inside a name written `\\`, `\.` and `\:`
**And** an object with no natural parent has parent `_global`

**Given** the registry
**When** the tests run
**Then** a test fails if two kinds share a word, if a kind has no parent chain, or if an identifier is built from a GUID, file name, timestamp or hash

**Given** two objects that produce the same identifier in one table
**When** the table is written
**Then** both rows are written and `errors.csv` gets a row of kind `duplicate_identifier`

### Story 1.4: Read a PowerCenter export and list what was not read

**Implements:** FR-1, FR-5

As the Operator,
I want `extract` to read every XML file of an Informatica estate and tell me what it could not read,
So that I know how far the Knowledge Base can be trusted before anyone uses it.

**Acceptance Criteria:**

**Given** `knowledge/estates/infa`
**When** I run `java -jar build/inf2py-infa.jar extract knowledge/estates/infa`
**Then** it writes `knowledge/kb/infa/` with repository, folder, source, source field, target and target field tables, and prints counts read, skipped, not-read rows, errors and the output folder

**Given** any XML file read
**When** extraction finishes
**Then** every attribute, element and text node present and not read appears in `unparsed.csv` with a count, found by the recording wrapper and not by a hand-kept list
**And** a file that does not parse, or a reference that does not resolve, becomes an `errors.csv` row, the run continues, and the exit code is `3`; with no errors it is `0`

**Given** a shortcut to an object in another folder
**When** it is read
**Then** both the shortcut and the object it points at are recorded, with the link between them

**Given** the run
**When** it finishes
**Then** `coverage.csv` gives, per object type, the count found in the source files and the count written, and `manifest.csv` records `REPOSITORY_VERSION`

### Story 1.5: Read mappings, transformations and ports, with exact text

**Implements:** FR-1, FR-3

As Winston writing an as-is,
I want every mapping, mapplet, transformation, port and port connection, with every expression exactly as written,
So that I can describe the logic without ever opening Informatica.

**Acceptance Criteria:**

**Given** the mappings and mapplets of an estate
**When** `extract` runs
**Then** it writes tables for mappings, mapplets, instances, transformations, ports and connectors, including expressions, filter and join conditions, lookup conditions and SQL overrides, router groups and update strategies

**Given** an expression with leading spaces, one spread over several lines, and one starting with `-` or `=`
**When** it is extracted
**Then** a test confirms the text in the Knowledge Base is identical to the text in the source

**Given** a transformation type no table carries yet (for example a Java transformation)
**When** it is read
**Then** the transformation row is written with its type, and its unread content appears in `unparsed.csv`

### Story 1.6: Read sessions, workflows, links and parameters, with credentials withheld

**Implements:** FR-1, FR-8

As Winston describing how a group runs,
I want sessions with their overrides, workflows, worklets, tasks, links with conditions, and parameters with their values,
So that the run order, restart behaviour and parameter values are in the Knowledge Base.

**Acceptance Criteria:**

**Given** workflows and sessions in the export, and `.prm` files in `knowledge/estates/<tool>/parameters/`
**When** `extract` runs
**Then** it writes tables for sessions and their overrides (source filters, SQL overrides, connections), workflows, worklets, tasks, links with their conditions, and parameters and variables with their values from the `.prm` files, each value kept exactly

**Given** a parameter, variable or connection attribute whose name contains `password`, `passwd`, `pwd`, `secret`, `token`, `credential`, `apikey` or `api key` (any case)
**When** it is written
**Then** the row stays, its value cell is empty and its `withheld` column is `true`

### Story 1.7: Write the shared layer and column lineage

**Implements:** FR-4

As the common jar and every agent workflow,
I want the shared-layer tables of AD-4 for an Informatica estate,
So that steps 1 to 7 can work on Informatica and ODI groups in one shape.

**Acceptance Criteria:**

**Given** an extracted Informatica estate
**When** `extract` finishes
**Then** it writes `objects` (one row for every native row), `dependencies`, `entities` (with the complexity counts), `target_columns`, `source_columns` and `column_lineage`, with exactly the columns of AD-4 and layer `shared` in the schema

**Given** a target column
**When** its lineage is traced
**Then** `column_lineage` has one row per hop from the target (hop 1) back to the source columns, through every transformation and mapplet, with the expression at each hop and the native row it comes from
**And** a target column fed by a constant, sequence or variable still has a row giving the reason

**Given** a test
**When** it checks the shared layer
**Then** every `objects` row points at an existing native row, every native row has an `objects` row, and every reference in the shared tables resolves

### Story 1.8: Look rows up with `find`

**Implements:** FR-9

As an agent workflow with a limited context,
I want to ask the jar for a few rows instead of opening a CSV,
So that I get exactly what I need, with citations ready to copy.

**Acceptance Criteria:**

**Given** a Knowledge Base
**When** I run `find <kb-folder> <table> --id <id>` or `--name <pattern>` or `--where <column>=<value>`
**Then** it prints CSV: a header, at most 50 matching rows each with a `citation` column (`[kb:<row identifier>]`, escaped as in AD-13), and a line `more: <n>` when more rows matched

**Given** an unknown table or column
**When** `find` runs
**Then** it names the tables or columns that exist (from the schema) and exits with code `2`

### Story 1.9: Confirm the Informatica extractor against the samples

**Implements:** FR-26, NFR-4

As the Operator,
I want a report showing that the Knowledge Base holds what the export holds,
So that I can confirm the extractor before any agent relies on it.

**Acceptance Criteria:**

**Given** `knowledge/estates/infa` and `knowledge/estates/infa`
**When** `./build.sh confirm-infa` runs extract on both
**Then** it writes `Documents/implementation-artifacts/kb-confirmation-infa.md`: per estate and object type, the count in the source and the count in the Knowledge Base, every difference with its explanation (an `unparsed.csv` row, or an error), and the errors and not-read rows found
**And** every difference is explained or fixed

**Given** the same estate extracted twice with the same `--timestamp`
**When** the two output folders are compared
**Then** they are byte-identical

**Given** the report
**When** the Operator has read it
**Then** the Operator's confirmation is recorded in the report, and Epic 1 is not done until it is

## Epic 2: An ODI estate becomes a Knowledge Base you can trust

The same for a full ODI 12c export, with the same shared layer, so every later step works for both tools. The ODI format has no public schema, so the not-read list is the proof of coverage. Test estate: `knowledge/estates/odi`; wider check, when present: `~/etl-corpus/checkmate-odi` (no licence, never copied into the repository).

### Story 2.1: Read an ODI export, its models and topology, and list what was not read

**Implements:** FR-2, FR-5, FR-8

As the Operator,
I want `extract` to read every XML file of an ODI estate and tell me every object class and field it did not read,
So that I can trust a reader built without a published schema.

**Acceptance Criteria:**

**Given** `knowledge/estates/odi`
**When** I run `java -jar build/inf2py-odi.jar extract knowledge/estates/odi`
**Then** it reads the `SunopsisExport` files through the recording wrapper and writes `knowledge/kb/odi/` with models, datastores, columns, keys, and the topology (data servers, logical schemas, contexts), and prints counts read, skipped, not-read rows, errors and the output folder

**Given** any `Object class` or `Field name` in the export
**When** extraction finishes
**Then** it is either carried by a table or listed in `unparsed.csv` with a count; nothing is dropped
**And** bad XML and unresolved references become `errors.csv` rows (exit code `3`), and `coverage.csv` gives source and written counts per object class, with `OdiVersion` and `RepositoryVersion` in `manifest.csv`

**Given** a connection password, cipher text, or a field whose name matches the credential patterns of AD-7
**When** it is written
**Then** the row stays, its value is empty and `withheld` is `true`

### Story 2.2: Read mappings, components and expressions, with exact text

**Implements:** FR-2, FR-3

As Winston writing an as-is for an ODI group,
I want every mapping, reusable mapping, component, attribute and expression, and the physical design that says which knowledge module runs each step,
So that I can describe what the mapping does and how it is loaded.

**Acceptance Criteria:**

**Given** the mappings of an estate
**When** `extract` runs
**Then** it writes tables for mappings, reusable mappings, components (sources, targets, joins, filters, lookups, expressions, aggregates, sets, splitters), their attributes and connections, attribute expressions, and the physical nodes with the knowledge module and options each uses

**Given** an expression or filter with leading spaces, several lines, or a leading `-` or `=`
**When** it is extracted
**Then** a test confirms the text in the Knowledge Base is identical to the source

### Story 2.3: Read knowledge modules, packages, scenarios, load plans and variables

**Implements:** FR-2, FR-7

As Winston describing how an ODI group runs,
I want the knowledge modules with their text and options, packages and their steps, scenarios, load plans and their steps, variables, sequences and user functions,
So that the run order and the loading logic are in the Knowledge Base.

**Acceptance Criteria:**

**Given** an estate with knowledge modules, packages, scenarios and a load plan
**When** `extract` runs
**Then** it writes tables for each, with knowledge module task text kept exactly, package steps with their order and links (ok and ko), load plan steps with their structure, and variables, sequences and user functions with their definitions
**And** a knowledge module is marked standard or custom only where the export says so; otherwise the cell is empty

**Given** an object with no natural parent (a global variable, sequence or user function) and a scenario with a version
**When** its identifier is built
**Then** it uses parent `_global`, and a scenario is named `<name>@<version>`

### Story 2.4: Write the shared layer for ODI, and `find`

**Implements:** FR-4, FR-6, FR-9

As the common jar and every agent workflow,
I want the same shared-layer tables for an ODI estate as for an Informatica one,
So that no later step needs to know which tool a group came from.

**Acceptance Criteria:**

**Given** an extracted ODI estate
**When** `extract` finishes
**Then** it writes `objects`, `dependencies`, `entities`, `target_columns`, `source_columns` and `column_lineage` with exactly the columns of AD-4; `mapping_ids` and `workflow_ids` in `entities` hold the mappings and the packages or load plans that run them
**And** `dependencies` records package step to scenario, scenario to mapping, mapping to reusable mapping, and mapping to knowledge module

**Given** a target attribute
**When** its lineage is traced
**Then** `column_lineage` has one row per hop through every component back to the source attributes, with the expression at each hop

**Given** a test comparing an Informatica and an ODI Knowledge Base
**When** it reads the shared tables of both
**Then** their columns and schema rows are identical, and every reference in each resolves

**Given** an ODI Knowledge Base
**When** I run `java -jar build/inf2py-odi.jar find ...`
**Then** it behaves exactly as the infa jar's `find` (Story 1.8)

### Story 2.5: Confirm the ODI extractor against the samples

**Implements:** FR-26, NFR-4

As the Operator,
I want a report showing that the ODI Knowledge Base holds what the export holds,
So that I can confirm the reverse-engineered reader before any agent relies on it.

**Acceptance Criteria:**

**Given** `knowledge/estates/odi`, and `~/etl-corpus/checkmate-odi` when it is present
**When** `./build.sh confirm-odi` runs extract on them
**Then** it writes `Documents/implementation-artifacts/kb-confirmation-odi.md`: per estate and object class, source and Knowledge Base counts, every difference with its explanation, every not-read class and field with its count, and the errors
**And** a missing `~/etl-corpus` is reported as skipped, not as a failure

**Given** the same estate extracted twice with the same `--timestamp`
**When** the outputs are compared
**Then** they are byte-identical

**Given** the report
**When** the Operator has read it
**Then** the Operator's confirmation is recorded in the report, and Epic 2 is not done until it is

## Epic 3: Pick a group and get a confirmed handout

Mary proposes groups from the estate inventory, the Operator picks one, Mary writes the handout and the R12 list, and the group owner confirms it: the first result (PRD SM-1). The epic also brings in what every later agent step needs. First group: `wf_NIGHTLY_SALES` in `knowledge/estates/infa`. (On the samples the sources are not R12 tables; the R12 list is the list of source columns the group reads, under the same name and format.)

### Story 3.1: Slice a group for a step

**Implements:** FR-6, FR-9, NFR-4

As an agent workflow,
I want the tool jar to cut exactly the part of the Knowledge Base my step needs,
So that I work on one group and never on the whole estate.

**Acceptance Criteria:**

**Given** a Knowledge Base and `<tool>/<group>/group.csv` listing chosen mappings
**When** I run `slice <kb-folder> --step <step> --group <tool>/<group>`
**Then** it writes `<tool>/<group>/slice/<step>/` with the Knowledge Base's file names and columns and only the group's rows, including the shared-layer rows and `group_members.csv` (`row_id, object_id, reason`: chosen, or the dependency that pulled it in)
**And** the slice has its own `manifest.csv` (recording the arguments), schema files listing exactly its tables, and `errors.csv` and `unparsed.csv` limited to its rows

**Given** an R12 list or a list of named rows instead of a group
**When** I run `slice` with `--r12-list <csv>` or `--rows <csv>`
**Then** the slice holds those rows and what they depend on, and its units follow the per-step unit table of AD-11

**Given** a slice
**When** `find` is pointed at it
**Then** it answers from the slice only; `find` over a whole Knowledge Base is refused unless `--step 1` is given

**Given** a rerun for the same step
**When** the slice is cut again on unchanged input
**Then** the folder is byte-identical, and slices of other steps are untouched

### Story 3.2: Cut work units and packets

**Implements:** FR-9, NFR-7

As an agent workflow running on GPT-5.6 Sol,
I want my step's work handed to me as units, each with one packet holding everything about it already joined,
So that I can do one unit at a time, cite every fact, and stop and resume.

**Acceptance Criteria:**

**Given** a slice cut for a step
**When** `slice` finishes
**Then** it writes `units.csv` (`unit_id, position, title, packet`) and one packet per unit under `packets/<nnnn>.txt`, each fact followed by its citation copied from the Knowledge Base, files named by number and never by identifier

**Given** a unit larger than the packet limit (a `slice` setting, default 100,000 characters)
**When** it is cut
**Then** it is split into numbered units along the object's structure, never inside one transformation, component, expression or SQL text
**And** each part's packet begins with a summary of the other parts: their unit ids and the names and citations of what they hold, no content

**Given** a test with a mapping built to exceed the limit
**When** it is sliced with a small limit
**Then** no packet exceeds the limit and every fact of the unit is in exactly one packet

### Story 3.3: Join document parts, and keep questions and answers

**Implements:** FR-11, NFR-5

As an agent workflow writing a document,
I want to write it in parts and have the jar join them, with one shape for open questions and answers,
So that a long document never has to sit in my context, and a user's answer is never lost.

**Acceptance Criteria:**

**Given** `<output>.parts/<nnn>.md` files
**When** I run `assemble-doc <tool>/<group>/<output>.md`
**Then** it joins the parts in file-name order into `<output>.md`, the same bytes on every operating system, with the first line `Status: draft, not reviewed` (Story 3.6 adds the reviewed status)

**Given** the document has an `## Open questions` section
**When** it is assembled
**Then** each question has the form `### Q<n>. ...` with lines `Why it matters:`, `How to get the answer:` and `Answer:`, numbers unique within the output; a malformed question is reported and the exit code is `3`
**And** if the existing document holds text after an `Answer:` line that `<output>.answers.md` does not contain, it is not overwritten and the question is printed, so the answer can be recorded first

### Story 3.4: Gate a step, record it, and check the record

**Implements:** FR-11, FR-24, NFR-9

As the Operator,
I want one command that checks a step's outputs, writes a record when they pass, and lets the next step check that record,
So that no step starts on input that never passed, changed since, or has an open question unanswered.

**Acceptance Criteria:**

**Given** a step token from AD-15 (`1 2 3 4 5 6-design 6-stories 6a 7-<story>`)
**When** I run `java -jar build/inf2py-common.jar gate <step> <tool>/<group>`
**Then** it checks every citation in the step's outputs: `[kb:]` against the slice's `objects`, `[supplied:]` against `supplied/`, `[answer:<output>#Q<n>]` against that output's answers file
**And** it fails while any open question in scope has no answer, or an answered question is neither cited nor listed under `No change:`; it then runs the step's own checks (added by the story that builds the step) and writes `gate-<step>.csv` (`finding_id, check, file, row_id, message`)

**Given** no findings
**When** the gate finishes
**Then** it writes `gate-<step>.record.csv` (`file, sha256`) for every file in the step's fingerprint scope (AD-14), and `gate-<step>.record-info.csv` (`step, gated_on, record_hash`), with estate-wide files fingerprinted by the group's rows only
**And** assembled `<output>.md` files, `<output>.review.csv`, `progress.csv` and the gate's own files are never in scope, and gating unchanged files again on another day gives the same record hash

**Given** a record
**When** I run `gate --check <step> <tool>/<group>`
**Then** it recomputes the fingerprints and exits `0` only if the record exists and nothing changed; otherwise it names the changed or missing files and exits `3`
**And** a test changes one file in scope and one file out of scope and checks that only the first is detected

### Story 3.5: Add agent workflows to the BMAD agents' menus

**Implements:** FR-10, NFR-7, NFR-8, NFR-9

As the Operator,
I want each step to appear on its agent's menu in Copilot, working the same way,
So that I start every step from the agent that owns it, on a target system without Python.

**Acceptance Criteria:**

**Given** an agent workflow authored under `skills/<name>/SKILL.md`
**When** I run `./build.sh skills`
**Then** it is copied unchanged to `.agents/skills/<name>/`, and a test fails if a copy differs from its source

**Given** the menu overrides under `_bmad/custom/` for Mary, Winston, John and Amelia
**When** an agent is started in Copilot
**Then** its menu shows the migration items, each a `prompt` item naming its workflow's file by explicit path; no agent file is edited and nothing depends on Python or `uv`

**Given** the shared conventions file `skills/migration-conventions.md`
**When** any agent workflow runs
**Then** it follows it: list inputs, run `gate --check` on the previous step and stop if it fails, cut its slice with `slice` (AD-11), read the slice's schema, take units from `units.csv` one at a time, read only packets and `find` output, cite with the four forms, write parts and CSV companions, record progress, raise open questions, run its gate at the end, and print the jar commands for the Operator when it cannot run them
**And** a test checks every agent workflow file is under 600 lines and names no client-specific tool

### Story 3.6: Review any output, and audit a group

**Implements:** FR-25

As the Operator,
I want an independent review of any agent output and an audit I can run at any time,
So that nothing an AI wrote is treated as ready before it has been checked.

**Acceptance Criteria:**

**Given** the `migration-review` agent workflow (adapted from `bmad-review` and `bmad-code-review`) on every migration agent's menu
**When** I run it in a new chat on an output
**Then** it runs the step's gate, checks each citation against what the cited row says and that nothing of the group is missing, and writes only `<output>.review.csv` (`finding_id, kind, citation, file, message, resolution`; kind `error`, `question` or `reviewed`), one row per finding
**And** clear errors are listed for the output's agent to correct, unsettled points become open questions, and its last row has kind `reviewed` with the gate's record hash only when no finding is open

**Given** a `reviewed` last row whose record hash matches the step's current record
**When** `assemble-doc` runs
**Then** the first line is `Status: reviewed <yyyy-mm-dd>`; if the hash differs, it is `Status: draft, not reviewed`

**Given** a group folder
**When** I run `java -jar build/inf2py-common.jar audit <tool>/<group>`
**Then** it recomputes every gate record without rewriting any, runs each recorded gate's checks without writing gate files, and writes only `audit.csv` with each step's state (passed, changed since, failed, not reached)

### Story 3.7: Step 1: propose groups and choose one

*Changed 2026-12-08 (build decision D130): Mary no longer proposes groups or an order; the Operator names the mappings and Mary records them. The first acceptance criterion below is the story as first built.*

**Implements:** FR-12

As the Operator,
I want Mary to show me what the estate loads and propose groups with an order,
So that I can choose the first group knowing its size and what it depends on.

**Acceptance Criteria:**

**Given** a Knowledge Base
**When** I choose "Pick a group" on Mary's menu
**Then** Mary lists the entities from `entities` (via `find`), proposes groups with their mappings, workflows and complexity counts, and an order (small first, dimensions before the facts that carry their keys), each citing its rows
**And** after the Operator chooses, Mary writes `<tool>/<group>/group.csv` and runs `slice --step 1`

**Given** gate `1`
**When** it runs
**Then** it fails if a dependency of a chosen mapping (session, mapplet, lookup, parameter; in ODI package, scenario, knowledge module, variable) is not in `group_members.csv`, and passes on `wf_NIGHTLY_SALES`

### Story 3.8: Step 2: write the handout and the R12 list

**Implements:** FR-13

As the group owner,
I want a short handout of where each target column comes from and the logic that fills it,
So that I can check it quickly before deeper work starts.

**Acceptance Criteria:**

**Given** a passed gate `1`
**When** I choose "Source-to-target handout" on Mary's menu
**Then** Mary works through the step-2 slice unit by unit and writes `handout.parts/`, `handout.csv` (`line_id, target_column_id, source_ids, logic, citations`) and `r12-list.csv` (`source_column_id, already_mapped`), with every expression as extracted and every line cited

**Given** gate `2`
**When** it runs
**Then** it fails if a target column of the group, or a source column the group reads, is missing, and passes on `wf_NIGHTLY_SALES`

### Story 3.9: Step 3: record the group owner's confirmation

**Implements:** FR-14

As the Operator,
I want the group owner's confirmations and corrections recorded line by line,
So that later steps build only on a handout someone who knows the workflows has checked.

**Acceptance Criteria:**

**Given** a passed gate `2` and the group owner's response
**When** I choose "Record handout confirmation" on Mary's menu
**Then** Mary writes `handout-confirmations.csv` (`line_id, confirmation, citations`), one row per handout line: `confirmed`, `corrected` (each correction is an open question in `handout-confirmations.questions.md` whose answer, the group owner's correction, is recorded in `handout-confirmations.answers.md` and cited) or `open` (an open question in `handout-confirmations.questions.md`); `handout.csv` is never changed

**Given** gate `3`
**When** it runs
**Then** it fails while any handout line has no row in `handout-confirmations.csv` or an open line has no answer

**Given** `wf_NIGHTLY_SALES` taken through steps 1 to 3, with confirmations written by the build for test and marked as such
**When** `migration-review` and gate `3` have run
**Then** the handout is reviewed and gated: the first result (SM-1)

## Epic 4: The group's R12 columns are mapped to Fusion HCM and confirmed

Step 4, following the R12 to Fusion HCM note (sections 3, 6 to 9 and 14) and AD-17: rules first, the agent picks only among real candidates, the jar checks every name, and the HCM team decides what is routed to it. Inputs handed over by people are in `knowledge/estates/hcm/`, produced with the queries and templates in `knowledge/estates/hcm/queries/`; everything the jars and Mary write is in `hcm/master/`. Informatica and ODI estates never share HCM files. Built and tested on a hand-made fixture until real inputs arrive.

### Story 4.1: Build the step-4 test fixture

**Implements:** FR-15, FR-16, FR-17, FR-18 (test data)

As the builder of step 4,
I want a small, realistic R12 group with its Fusion counterpart, all marked as test data,
So that every part of the HCM step can be built and tested before real inputs exist.

**Acceptance Criteria:**

**Given** the fixture plan of PRD addendum D
**When** the fixture is built
**Then** `knowledge/estates/infa/` holds a small hand-written PowerCenter export with one mapping reading `PER_JOBS` and `PER_GRADES` (including flexfield columns, a lookup column and surrogate keys) into a job dimension, and `knowledge/estates/hcm/` holds, in the formats of AD-17: R12 inputs (`r12/columns.csv`, `flexfields.csv`, `lookups.csv`, `lookup-values.csv`), a hand-written subset of the Fusion columns of `PER_JOBS_F`, `PER_JOBS_F_TL`, `PER_GRADES_F`, `PER_GRADES_F_TL` as `fusion/columns-export.csv`, `fusion/release.txt`, `fusion/flexfields.csv`, `fusion/lookup-values.csv`, a few `hdl/mapping.csv` rows, a `rules/lookup-map.csv`, a `history.csv` row for each date-effective table, seed rules from the note's catalogue, about 20 golden mappings, and a `settings.csv` with test values for every setting of AD-17
**And** `knowledge/estates/hcm/ref/` holds one short hand-written test document (not Oracle content) with its `documents.csv` row, so reference facts can be tested
**And** every fixture file says it is test data in its first line or a `README.md` beside it, and covers at least: an exact match, a table rename, a `_TL` name rule, effective dates, a surrogate key, a flexfield segment, a lookup needing translation, a lookup covered by the code map, an HDL mapping decision, a two-table join path, a split, a grain change and a "no equivalent"

**Given** the public phase-1 groups (`wf_NIGHTLY_SALES` in `infa-sample`, the ODI dimension in `odi-sample`), whose sources are not R12 tables
**When** their step-4 inputs are written
**Then** `knowledge/estates/hcm/` and `knowledge/estates/hcm/` hold a hand-written test mapping, marked as test data: `r12/columns.csv` and `fusion/columns-export.csv` both list the group's own source columns, one exact-match rule maps each source column to itself, each source table has a one-table join path to itself, and `golden/golden.csv` and `settings.csv` hold test values so `hcm-calibrate` and `hcm-merge` run
**And** these groups go through the same `hcm-*` commands and gate `4` as any other group, with nothing special-cased, so they can continue to steps 5 to 7
**And** the R12 fixture group stops at step 4: it tests the HCM step only

**Given** pages of Oracle's Tables and Views for HCM saved by a person
**When** they are placed in `knowledge/estates/hcm/fusion-pages/`, or Oracle documents in `knowledge/estates/hcm/ref/`
**Then** those folders are git-ignored (except the README of `ref/`), so Oracle content is never committed

### Story 4.2: Import the Fusion tables and columns

*Epic 4 as built was replaced on 2026-12-08 by build decision D135: step 4 is a checklist Mary follows, with two checks kept in the tool. The commands `hcm-match`, `hcm-candidates`, `hcm-calibrate` and `hcm-merge` and the reference facts (Story 4.7) are removed; `hcm-import-fusion` stays. The stories below are as first written; the build report has the change.*

**Implements:** FR-16

As Mary choosing a Fusion column,
I want the jar to turn the offline copy of Tables and Views, the column list exported from Fusion, or both, into one column list,
So that candidates come only from Fusion columns that really exist, without the jar ever touching the network.

**Acceptance Criteria:**

**Given** HTML pages in `knowledge/estates/hcm/fusion-pages/` (option A), `knowledge/estates/hcm/fusion/columns-export.csv` (option B), or both
**When** I run `hcm-import-fusion`
**Then** it writes `knowledge/kb/hcm/fusion/columns.csv` (`table, column, data_type, length, not_null, comments, flexfield, release, page`) from each page's columns table and each export row, skipping audit tables whose name ends in `_`, with `release` from `fusion/release.txt`
**And** when both are given, a column present in only one of them is kept and listed in `errors.csv` as a difference, and a description is taken from the pages when the export has none
**And** a page it cannot read becomes an `errors.csv` row and the run continues

**Given** the fixture's hand-written column subset as `fusion/columns-export.csv`
**When** no pages are present
**Then** `columns.csv` holds exactly the export's columns

### Story 4.3: Match R12 columns by triage and rules

**Implements:** FR-15

As the HCM team,
I want every R12 column first run through triage and a rule catalogue I own,
So that most columns are settled by rules we can read and correct, and only the hard ones need judgement.

**Acceptance Criteria:**

**Given** a group's `r12-list.csv`, the R12 and Fusion inputs, `hdl/mapping.csv` when given, and `rules/rules.csv` (`rule_id, group, precedence, match, target_table, target_column, filter, status, base_confidence, source, owner, verified`, with `match` as `key=value` pairs joined by `;`)
**When** I run `hcm-match --group hcm/<group>`
**Then** it writes `hcm/<group>/matches.csv`: per column, the first rule that fired in precedence order (H1, H2 from the HDL mapping, then T, X, C, S, R, E, F), its target, filter, status and base confidence, or "no rule fired"
**And** every run re-runs every row, so a rule change re-matches what it touches, and a human decision (H1, from `rules/learned.csv` and golden) is never overridden

**Given** the guard rules
**When** a match is made
**Then** G1 (target exists in `fusion/columns.csv`), G2 (types compatible), G3 (description similarity), G4 (unverified rule) and G5 (two R12 columns onto one target) adjust or route the row as in the note
**And** F rules match an R12 flexfield segment (`r12/flexfields.csv`) to the Fusion segment and column that holds it (`fusion/flexfields.csv`); an H2 row is unverified until the HCM team accepts it
**And** a column with a lookup type carries "lookup translation available" when `rules/lookup-map.csv` covers all its codes and "lookup translation required" otherwise (X4, R8), a surrogate key is marked as a key whose values differ in Fusion (E3), and a split or grain change records its join and filter and is always routed to review

**Given** the fixture
**When** `hcm-match` runs
**Then** each rule case the fixture covers produces the expected row

### Story 4.4: Join paths, ranked candidates, and Mary picks among them

**Implements:** FR-16

As Mary,
I want the jar to give me a short list of real Fusion candidates for each column no rule matched,
So that I choose with judgement but can never invent a table or column.

**Acceptance Criteria:**

**Given** the columns with "no rule fired"
**When** I run `hcm-candidates --group hcm/<group>`
**Then** it writes `groups/<group>/candidates.csv`: per column, up to 10 Fusion columns ranked by token overlap of names and descriptions, by type compatibility and by accepted `maps_to` facts (Story 4.7), with the score, the margin between the first and second candidate, and the facts that backed each candidate

**Given** a passed gate `3`
**When** I choose "HCM mapping" on Mary's menu
**Then** Mary runs `gate --check 3`, cuts `slice/4/` with `--r12-list r12-list.csv` (one unit per source table), and for each unit first writes its rows of `groups/<group>/join-paths.csv` (`r12_table, seq, fusion_table, join_condition, row_filter, citations`: which Fusion tables hold the table's data, how they join, which date-effective and language rows count), each cited; then she runs `hcm-match` and `hcm-candidates`, and works unit by unit, with the accepted facts for each column shown in its packet
**And** she writes `groups/<group>/picks.csv` (`source_column_id, seq, target_table, target_column, filter, status, confidence, reason, sources`): only candidates from `candidates.csv`, or `no_equivalent`, one row per target of a split; an unsettled point is an open question in `groups/<group>/picks.questions.md`; then she runs `hcm-merge`

**Given** `groups/<group>/picks.csv`
**When** `hcm-merge` validates it
**Then** a pick that is not among the column's candidates, a target that does not exist, a join path naming a Fusion table that does not exist, or a value not allowed is reported and nothing is merged

### Story 4.5: Score confidence, set the threshold, and route rows to review

**Implements:** FR-17, FR-18

As the HCM team,
I want only the rows that need us sent to us, with a sample of the rest for spot checks,
So that our time goes to the hard rows and the threshold is set by evidence, not by the agent's own rating.

**Acceptance Criteria:**

**Given** `golden/golden.csv`
**When** I run `hcm-calibrate`
**Then** it writes `threshold.csv`: the lowest confidence at which rows matched by the pipeline agree with the golden set, with the agreement rate by status

**Given** matches and picks
**When** I run `hcm-merge --group hcm/<group>`
**Then** each row's confidence combines the rule's base confidence (for H2, `hdl_base_confidence`), the candidate margin, accepted facts, Mary's rating and the guard results with the weights of `settings.csv`, never Mary's rating alone, and the spot-check sample uses its `spot_check_rate`
**And** a setting missing from `settings.csv` is reported as an error with exit code `3`, so gate `4` cannot pass until a person sets it
**And** it writes `reviews/to-review-<group>.csv` with a `row_kind` column: every join path (`join_path`), and (`column`) every row below the threshold, every split, merge, grain change, `no_equivalent` and unverified-rule row, plus a spot-check sample of the rows above the threshold, and adds the group's rows to `mapping-sheet.csv` with the identity and stage-1 columns and `row_id` of AD-17

### Story 4.6: Merge the HCM team's reviews and close step 4

**Implements:** FR-17, FR-18, FR-24

As the Operator,
I want the HCM team's decisions merged into the mapping sheet and turned into rules for next time,
So that the group's mapping is confirmed and each later group runs faster.

**Acceptance Criteria:**

**Given** `knowledge/estates/hcm/reviews/review-<group>-<n>.csv` returned by the HCM team (`row_id, action, target_table, target_column, note`)
**When** `hcm-merge` runs again
**Then** it validates the file (actions `accept`, `change`, `reject`, `needs_functional_input`; changed targets exist; no routed row without an action) and refuses an invalid file with the reasons
**And** once every routed row of the group has an action, it writes `landing-layout.csv` (`fusion_table, fusion_column, data_type, length, held_from, groups`; `held_from` from `history.csv`): every Fusion table and column the estate's accepted join paths and final rows use, the layout the phase-1 code reads
**And** it writes the reviewed join paths to `hcm/master/join-paths.csv` with their `row_id` (`<estate>::join::<group>.<r12_table>.<seq>`) and review action, adds the review columns to `mapping-sheet.csv` without overwriting earlier columns, sets each row's status (Direct, Direct with filter, Split or merge, No equivalent, Out of scope, Open), and writes accepted and changed decisions to `rules/learned.csv` as H1 rules

**Given** gate `4`
**When** it runs
**Then** it fails while an R12 table of the group has no accepted join path, an R12 list row of the group has no mapping-sheet row with a final status, a routed row has no HCM team action, an enabled R12 flexfield column lands on no Fusion flexfield column without the status `No equivalent` or `Out of scope`, or a date-effective Fusion table (one with an `EFFECTIVE_START_DATE` column) on an accepted join path has no `history.csv` row; it fingerprints the mapping sheet and join paths by the group's rows only, and the estate's `knowledge/estates/hcm/` files

**Given** a confirmed mapping sheet
**When** any gate from `4` on runs
**Then** it checks every `[map:]` citation against the `row_id`s of `mapping-sheet.csv`
**And** the common jar's `find` answers over the mapping sheet and the group's work files, with the same output as the tool jars' `find` (at most 50 rows, a `citation` column, `more: <n>`)

**Given** the fixture group taken through steps 1 to 4, with reviews written by the build for test and marked as such
**When** gate `4` and `migration-review` have run on `groups/<group>/picks.csv`
**Then** the mapping is confirmed for the fixture group, and a second run of the same group uses the learned rules

### Story 4.7: Reference facts from downloaded documents

**Implements:** FR-16, NFR-6

As Mary choosing a Fusion column,
I want the useful points of Oracle's guides, HDL templates and white papers as checked facts,
So that a pick can rest on what a document says, without the document in my context and without a fact the jar has not checked.

**Acceptance Criteria:**

**Given** documents in `knowledge/estates/hcm/ref/` (`.html` or `.txt`) listed in `knowledge/estates/hcm/ref/documents.csv`
**When** I choose "Reference facts" on Mary's menu (outside the step chain, once per document)
**Then** Mary reads the document one section at a time and writes rows of `hcm/master/facts.csv` (`fact_id, doc_id, location, quote, r12_table, r12_column, fusion_table, fusion_column, kind`; kind `maps_to`, `lands_in` or `note`), each with the passage it rests on copied word for word

**Given** `facts.csv`
**When** `hcm-merge` runs
**Then** a fact whose quote is not found word for word in its document (after collapsing runs of white space), whose document is not in `documents.csv`, or whose Fusion table or column is not in `fusion/columns.csv` is reported and never used
**And** a fact is used only once `knowledge/estates/hcm/fact-decisions.csv` (`fact_id, decision, decided_by, note`) accepts it: it then raises its candidate's rank (`weight_fact`), appears in the step-4 packet of its column, and can be cited as `[ref:<fact_id>]`, which every gate from `4` on checks against the accepted facts

**Given** the fixture's test document
**When** a fact with an altered quote and a fact naming a Fusion column that does not exist are added
**Then** both are reported, and only the correct, accepted fact changes the ranking

## Epic 5: A developer can understand the group without opening Informatica or ODI

Step 5: Winston writes the as-is from the Knowledge Base and the to-be against the confirmed mapping, unit by unit, every statement cited (AD-11, AD-13, AD-19). Missing logic is asked for, never guessed. Ends with both phase-1 groups through step 5.

### Story 5.1: Step 5: write the as-is of each mapping

**Implements:** FR-11, FR-19

As a developer who will build the PySpark,
I want each mapping of the group described target column by target column,
So that I never need to open Informatica or ODI to know what it does.

**Acceptance Criteria:**

**Given** a passed gate `3` (the as-is needs nothing from Fusion, so it is written while step 4 runs) and `slice/5/` cut for the group, with one unit per mapping (split along its structure when over the packet limit)
**When** I choose "Write as-is" on Winston's menu
**Then** Winston runs `gate --check 3`, takes one unit at a time, reads its packet, and writes one part under `as-is.parts/`: what happens to each target column, and every filter, join, lookup, expression and update path, each statement cited with `[kb:]`, and records the unit in `progress.csv`, so the work can stop and resume
**And** anything of the unit he leaves undescribed goes in `as-is-not-described.csv` (`row_id, reason`)
**And** expressions and SQL are quoted exactly as in the packet, never rewritten

**Given** logic the export does not hold in full (a stored procedure call, a Java transformation, the SQL of a custom knowledge module, an unresolved reference)
**When** Winston reaches it
**Then** he writes an open question asking the user for it, and, once it is in `supplied/`, describes it like the rest with `[supplied:]` and flags it for the design
**And** something he cannot describe from the packet, `find` or supplied material is an open question, never a guess

### Story 5.2: Step 5: write how the workflows run the mappings

**Implements:** FR-19

As a developer,
I want the orchestration and operational behaviour of the group written down,
So that the PySpark runs in the same order, with the same parameters and the same restart and rerun behaviour.

**Acceptance Criteria:**

**Given** `slice/5/` with one unit per workflow, session set or ODI package and load plan
**When** Winston writes those units
**Then** each part covers the run order, link conditions, parameters and parameter files, failure and restart, and schedules, each cited
**And** the as-is always covers, where the group has them: incremental loads (watermarks such as `$$LastRunDate`, mapping variables, ODI journalising, deletes on the Fusion side), surrogate keys and sequences, slowly changing dimensions and merge rules, logging, reject rows and alerting, and safe reruns, and says so explicitly when the group has none of one

**Given** credentials withheld by the extractor
**When** a part refers to a connection
**Then** it names the connection by its Row identifier and never asks for or writes a credential

### Story 5.3: Step 5: write the to-be against the confirmed mapping

**Implements:** FR-20

As a developer,
I want, for each target, the Azure table, its columns and the rule that fills each column, written in Fusion names,
So that the design and the code start from the new sources, not from R12.

**Acceptance Criteria:**

**Given** the as-is, a passed gate `4` and the group's confirmed rows in `mapping-sheet.csv`
**When** I choose "Write to-be" on Winston's menu, which runs `gate --check 4` first
**Then** Winston writes `to-be.parts/` and `to-be.csv` (`target_column_id, rule, source_refs, replaces, citations`): for every target column, a rule or a constant, its Fusion source columns cited with `[map:]`, and the extracted expression it replaces cited with `[kb:]`, quoted exactly
**And** a source column whose mapping is `No equivalent`, `Out of scope` or a split is carried as the mapping sheet says, never re-decided
**And** in phase 1 the rule reads the Fusion tables and columns under the landing layout (`hcm/master/landing-layout.csv`); a source the layout does not hold is reported by gate 5; nothing about the HCM extract is designed
**And** a target that keeps history (SCD type 2, snapshots, append) reading a table whose `held_from` is later than the history the target holds gets an open question to the Operator: accept history from `held_from` only, or plan a one-off R12 historical load after phase 1

### Story 5.4: Gate 5

**Implements:** FR-24

As the Operator,
I want step 5 checked by the jar before step 6 can start,
So that a design is never built on an as-is or to-be with gaps, broken citations or open questions.

**Acceptance Criteria:**

**Given** `as-is.parts/`, `to-be.parts/` and their CSV companions
**When** `gate 5` runs
**Then** it fails when a citation does not resolve to a row of `slice/5/`, the mapping sheet or `supplied/`; when a transformation, port, filter, lookup or link of the slice is neither cited in the as-is nor listed in `as-is-not-described.csv` (`row_id, reason`); when a target column of the group has no row in `to-be.csv`; when a `to-be.csv` row cites no mapping-sheet row; or when an open question has no answer
**And** it fails unless both the gate `3` and the gate `4` records are valid
**And** with no findings it writes `gate-5.record.csv`, and `assemble-doc` writes `as-is.md` and `to-be.md`

### Story 5.5: Take both phase-1 groups through step 5

**Implements:** FR-19, FR-20, FR-25 (SM-4, SM-3 part)

As the Operator,
I want the Informatica and the ODI group through steps 1 to 5, reviewed,
So that we know the as-is and to-be work on both tools before design starts.

**Acceptance Criteria:**

**Given** the ODI dimension of `odi-sample` with the load plan that runs it
**When** it is taken through steps 1 to 4 (confirmations and reviews written by the build for test and marked as such)
**Then** gates `1` to `4` pass for it as they did for `wf_NIGHTLY_SALES`

**Given** both groups at gate `4`
**When** step 5 and `migration-review` have run on `as-is` and `to-be`
**Then** gate `5` passes for both, and the status line of each document reads `reviewed`
**And** a spot check of twenty as-is statements finds each one supported by the row it cites (SM-4); the result is recorded in `Documents/implementation-artifacts/as-is-spot-check.md`
**And** the as-is of each group is put to someone who knows the source tool, for the first half of SM-3

## Epic 6: The group is designed, planned and ready to build

Steps 6 and 6a: Winston's design and its checklist, John's user stories and test plan, then the readiness check, the jar's `ready` with John's `migration-readiness`, before any code is written (AD-15, AD-16, AD-19).

### Story 6.1: Step 6: write the design

**Implements:** FR-21, NFR-10

As the developer who will implement the group,
I want the PySpark programs, their load methods and their run order decided before code is written,
So that each story builds a known part and nothing is decided while coding.

**Acceptance Criteria:**

**Given** a passed gate `5` and `slice/6-design/`
**When** I choose "Write design" on Winston's menu
**Then** Winston runs `gate --check 5` and writes `design.parts/` and `design-programs.csv` (`program, mapping_id`): the programs the group needs, which mappings each covers, how each target is loaded (overwrite, append, merge, SCD2), the run order, and the shape of the code (notebook per mapping or per program, which Azure service, whether the run order becomes a pipeline)
**And** the design is like for like: it changes how the logic runs, never what it computes, and plans the PySpark work for everything the as-is flagged (supplied logic, lookups needing translation, keys whose values differ in Fusion)

**Given** the design checklist
**When** Winston writes `design-checklist.csv`
**Then** it has exactly the nine items of AD-16, each `settled` with citations or `not_applicable` with the reason; an item he cannot settle from the as-is, to-be or supplied material is an open question

### Story 6.2: Gate 6-design

**Implements:** FR-24

As the Operator,
I want the design counted against the group before stories are written,
So that no mapping is forgotten and no target is loaded twice.

**Acceptance Criteria:**

**Given** the design and its CSV companions
**When** `gate 6-design` runs
**Then** it fails when a mapping of the group belongs to no program, a target is loaded by two programs, `design-checklist.csv` does not hold exactly the nine items or one has neither `settled` nor `not_applicable` with a reason, an item flagged in the as-is is not cited by the design, a citation does not resolve, or an open question has no answer
**And** with no findings it writes `gate-6-design.record.csv`, and `assemble-doc` writes `design.md`

### Story 6.3: Step 6: write the user stories and the test plan

**Implements:** FR-22, FR-24

As Amelia,
I want one story per piece of work, each traced to the design, and a test plan derived from the as-is,
So that I implement one story at a time and each one can be checked.

**Acceptance Criteria:**

**Given** a passed gate `6-design`
**When** I choose "Write stories and test plan" on John's menu
**Then** John runs `gate --check 6-design` and writes each story as `stories/<story_id>.parts/` with acceptance criteria and citations, joined by `assemble-doc` into `stories/<story_id>.md`, and `stories/index.csv` (`story_id, design_items, target_column_ids`)
**And** he writes `test-plan.parts/` and `test-cases.csv` (`case_id, rule_row_id, story_id`): a case for every filter, every branch of every conditional expression, every lookup with no match and every update path, each citing its row

**Given** gate `6-stories`
**When** it runs
**Then** it fails when a program or checklist item of the design is in no story, a story cites no design item, a target column of the group is in no story or in two, a filter, lookup or update-path row of the slice has no test case, a case names an unknown story, or an open question has no answer; with no findings it writes the record, and `assemble-doc` writes `test-plan.md`

### Story 6.4: Step 6a: check the group is ready

**Implements:** FR-27

As the Operator,
I want the outputs of steps 1 to 6 checked together before any code,
So that a developer can implement each story without asking or guessing anything.

**Acceptance Criteria:**

**Given** a group at gate `6-stories`
**When** I run `ready <tool>/<group>`
**Then** it recomputes every gate record of steps 1 to 6 and fails when one is missing or a fingerprint differs, an open question has no answer, a citation does not resolve, or a design checklist item is neither settled nor not applicable

**Given** `ready` passes
**When** I choose "Readiness check" on John's menu, in a new chat
**Then** John runs `migration-readiness` and writes `readiness.parts/` with the findings, each naming the step it belongs to, and `readiness.csv` (`verdict`: `PASS`, `CONCERNS` or `FAIL`)
**And** on FAIL each finding goes back to its step; on CONCERNS each finding becomes an open question to the Operator in `readiness.questions.md`, and answering it is the decision

**Given** `gate 6a`
**When** it runs
**Then** it runs the checks of `ready`, reads `readiness.csv`, and passes on `PASS` or on `CONCERNS` with every question answered, writing `gate-6a.record.csv`; it fails on `FAIL`

### Story 6.5: Take both phase-1 groups through step 6a

**Implements:** FR-21, FR-22, FR-25, FR-27

As the Operator,
I want both groups designed, planned and ready,
So that step 7 starts on both tools with nothing open.

**Acceptance Criteria:**

**Given** `wf_NIGHTLY_SALES` and the ODI dimension at gate `5`
**When** steps 6 and 6a and `migration-review` have run on the design, stories and test plan
**Then** gates `6-design`, `6-stories` and `6a` pass for both, and each document's status line reads `reviewed`

## Epic 7: PySpark for a group, end to end on both tools

Step 7: Amelia implements one story at a time as plain `.py` files with citation markers and a column ledger, checked as text by gate `7-<story>` (AD-20) and reviewed as code. Phase 1 ends when both groups are taken from export to PySpark (SM-2).

### Story 7.1: Step 7: implement a story

**Implements:** FR-11, FR-23, NFR-9, NFR-10

As Amelia,
I want to translate each expression of my story into PySpark from the slice, with a ledger of every target column,
So that the code does what the source did, and anyone can trace each line back to the row it comes from.

**Acceptance Criteria:**

**Given** a passed gate `6a` and `slice/7-<story_id>/`
**When** I choose "Implement story" on Amelia's menu and name a story
**Then** Amelia runs `gate --check 6a`, cuts `slice/7-<story_id>/` with `--rows` from the story's `target_column_ids`, and writes the story's code under `code/<story_id>/` as `.py` files, never touching another story's folder, each code block preceded by its citation markers (`# [kb:<id>]`, one per line), and writes `ledger-<story_id>.csv` (`target_column_id, row_id, original_expression, code_file, code_marker, status`)
**And** she uses only the libraries the design checklist allows, reads Fusion tables and columns under their names as the to-be says, and keeps the load method and run order of the design

**Given** an expression with no settled translation (a function the design does not cover, a data type the to-be leaves open)
**When** Amelia reaches it
**Then** she writes an open question, never a guess, and the story stops until it is answered

### Story 7.2: Gate 7 for a story

**Implements:** FR-23, FR-24

As the Operator,
I want each story's code checked as text against the ledger and the group,
So that no target column is missed and code and ledger never disagree, with nothing needed but Java.

**Acceptance Criteria:**

**Given** a story's code and `ledger-<story_id>.csv`
**When** `gate 7-<story_id>` runs
**Then** it fails when a target column of the story is not in the ledger, a ledger marker is not in the code, a marker cites something that does not exist, or an open question has no answer
**And** when the story listed last in `stories/index.csv` is gated, it also fails when a transformation of the group is neither cited by a code block nor listed in `design-programs.csv` or the design checklist with its reason
**And** with no findings it writes `gate-7-<story_id>.record.csv`

### Story 7.3: Review the code and audit the group

**Implements:** FR-25

As the Operator,
I want each story's code reviewed against its slice and design, and the whole group audited at the end,
So that fluent but wrong code is caught before anyone deploys it.

**Acceptance Criteria:**

**Given** a story at gate `7-<story_id>`
**When** `migration-review` runs on its code in a new chat, with the code lens adapted from `bmad-code-review`
**Then** it checks each block against the rows it cites, the to-be rule of each column and the story's test cases, sends clear errors back to Amelia, turns unsettled points into open questions, and writes `code-<story_id>.review.csv` with its last row `reviewed` only when nothing is open

**Given** every story of the group reviewed
**When** I run `audit <tool>/<group>`
**Then** every gate record of steps 1 to 7 is recomputed and passes, and no cited Knowledge Base row or supplied file has changed since its gate

### Story 7.4: Take both phase-1 groups to PySpark and close phase 1

**Implements:** FR-23 (SM-2, SM-3)

As Kamal,
I want `wf_NIGHTLY_SALES` and the ODI dimension each taken from export to reviewed PySpark,
So that phase 1 is shown to work end to end on both tools.

**Acceptance Criteria:**

**Given** both groups at gate `6a`
**When** every story of each group is implemented, gated and reviewed, and `audit` passes
**Then** both groups have reviewed PySpark produced with only the jars and the agent workflows (SM-2)
**And** one set of generated code is put to someone who knows the source tool, completing SM-3
**And** `Documents/implementation-artifacts/phase-1-report.md` lists, per group, the gates passed, the reviews, the open questions asked and how they were answered, the SM-3 and SM-4 results, and what was written by the build for test and marked as such
