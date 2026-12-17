---
name: 'POC-Inf2PySpark phase 1'
type: architecture-spine
purpose: build-substrate
altitude: feature
paradigm: 'pipes and filters over a file blackboard; ports and adapters inside each jar'
scope: 'Three jars from one source tree (Informatica: extract, slice, find; ODI: extract, slice, find; common: gates, HCM mapping engine, readiness, audit, find, assemble-doc) and the agent workflows for steps 1 to 7 and 6a, added to the existing BMAD agents and run in GitHub Copilot'
status: final
created: '2026-11-26'
updated: '2026-11-27'
binds: [FR-1, FR-2, FR-3, FR-4, FR-5, FR-6, FR-7, FR-8, FR-9, FR-10, FR-11, FR-12, FR-13, FR-14, FR-15, FR-16, FR-17, FR-18, FR-19, FR-20, FR-21, FR-22, FR-23, FR-24, FR-25, FR-26, FR-27, NFR-1, NFR-2, NFR-3, NFR-4, NFR-5, NFR-6, NFR-7, NFR-8, NFR-9, NFR-10]
sources:
  - Documents/planning-artifacts/prds/prd-POC-Inf2PySpark-2026-11-26/prd.md
  - Documents/planning-artifacts/prds/prd-POC-Inf2PySpark-2026-11-26/addendum.md
  - Documents/planning-artifacts/migration-plan.md
  - Documents/planning-artifacts/briefs/brief-POC-Inf2PySpark-2026-11-26/brief.md
  - docs/reference/r12-to-fusion-mapping-agent.md
  - ~/office-work/POC-OBIEE-2-PBI/documents/planning-artifacts/architecture/architecture-POC-OBIEE-2-PBI-2026-11-23/ARCHITECTURE-SPINE.md
companions: []
---

# Architecture Spine — POC-Inf2PySpark phase 1

"Step N" means a step of the migration plan; its exact token is fixed in AD-15. "Agent workflow" means a skill on a BMAD agent's menu; plain "workflow" means an Informatica workflow.

## Design Paradigm

**Pipes and filters over a file blackboard.** Every step reads files and writes files. No step calls another, nothing is shared in memory, and the Operator starts each step by hand. A step may start only when the gate record of the step before it is valid (AD-14).

**Ports and adapters inside each jar.** Readers turn one source format into a model; the core does identifiers, lineage, slicing and checking; writers turn the model into CSV and text.

```mermaid
flowchart LR
    subgraph inputs[Input, handed over as files]
        EI[knowledge/estates/infa]
        EO[knowledge/estates/odi]
        HI[knowledge/estates/hcm]
        SU[TOOL/GROUP/inputs]
    end
    subgraph jars[Jars - no AI]
        IJ[infa jar: extract, slice, find]
        OJ[odi jar: extract, slice, find]
        CJ[common jar: gate, hcm, ready, audit, find, assemble-doc]
    end
    subgraph agents[Agent workflows - GitHub Copilot, GPT-5.6 Sol]
        AG[Mary, Winston, John, Amelia]
    end
    EI --> IJ --> KBI[(knowledge/kb/INFA-ESTATE)]
    EO --> OJ --> KBO[(knowledge/kb/ODI-ESTATE)]
    KBI --> IJ
    KBO --> OJ
    IJ --> SL[(<tool>/ESTATE/GROUP/slice/STEP)]
    OJ --> SL
    SL --> AG
    SU --> AG
    AG --> WF[(<tool>/ESTATE/GROUP outputs)]
    HI --> CJ
    WF --> CJ
    CJ --> GR[(gate records and findings)]
```

| Layer | Package | May depend on |
| --- | --- | --- |
| Command line, one per jar | `inf2py.cli.infa`, `inf2py.cli.odi`, `inf2py.cli.common` | its jar's packages below |
| Inbound adapters | `inf2py.in.powercenter`, `inf2py.in.odi` (tool jars); `inf2py.in.kb` (reads any CSV folder these jars wrote, and the HCM and work files) | `core`, `shared` |
| Tool core | `inf2py.infa`, `inf2py.odi` | `core`, `shared` |
| Common steps | `inf2py.gate`, `inf2py.hcm`, `inf2py.ready` | `core`, `shared`, `in.kb` |
| Outbound adapters | `inf2py.out` | `core`, `shared` |
| Shared | `inf2py.shared` (shared-layer table definitions), `inf2py.core` (CSV contract, identifiers and kind registry, schema, packets, fingerprints) | Java standard library only |

## Invariants & Rules

```mermaid
flowchart TD
    cli_infa[cli.infa] --> in_pc[in.powercenter]
    cli_infa --> infa[infa]
    cli_infa --> out[out]
    in_pc --> infa
    cli_odi[cli.odi] --> in_odi[in.odi]
    cli_odi --> odi[odi]
    cli_odi --> out
    in_odi --> odi
    cli_common[cli.common] --> gate[gate]
    cli_common --> hcm[hcm]
    cli_common --> ready[ready]
    cli_common --> out
    gate --> in_kb[in.kb]
    hcm --> in_kb
    ready --> in_kb
    infa --> shared[shared]
    odi --> shared
    gate --> shared
    hcm --> shared
    ready --> shared
    out --> shared
    in_kb --> shared
    shared --> core[core]
    core --> jdk[java.base + java.xml]
```

### AD-1 — The file system is the boundary between the jars and the agents [ADOPTED]

- **Binds:** all FRs, NFR-3, NFR-6, NFR-8
- **Prevents:** an agent correcting extracted data in place, and the correction vanishing on the next extract; a jar depending on an AI service.
- **Rule:** no jar calls an AI service or a network. No agent workflow writes into `knowledge/kb/`, into a `slice/` folder, or into a file the writer table (Structural Seed) gives to someone else. An agent that finds the Knowledge Base wrong says so as an open question; the fix goes into a jar or the export. No file an agent reads holds data from R12, Fusion or Azure: only metadata, code and the files listed in the writer table.

### AD-2 — Every file has exactly one writer [ADOPTED]

- **Binds:** FR-10 to FR-25, FR-27
- **Prevents:** two steps, or an agent and a person, overwriting each other's output.
- **Rule:** the writer of each file is fixed by the writer table under *Structural Seed*. A step that needs to add to another's file writes its own file. An agent writes a document only as parts in `<output>.parts/`; `assemble-doc` is the only writer of `<output>.md`.

### AD-3 — Three jars from one source tree; formats only in adapters

- **Binds:** FR-1 to FR-9, FR-12, FR-15 to FR-18, FR-24, FR-26, FR-27, NFR-2
- **Prevents:** Informatica and ODI code entangling; copies of tool-independent code drifting; an agent guessing which jar runs a gate; XML details spreading into the core.
- **Rule:** one source tree builds three jars. The **infa jar** holds `cli.infa`, `in.powercenter`, `infa`; the **odi jar** holds `cli.odi`, `in.odi`, `odi`; the **common jar** holds `cli.common`, `gate`, `hcm`, `ready`. `core`, `shared`, `in.kb` and `out` are compiled into each jar that uses them from the one copy in the tree. A tool package never imports the other tool's packages. Only `in.powercenter`, `in.odi` and `in.xml` (the one recording wrapper of AD-6, compiled into both tool jars and never into the common jar) know XML; nothing else holds XML types. The common jar reads only shared-layer tables (AD-4), work files and HCM files, never a native table. Every gate, the HCM engine, readiness and audit run through the common jar, whatever tool the group came from.

### AD-4 — A Knowledge Base is native tables plus a fixed shared layer

- **Binds:** FR-1, FR-2, FR-4, FR-9, FR-12, FR-13, FR-24, FR-26
- **Prevents:** tool detail bent into one model; the two extractors writing the shared layer differently; the common jar unable to resolve a citation or count a group's objects.
- **Rule:** each tool jar writes **native tables** that follow its own XML (layer `infa` or `odi`), and the **shared layer** (layer `shared`) with exactly these tables and columns for both tools:

| Shared table | Row identifier | Columns |
| --- | --- | --- |
| `objects` | the native row's identifier | `row_id, kind, native_table, name, parent_id` — one row for **every** native row, so the common jar can resolve any `[kb:]` citation and count objects by kind |
| `dependencies` | `<from>-><to>` | `row_id, from_id, to_id, dependency` — object needs object (mapping uses mapplet, session runs mapping, package step runs scenario, mapping uses knowledge module) |
| `entities` | `<estate>::entity::<target table>` | `row_id, target_id, mapping_ids, workflow_ids, transformation_count, lookup_count, expression_count, sql_override_count, custom_km_count, parameter_count` |
| `target_columns` | `<estate>::tcol::<target>.<column>` | `row_id, object_id, target_id, column_name, data_type` |
| `source_columns` | `<estate>::scol::<source>.<column>` | `row_id, object_id, source_id, column_name, data_type` |
| `column_lineage` | `<estate>::hop::<target column>#<n>` | `row_id, target_column_id, hop, from_object_id, to_object_id, expression, native_id` — `hop` counts from the target (1) towards the source |

  A list in one cell is separated by `|`. `mapping_ids` and `workflow_ids` hold ODI mappings and their packages or load plans for an ODI estate. `group_members` is not a Knowledge Base table: `slice` writes it in the slice (AD-11).

### AD-5 — Estates are independent

- **Binds:** FR-4, FR-9, FR-15 to FR-18
- **Prevents:** a lineage, slice, mapping decision or citation reaching from one estate into another.
- **Rule:** a jar reads one estate per run. Every Row identifier, citation, lineage hop and group member carries the estate of the folder it is in. Each estate has its own HCM folder, mapping sheet and rule catalogue. A column found in an Informatica and an ODI estate is not linked by any tool; a person handles it.

### AD-6 — The jar never guesses, and finds unread content by observation [ADOPTED]

- **Binds:** FR-1, FR-2, FR-5, FR-26
- **Prevents:** a file reported as fully read while some of its content was dropped. For ODI, whose export has no public schema, this is the only proof of coverage.
- **Rule:** adapters read XML only through one recording wrapper. After each source file it reports every attribute, element and text node present and not read; for ODI, every `Object class` and `Field name` not read, with counts. These go to `unparsed.csv`. Anything that should have been captured and was not (bad XML, an unresolved reference, a duplicate identifier) goes to `errors.csv`. The two are never merged. `extract` also writes `coverage.csv`: per object type, the count found in the source files and the count written; it is the FR-26 comparison report.

### AD-7 — Source text is kept exactly [ADOPTED]

- **Binds:** FR-3, FR-8, FR-13, FR-19, FR-20, FR-23
- **Prevents:** a builder keeping only a readable form of an expression and discarding the authoritative one.
- **Rule:** every expression, filter, join condition, SQL override, knowledge module text and parameter value is written character for character, with no trimming. Where the source holds several forms of one text, each form has its own column. A credential is the only exception: a value is withheld when its name contains `password`, `passwd`, `pwd`, `secret`, `token`, `credential`, `apikey` or `api key` (any case), or it is cipher text; the cell is empty and the row's `withheld` column is `true`.

### AD-8 — Row identifiers are built one way

- **Binds:** FR-7, FR-11, FR-13, FR-19 to FR-24
- **Prevents:** a jar and an agent naming one row differently; two extractors choosing different parents or escapes; identifiers that break file systems.
- **Rule:** `<estate>::<kind>::<qualified name>`. `<estate>` is the name of the folder extracted: `infa` or `odi` since D129. `<kind>` comes from one **kind registry** in `core`, which also fixes each kind's parent chain; a test fails if two kinds share a word or a native table has no kind. The qualified name joins object names along the parent chain, parent first, with `.`; an object with no natural parent (an ODI global variable, sequence or user function) has parent `_global`; an ODI scenario is `<name>@<version>`. Inside a name, `\`, `.` and `:` are written `\\`, `\.` and `\:`. Names keep their exact case. An identifier is never built from a GUID, file name, timestamp or hash. Within one table, two rows with one identifier are both written, with an `errors.csv` row of kind `duplicate_identifier`. No file or folder is named after an identifier: packets and parts are numbered (`0001.txt`).

### AD-9 — One CSV contract [ADOPTED]

- **Binds:** FR-1 to FR-9, FR-15 to FR-18, FR-24, NFR-4, NFR-5
- **Prevents:** writers differing in quoting, order or encoding, which would break reruns and fingerprints.
- **Rule:** all CSV written by a jar goes through one writer class: UTF-8 without a byte-order mark, RFC 4180 quoting, `\n` line ends, a header row, columns in a fixed declared order, rows sorted by Row identifier. Every folder a jar writes has a `manifest.csv` listing its tables, the jar and its version, and a timestamp taken from `--timestamp` when given (so reruns can be byte-identical). No other table holds a timestamp. CSV files an agent writes (AD-16) follow the same quoting, encoding and header rules.

### AD-10 — Every Knowledge Base and every slice describes itself

- **Binds:** FR-6, FR-9, FR-10, all agent workflows
- **Prevents:** an agent guessing what a table holds or how two tables join; a schema that drifts from the data.
- **Rule:** every Knowledge Base and every slice contains `schema_tables.csv` (one row per table: what it holds, what one row means, its key, its layer `infa`, `odi` or `shared`) and `schema.csv` (one row per column: its meaning, whether it is the key, the table and column it refers to, and a note on anything to know before joining). Both are generated from the same table definitions the writer uses. A slice's schema lists exactly the tables in that slice. Every agent workflow reads the schema first: it is the agents' map of what exists and how to get it.

### AD-11 — Slices are cut per step, into packets

- **Binds:** FR-9, FR-12 to FR-23, NFR-7
- **Prevents:** a re-cut slice invalidating an earlier step's gate record; agents needing two readers; a step that works on a sample and fails on a real group because the context filled up.
- **Rule:** the tool jar that wrote the Knowledge Base cuts slices, and each step gets its own: `<tool>/<group>/slice/<step>/`. A slice has the Knowledge Base's file names and columns with fewer rows, including its shared-layer rows and `group_members.csv` (`row_id, object_id, reason`: chosen, or the dependency that pulled it in), plus its own manifest (recording the arguments it was cut with), schema, `errors.csv` and `unparsed.csv`. With it come `units.csv` (`unit_id, position, title, packet`) and one packet per unit under `packets/<nnnn>.txt`: everything about that unit already joined, each fact followed by its citation. A packet is at most **100,000 characters** (about 25,000 tokens, a fifth of GPT-5.6 Sol's 128K context); a larger unit is split into numbered units. A split follows the object's own structure (never inside one transformation, component, expression or SQL text), and each part's packet begins with a summary of the other parts of the same unit: their unit ids and the names and citations of what they hold, no content. The limit is a setting of `slice`, not a constant in the code. No agent step reads a whole Knowledge Base, slice or document. An agent workflow takes one unit, reads its packet, writes that unit's part, and adds `unit_id` to `progress.csv` beside its output, so it can stop and resume. Agent workflow files are under 600 lines.

  Each agent workflow cuts its own slice as its first command after `gate --check`. `slice` takes `--step <token>` and one selection: `--group <group folder>` (the mappings of `group.csv` and everything reachable from them), `--r12-list <csv>` (the source columns listed and their lineage), or `--rows <csv>` (named Knowledge Base rows and their dependencies). Units per step:

| Step | Selection | One unit per |
| --- | --- | --- |
| `1` | none: `find` over the Knowledge Base, and the estate inventory | inventory entity |
| `2` | `--group` | mapping |
| `3` | none: reads `handout.csv` | handout line batch of at most 50 lines |
| `4` | `--r12-list r12-list.csv` | source table |
| `5` | `--group` | mapping; workflow, session set, ODI package or load plan |
| `6-design` | `--group` | mapping, read with its as-is and to-be parts |
| `6-stories` | `--group` | design program |
| `6a` | none: reads the outputs of steps 1 to 6 | output |
| `7-<story>` | `--rows` from the story's `target_column_ids` (AD-16) | program part of the story |

`[ASSUMPTION]` The context budget of one agent turn is: the workflow file and agent instructions (about 15%), one packet (at most 20%), lookups through `find` (about 15%), the part being written (about 15%), and the rest kept free, because a model reads the middle of a very full context less reliably. 100,000 characters and 600 lines are working figures, to be tuned on the first group.

### AD-12 — Lookups go through `find`

- **Binds:** FR-9, FR-10, NFR-7
- **Prevents:** an agent opening a large CSV and filling its context, reading rows without their citations, or reaching outside its group.
- **Rule:** each tool jar has `find` over a slice (any step) or over the Knowledge Base (step 1 only); the common jar has `find` over the shared layer, work files and the HCM mapping sheet. `find` takes a table and one filter (identifier, name pattern or column value) and prints CSV: a header, at most 50 rows, each with a `citation` column ready to copy, then a line `more: <n>` when more matched. Agents read the schema to know what to ask, use packets for the planned work and `find` for anything else, and never open a Knowledge Base or slice CSV directly.

### AD-13 — Five citation forms

- **Binds:** FR-11, FR-13, FR-19 to FR-24
- **Prevents:** each agent citing its own way, and an answer citation that does not say which output it belongs to.
- **Rule:** an agent-written statement, CSV row or code block cites what it rests on with one of: `[kb:<row identifier>]`; `[map:<row identifier>]` (a row of the estate's mapping sheet); `[supplied:<path under the group's inputs folder, inputs/supplied/>]`; `[answer:<output>#Q<n>]` (`<output>` is the output's file name without extension, such as `handout`); `[ref:<fact_id>]` (a row of the estate's `facts.csv` that the HCM team accepted, AD-17). Inside a citation, `]` is written `\]` and `\` is written `\\`. Citations are copied from packets or `find`, never typed. Outside citations, these five openings appear only in packets and `find` output.

### AD-14 — A passing gate writes a gate record; the next step checks it

- **Binds:** FR-10, FR-11, FR-24, FR-25, FR-27, NFR-9
- **Prevents:** a step starting on input that never passed its gate, that changed since, or that has an open question unanswered; one group's later work invalidating another's records.
- **Rule:** `gate <step>` (common jar) writes `gate-<step>.csv` (`finding_id, check, file, row_id, message`) on every run. With no findings it also writes `gate-<step>.record.csv` (`file, sha256`, sorted by file) and `gate-<step>.record-info.csv` (`step, gated_on, record_hash`). The **record hash** is the SHA-256 of the record file; it holds no date, so re-gating unchanged files gives the same hash. The **fingerprint scope** is what the step's agent and people wrote and what it read: its parts, CSV companions, `.questions.md` and `.answers.md` files, `slice/<step>/` except its `manifest.csv` (which holds the cutting time), the previous step's record file (not its info file), and every `supplied/` file the outputs cite. Never in scope: an assembled `<output>.md` (made from parts in scope), `<output>.review.csv` (written after the gate, naming its record hash), `progress.csv`, and the gate's own files. A file shared by the whole estate (the mapping sheet) is fingerprinted by the group's rows only. No later step writes a file in an earlier step's scope: step 3 writes `handout-confirmations.csv`, and each story of step 7 writes its own `ledger-<story id>.csv`. A gate fails while any open question in its scope has no answer, and while any answered question is neither cited nor listed under `No change:` in the output that asked it. Every agent workflow starts with `gate --check <previous step>`, which recomputes the fingerprints and stops if the record is missing or a fingerprint differs; a changed file means the earlier step is gated again. `ready` and `audit` recompute every record of the group and never write or rewrite one; re-gating is always an explicit `gate <step>` run.

### AD-15 — Step tokens and their order are fixed

- **Binds:** FR-10, FR-24, FR-27
- **Prevents:** two agent workflows naming one step differently; a step starting on the wrong predecessor; records of one story overwriting another's.
- **Rule:** the step tokens and predecessors are: `1` (none) → `2` → `3` → `4` → `5` → `6-design` → `6-stories` → `6a` → `7-<story id>` (each story after `6a`). Gate `3` passes when every line of `handout.csv` has a row in `handout-confirmations.csv` (confirmed, corrected, or open with an answer). Gate `4` passes when every R12 table of the group has an accepted join path, every R12 list row of the group has a mapping-sheet row with a final status, every row routed to review carries an HCM team action, every enabled R12 flexfield column lands on a Fusion flexfield column or has the status No equivalent or Out of scope, and every date-effective Fusion table (one with an `EFFECTIVE_START_DATE` column) on an accepted join path has a `history.csv` row (AD-17). Step `5` has two predecessors: Winston's workflow may write the as-is parts once `gate --check 3` passes, while step 4 runs; it writes the to-be parts only once `gate --check 4` passes; `gate 5` requires both records. `ready` is the jar half of gate `6a` and can be run alone; `gate 6a` runs the checks of `ready`, then reads `readiness.csv` and passes on `PASS`, or on `CONCERNS` once each finding, raised as an open question to the Operator in `readiness.questions.md`, is answered; it fails on `FAIL`. No other approval mechanism exists.

### AD-16 — Countable facts live in CSV companions

- **Binds:** FR-13, FR-14, FR-21 to FR-24, FR-27
- **Prevents:** a gate parsing free text, and an agent and a gate inventing different markup.
- **Rule:** whatever a gate counts is written by the agent in a CSV beside its markdown, never only in prose: `handout.csv` (`line_id, target_column_id, source_ids, logic, citations`), `handout-confirmations.csv` (`line_id, confirmation, citations`; `confirmation` is `confirmed`, `corrected` or `open`), `r12-list.csv` (`source_column_id, already_mapped`), `picks.csv` (AD-17), `as-is-not-described.csv` (`row_id, reason`), `to-be.csv` (`target_column_id, rule, source_refs, replaces, citations`), `design-programs.csv` (`program, mapping_id`), `design-checklist.csv` (`item, status, reason, citations`; `status` is `settled` or `not_applicable`; the items are exactly: incremental loads and Fusion-side deletes, orchestration, parameter files and environment settings, surrogate keys and sequences, slowly changing dimensions and merge rules, logging and reject rows and alerting, safe reruns, lookup code translation, libraries the code may use), `stories/index.csv` (`story_id, design_items, target_column_ids`; every target column of the group in exactly one story), `test-cases.csv` (`case_id, rule_row_id, story_id`), `readiness.csv` (`verdict`, one row: `PASS`, `CONCERNS` or `FAIL`), and `ledger-<story id>.csv` (AD-20). Gates read these CSVs, citations and the Open questions sections, and nothing else in a document.

### AD-17 — The HCM files, and the common jar as sole writer of the mapping sheet

- **Binds:** FR-15 to FR-18
- **Prevents:** an agent overwriting a human decision; rules, picks and reviews mixed in one hand-edited file; the no-network jar needing the web.
- **Replaced by build decision D135 (2026-12-08):** step 4 is a checklist Mary follows; the tool keeps two checks (every Fusion name exists; every quote is in its source). The files are `hcm/<group>/mapping.csv`, `join-paths.csv`, `evidence.csv`, `mapping.md`, and `hcm/master/decisions.csv`; the Fusion column list is `knowledge/kb/hcm/fusion/columns.csv`. Rules, scoring, threshold, candidates, master sheet, landing layout and reference facts are removed. The rule and table below describe the first version and no longer hold.
- **Rule:** what people hand over for step 4 is under `knowledge/estates/hcm/`; what the jars and agents write is under `hcm/master/`. Each estate has its own inputs and its own mapping sheet: Informatica and ODI estates never share HCM files. Only the queries and templates (`knowledge/estates/hcm/queries/`) and the downloaded Oracle documents (`knowledge/estates/hcm/ref/`) are shared.

| File | Written by |
| --- | --- |
| `knowledge/estates/hcm/r12/columns.csv` (`table, column, data_type, length, description`), `r12/flexfields.csv` (`table, column, flexfield, context, segment, segment_name, enabled`), `r12/lookups.csv` (`table, column, lookup_type`), `r12/lookup-values.csv` (`lookup_type, lookup_code, meaning, enabled`), `r12/profile.csv` (`table, column, always_null, single_value`; optional) | R12 DBA and functional team, from the queries in `knowledge/estates/hcm/queries/` |
| `knowledge/estates/hcm/fusion/release.txt` (one line), `fusion/flexfields.csv` (`flexfield, context, segment, column, segment_name, enabled`), `fusion/lookup-values.csv` (`lookup_type, lookup_code, meaning, enabled`), `fusion/columns-export.csv` (`table, column, data_type, length, not_null, comments`; option B), `fusion-pages/*.html` (an offline copy of Tables and Views for HCM for the release; option A; git-ignored) | Fusion technical team, Operator |
| `knowledge/estates/hcm/hdl/mapping.csv` (`r12_table, r12_column, hdl_object, hdl_attribute, fusion_table, fusion_column, note`), `rules/rules.csv`, `rules/lookup-map.csv` (`r12_lookup_type, r12_code, fusion_lookup_type, fusion_code, confirmed_by, note`), `golden/golden.csv` (`r12_table, r12_column, seq, fusion_table, fusion_column, filter, status, confirmed_by, source`), `settings.csv` (`name, value, owner`), `reviews/review-<group>-<n>.csv` (`row_id, action, target_table, target_column, note`; action `accept`, `change`, `reject`, `needs_functional_input`), `fact-decisions.csv` (`fact_id, decision, decided_by, note`; decision `accepted` or `rejected`), `history.csv` (`fusion_table, held_from, note, confirmed_by`; `held_from` a date: the earliest rows Fusion holds) | HCM team |
| `knowledge/estates/hcm/ref/` documents (`.html` or `.txt`), `knowledge/estates/hcm/ref/documents.csv` (`doc_id, title, source_url, release, downloaded_on, file`); git-ignored | Operator |
| `knowledge/kb/hcm/fusion/columns.csv` (`table, column, data_type, length, not_null, comments, flexfield, release, page`) | `hcm-import-fusion`, from the pages, the export, or both |
| `knowledge/kb/hcm/threshold.csv` | `hcm-calibrate`, from the golden set |
| `hcm/<group>/matches.csv`, `candidates.csv` | `hcm-match`, `hcm-candidates` (every run re-runs every row, so a rule change re-runs what it touches) |
| `hcm/<group>/join-paths.csv` (`r12_table, seq, fusion_table, join_condition, row_filter, citations`; one row per Fusion table of the path), `picks.csv` (`source_column_id, seq, target_table, target_column, filter, status, confidence, reason, sources`; one row per target, `seq` numbering targets of a split; status `no_equivalent` allowed), `picks.questions.md`, `picks.answers.md` | Mary (step 4) |
| `hcm/master/facts.csv` (`fact_id, doc_id, location, quote, r12_table, r12_column, fusion_table, fusion_column, kind`; kind `maps_to`, `lands_in` or `note`; git-ignored, as it quotes Oracle documents) | Mary ("Reference facts", outside the step chain) |
| `hcm/<group>/to-review-<group>.csv` (`row_kind` (`join_path` or `column`), the group's mapping-sheet identity and stage-1 columns, plus `reason_routed`; every join path, the routed rows and the spot-check sample), `rules/learned.csv` (the columns of `rules.csv`; group `H`, rule `H1`, `source` naming the review file), `join-paths.csv` (the group's paths with `row_id`, `review_action`, `review_file`), `mapping-sheet.csv`, `landing-layout.csv` (`fusion_table, fusion_column, data_type, length, held_from, groups`: every Fusion table and column that an accepted join path or a final mapping-sheet row of the estate uses; what the phase-1 code reads, and what the HCM extract built after phase 1 must deliver) | `hcm-merge` only |

  `rules.csv` has columns `rule_id, group, precedence, match, target_table, target_column, filter, status, base_confidence, source, owner, verified`; `match` is `key=value` pairs separated by `;`. The confidence score combines the rule's base confidence, the candidate margin, Mary's rating and the guard results; the rating is never used alone. `hcm-merge` validates picks, join paths, facts and reviews (allowed values, targets exist in `fusion/columns.csv`, no review row without an action, every quote of `facts.csv` found word for word in its document after collapsing runs of white space, every Fusion name of a fact in `fusion/columns.csv`) and adds columns to `mapping-sheet.csv` per stage, never overwriting an earlier one. A human decision is never overridden by a rule.

  Evidence beyond the rule catalogue: each row of `hdl/mapping.csv` acts as rule `H2` (a data migration decision), after `H1` and before the other groups, unverified until the HCM team accepts the row it produced; `F` rules use both `r12/flexfields.csv` and `fusion/flexfields.csv`; a column with a lookup type whose codes all appear in `rules/lookup-map.csv` carries "lookup translation available", otherwise "lookup translation required". `hcm-candidates` ranks a candidate higher when an accepted `maps_to` fact backs it, and the step-4 packets show the accepted facts beside the column they concern. A fact is used only once `fact-decisions.csv` accepts it, and never adds a Fusion name that is not in `fusion/columns.csv`.

  `mapping-sheet.csv` has one row per target of each R12 source column of each group, columns in this order. Identity: `row_id, estate, group, source_column_id, seq, r12_table, r12_column, r12_meaning, mapping_ids` (`group` and `mapping_ids` take the place of the note's `olap_object` and `reports_using`). Stage 1: `fusion_table, fusion_column, filter_condition, transformation_rule, s1_status, rule_id, confidence, rationale, sources, open_question, review_flag` (`auto` or `review`). Review: `review_action, reviewer_fusion_table, reviewer_fusion_column, reviewer_notes, review_file`. Tracking: `final_status` (`Direct`, `Direct with filter`, `Split or merge`, `No equivalent`, `Out of scope`, `Open`). The note's DBI, extract and data-verification columns are added after phase 1. `row_id` is `<estate>::map::<group>.<source_column_id>.<seq>`, escaped as in AD-8; it is what `[map:]` cites. G5's "same object" is the same group.

  `settings.csv` holds the values the note leaves to the project: `weight_rule`, `weight_margin`, `weight_rating`, `weight_guards`, `weight_fact`, `hdl_base_confidence`, `g3_threshold`, `spot_check_rate`. `hcm-merge` reports a missing setting as an error and exits `3`, so gate `4` cannot pass until a person sets it; the fixture's values are marked as test data.

  Order of step 4 for a group: `hcm-import-fusion` (when the pages or the export change) and `hcm-calibrate` (when the golden set changes) are run by the Operator per estate. Mary's step-4 workflow, one R12 table per unit, first writes the table's rows of `join-paths.csv`, then runs `hcm-match` and `hcm-candidates`, writes `picks.csv`, then runs `hcm-merge`, which writes the to-review file (every join path is routed). The HCM team returns `review-<group>-<n>.csv`; the Operator runs `hcm-merge` again, then `gate 4`. Gate 4's fingerprint scope also holds the group's `groups/<group>/` files, the estate's `facts.csv` rows the group cites, and the estate's files under `knowledge/estates/hcm/`; `picks.review.csv` is written beside `picks.csv`.

### AD-18 — Agent workflows: three abilities, one source, explicit paths

- **Binds:** FR-10, FR-11, FR-25, FR-27, NFR-7
- **Prevents:** an agent workflow depending on something the target system lacks (Python, `uv`, BMAD's customisation resolver); edited copies drifting; a menu item not finding its skill.
- **Rule:** each agent workflow is authored once under `skills/<name>/` and copied unchanged to `.agents/skills/<name>/`; a test fails if a copy differs. It is added to its agent's menu by an override under `_bmad/custom/` as a `prompt` item naming the workflow's file by explicit path; no agent file is edited. An agent workflow may only read a file, write a file and run a local command; it names no client-specific tool and depends on no Python. It starts by listing its input files and running `gate --check` (AD-14), and stops with a message if either fails. If Copilot cannot run commands, it prints them for the Operator to run.

### AD-19 — Nothing an AI wrote is ready until reviewed

- **Binds:** FR-25, FR-27
- **Prevents:** a fluent, wrong output handed on; each agent inventing its own idea of "checked"; a review edit invalidating the gate it reviewed.
- **Rule:** the review is our own agent workflow, `migration-review`, adapted from `bmad-review` (documents) and `bmad-code-review` (code) and on every agent's menu; the readiness check is our own `migration-readiness`, adapted from `bmad-sprint-planning`'s readiness gate. Neither relies on BMAD customisation. The review runs in a new chat: it runs the step's gate, checks each citation against what the cited row says and that nothing of the group is missing, and writes only `<output>.review.csv` (`finding_id, kind, citation, file, message, resolution`; `kind` is `error`, `question` or `reviewed`). Clear errors go back to the output's agent to correct; unsettled points become open questions. Its last row has kind `reviewed` and the record hash (AD-14) of the gate it reviewed in `message`, written only when no finding is open. `assemble-doc` writes the status line of `<output>.md` from that file: `Status: reviewed <yyyy-mm-dd>` when the last row is `reviewed` and its hash matches the current record hash, else `Status: draft, not reviewed`. The review never changes a recorded answer.

### AD-20 — Generated code is checked as text

- **Binds:** FR-23, FR-24, NFR-1
- **Prevents:** a check that needs Python on the target system; code and ledger disagreeing unnoticed.
- **Rule:** generated code is kept as plain `.py` text files under `code/<story id>/`; a story never writes into another story's folder; any notebook packaging is produced from them at deploy time. Each code block starts with comment lines `# [kb:<id>]` (any of the five forms, one per line) directly above it. `ledger-<story id>.csv` has one row per target column of the story: `target_column_id, row_id, original_expression, code_file, code_marker, status`. Gate `7-<story>` reads code, markers and ledger as text and checks that every target column of the story is in the ledger, every ledger marker is in the code, every marker cites something that exists, and every transformation object of the group is cited by a code block or listed in `design-programs.csv` or the design checklist with its reason; this whole-group check runs on the story listed last in `stories/index.csv`.

### AD-21 — Commands share one contract [ADOPTED]

- **Binds:** NFR-2, NFR-4, all commands
- **Prevents:** each command inventing its own flags, exit codes and clean-up rules.
- **Rule:** infa jar and odi jar: `extract`, `slice`, `find`. Common jar: `gate`, `find`, `assemble-doc`, `hcm-import-fusion`, `hcm-calibrate`, `hcm-match`, `hcm-candidates`, `hcm-merge`, `ready`, `audit`. Exit codes: `0` done with no findings, `2` wrong usage (nothing written), `3` done with findings or errors. A command rewrites only its own output files and refuses to empty a folder that has no `manifest.csv` written by these jars. Each prints a short summary: counts, findings, and where it wrote.

### AD-22 — No build tool and no external library [ADOPTED]

- **Binds:** NFR-1, NFR-2
- **Prevents:** a dependency the target system cannot fetch.
- **Rule:** `build.sh` and `build.cmd` call `javac --release 11` and `jar` to build the three jars and run the tests. The code uses only `java.base` (including SHA-256 through `MessageDigest`) and `java.xml`. Each jar runs on its own with `java -jar`. Tests are plain Java classes run by a small runner kept in the repository.

## Consistency Conventions

| Concern | Convention |
| --- | --- |
| Table and column names | `snake_case`; tables are plural nouns; the key column is `row_id`; a reference is `<thing>_id` |
| Empty values | An empty cell means "the source had nothing". "Not read" is never an empty cell; it is a row in `unparsed.csv` |
| Booleans and numbers | `true` / `false`; plain digits, no thousands separators; confidence `0.00` to `1.00` |
| Java | Package root `inf2py`; one class per file; no reflection, no annotation processing |
| Errors | A bad source file or object never stops a run; it becomes an `errors.csv` row. A wrong command line is the only early stop |
| Agent documents | Written as parts in `<output>.parts/<nnn>.md`, joined by `assemble-doc`; first line the status line (AD-19); last section `## Open questions` |
| Open questions | `### Q<n>. <question>`, then lines starting `Why it matters:`, `How to get the answer:`, `Answer:` (left empty). Numbered per output, never reused. Answers in `<output>.answers.md` as `### Q<n>` followed by the answer, added only from what the user says, never changed. A CSV output keeps its questions in `<output>.questions.md` |
| Group and estate names | lower-case letters, digits, hyphens |
| Dates | `yyyy-mm-dd` |

## Stack

| Name | Version |
| --- | --- |
| Java on the target system (language level and runtime) | 11 (Temurin 11 support ends October 2027) |
| JDK on the development machine | OpenJDK 21 LTS, building with `--release 11` |
| Java modules | `java.base`, `java.xml` |
| Build | `javac` and `jar`, from `build.sh` / `build.cmd` |
| Source formats | PowerCenter XML (`powrmart.dtd`; `REPOSITORY_VERSION` recorded in the manifest); ODI 12.2.1 export XML (`SunopsisExport`) |
| Agents | BMAD 6.12.4 agents; agent workflows as `SKILL.md` under `.agents/skills/`, menus by `prompt` items in `_bmad/custom/` |
| AI client | GitHub Copilot, agent mode, GPT-5.6 Sol (enabled by the organisation's Copilot policy) |

## Structural Seed

```text
POC-Inf2PySpark/
  src/main/java/inf2py/
    core/  shared/  out/  in/kb/           # in every jar that uses them
    cli/infa/  in/powercenter/  infa/      # infa jar only
    cli/odi/   in/odi/  odi/               # odi jar only
    cli/common/  gate/  hcm/  ready/       # common jar only
  src/test/java/inf2py/                    # tests and the test runner
  src/test/fixtures/                       # small hand-made exports; the R12/Fusion fixture for step 4 (test data)
  skills/<name>/                           # agent workflows, the one place they are edited
  .agents/skills/<name>/                   # copies Copilot loads
  _bmad/custom/                            # menu overrides for the BMAD agents
  docs/reference/                          # the R12 to Fusion HCM note
  build.sh  build.cmd
  # D129 (build report): one knowledge folder built once, and one folder per team
  knowledge/estates/infa/  odi/            # input: one dump per tool; Informatica parameter files in parameters/
  knowledge/estates/hcm/                   # AD-17: the step-4 files collected by people, one set for both tools
    queries/  ref/                         # the queries and templates; Oracle documents (git-ignored)
  knowledge/kb/infa/  odi/                 # written by the tool jar's extract; git-ignored
  <tool>/<group>/                          # <tool> is infa or odi: one folder per group (steps 1, 2, 3, 5 and later)
    slice/<step>/  code/  stories/
    inputs/supplied/  inputs/answers/      # what people hand over for the group
    inputs/hcm/                            # the HCM team's mapping, copied by a person from hcm/<group>/handover/
    handover/r12-columns.csv               # written by hcm-request, copied by a person to hcm/<group>/inputs/
  hcm/<group>/                             # step 4, the HCM team: inputs/, mapping.csv, join-paths.csv, evidence.csv, mapping.md, handover/hcm/
  hcm/master/decisions.csv                 # the HCM team's decisions, all groups
  knowledge/kb/hcm/                        # the Fusion column list, built once by hcm-import-fusion
```

Writers of the files in `<tool>/<group>/` (AD-2; HCM files in AD-17):

Build decision D125 adds a sixth citation form to AD-13, `[finding:F<n>]` (a finding of `data/findings.csv`), and the step-2 and step-3 CSVs `data/findings.csv` and `data/finding-verdicts.csv`, written only when there is a finding. The table names files by kind. Where each kind lives in the group folder (build decision D116): the assembled documents `<output>.md` at the top; `answers/` for `<output>.answers.md` and `<output>.questions.md`; `data/` for every CSV output; `parts/<output>/` for parts; `checks/` for `gate-<step>.*`, `<output>.review.csv`, `audit.csv` and progress files; `supplied/` and `slice/<step>/` as before. One class (`inf2py.core.Layout`) holds the paths.

| File | Written by | Read by |
| --- | --- | --- |
| `group.csv` (`mapping_id`; the mappings the Operator chose) | Mary, recording the Operator's choice (step 1) | `slice` |
| `slice/<step>/` | tool jar `slice` | agent workflows, `gate`, `find` |
| `handout.parts/`, `handout.csv`, `r12-list.csv` | Mary (step 2) | group owner, `hcm-*`, Winston, gates |
| `handout-confirmations.csv`, `handout-confirmations.questions.md` | Mary, recording what the group owner says (step 3) | gate 3, later steps |
| `groups/<group>/join-paths.csv`, `groups/<group>/picks.csv` (in `hcm/master/`) | Mary (step 4) | `hcm-merge` |
| `as-is.parts/`, `to-be.parts/` | Winston (step 5) | `assemble-doc` |
| `design.parts/`, `design-programs.csv`, `design-checklist.csv` | Winston (step 6-design) | John, Amelia, gates |
| `stories/<story id>.parts/`, `stories/index.csv`, `test-plan.parts/`, `test-cases.csv` | John (step 6-stories) | Amelia, gates |
| `readiness.parts/`, `readiness.csv`, `readiness.questions.md` | John, through `migration-readiness` (step 6a) | Operator, gate 6a |
| `code/<story id>/*.py`, `ledger-<story id>.csv` | Amelia (step 7) | gate 7, review |
| `<output>.md` | `assemble-doc` only | everyone |
| `<output>.answers.md` | the output's agent, adding the user's answers only | that agent, gates |
| `<output>.review.csv` (for code: `code-<story id>.review.csv`) | `migration-review` only | `assemble-doc`, `ready`, Operator |
| `progress.csv` beside an output | the agent writing that output | the same agent |
| `supplied/` | the user | whatever cites it |
| `gate-<step>.csv`, `gate-<step>.record.csv`, `gate-<step>.record-info.csv`, `readiness-check.csv`, `audit.csv` | common jar | next agent workflow, Operator |

Shared layer (AD-4):

```mermaid
erDiagram
    objects ||--o{ dependencies : "from / to"
    objects ||--o{ entities : "target of"
    entities ||--o{ target_columns : loads
    target_columns ||--o{ column_lineage : "traced by"
    column_lineage }o--|| source_columns : "ends at"
    objects ||--o{ column_lineage : "hop object"
```

Deployment and environments:

| Environment | What runs there |
| --- | --- |
| Development machine (Linux) | Building the three jars, tests, sample estates, agent workflows in Copilot |
| Target system (operating system unknown, hence two build scripts) | Java 11 runtime, the three jars copied as files, GitHub Copilot with GPT-5.6 Sol; no Python; the jars need no network |
| Azure | Nothing in phase 1; deploying the generated code is step 8, by hand |

Version control: source, `skills/`, `.agents/skills/`, `_bmad/custom/`, `docs/`, `knowledge/estates/` (licensed samples and the step-4 inputs, except Oracle documents and saved pages), `outputs/` and `<tool>/` are kept in git; `knowledge/kb/` and every `slice/` folder are generated and git-ignored.

## Capability → Architecture Map

| Capability | Lives in | Governed by |
| --- | --- | --- |
| FR-1, FR-2 Read Informatica, ODI | tool jars: `in.*`, `infa`/`odi`, `out` | AD-3, AD-4, AD-6, AD-7, AD-8, AD-9 |
| FR-3, FR-8 Exact text, credentials withheld | `in.*`, `out` | AD-7 |
| FR-4 Lineage | shared `column_lineage` | AD-4, AD-5 |
| FR-5, FR-26 Not read, errors, coverage | recording wrapper, `coverage.csv` | AD-6 |
| FR-6 Schema | `core`, `out` | AD-10 |
| FR-7 Row identifiers | `core` kind registry | AD-8 |
| FR-9 Slice | tool jars `slice` | AD-11, AD-12 |
| FR-10, FR-11 Agent workflows, open questions | `skills/`, `.agents/skills/`, `_bmad/custom/` | AD-14, AD-15, AD-18, conventions |
| FR-12 Inventory, groups | shared `entities`, `dependencies`; Mary | AD-4, AD-15 |
| FR-13, FR-14 Handout, R12 list, confirmation | Mary | AD-13, AD-15, AD-16 |
| FR-15 to FR-18 HCM mapping | common jar `hcm-*`, Mary, HCM team | AD-5, AD-17 |
| FR-19, FR-20 As-is, to-be | Winston | AD-11, AD-13, AD-19 |
| FR-21, FR-22 Design, stories, test plan | Winston, John | AD-16, AD-19 |
| FR-27 Readiness | `ready`, `migration-readiness` | AD-14, AD-15, AD-19 |
| FR-23 PySpark and ledger | Amelia, gate 7 | AD-13, AD-20 |
| FR-24 Jar gates | common jar `gate` | AD-14, AD-15, AD-16 |
| FR-25 Reviews, audit | `migration-review`, `audit` | AD-14, AD-19 |
| NFR-1, NFR-2 | `build.sh`, `build.cmd` | AD-3, AD-22 |
| NFR-4 Reruns give the same result | all commands | AD-9, AD-21 |
| NFR-7 Short context | slices, packets, `find` | AD-11, AD-12 |
| NFR-8 No data to agents | file boundary | AD-1 |

## Deferred

- **The native table lists of each tool.** Owned by the code from the first extractor story; the shared layer (AD-4) is the contract between tools and the common jar.
- **Each gate's full list of checks.** One story per gate; AD-14 to AD-16 fix how every gate reads, records and blocks.
- **The values of the confidence weights, G3 threshold and spot-check rate.** Set by people in `settings.csv` (AD-17); the fixture's are test values.
- **The shape of the generated PySpark** (program layout, Fabric or Synapse, pipelines). Decided per group in step 6-design; AD-20 holds whatever is chosen.
- **The HCM DBI lookup, extract design and CSV layer** (note sections 10 and 11). After phase 1.
- **ODI 14c (14.1.2) exports.** Not in phase 1; its export format is to be checked against AD-6's coverage report when one is available.
- **Linking an Informatica and an ODI estate.** Never done by a tool (AD-5).
- **Spreadsheet-safe CSV.** Plain CSV in phase 1.
- **Copies for Claude.** Copilot only; a `.claude/skills/` copy can be added under the same copy test.
- **Chaining the steps.** Each step is started by hand.
- **The Java 11 runtime's end of life (October 2027).** The jars move to a newer runtime when the target system does; `--release` changes, nothing else.
- **Steps 8 and 9, and the migration plan's "After phase 1".**
