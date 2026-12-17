---
name: 'POC-R12-2-FusionHCM phase 1 (working name)'
type: architecture-spine
paradigm: 'pipes and filters over a file blackboard; ports and adapters inside one jar'
scope: 'One jar (import-fusion, import-dbi, dbi, gate, respond, assemble-doc, audit, find) and the agent workflows for column mapping and extract design, on Mary, run in GitHub Copilot'
status: draft
created: '2026-12-12'
binds: [FR-1, FR-2, FR-3, FR-4, FR-5, FR-6, FR-7, FR-8, FR-9, FR-10, FR-11, FR-12, FR-13, FR-14, FR-15, FR-16, FR-17, FR-18, FR-19, NFR-1, NFR-2, NFR-3, NFR-4, NFR-5, NFR-6, NFR-7, NFR-8]
sources:
  - Documents/planning-artifacts/hcm-carve-out/prd.md
  - Documents/planning-artifacts/hcm-carve-out/migration-plan.md
  - docs/reference/r12-to-fusion-mapping-agent.md
  - Documents/planning-artifacts/architecture/architecture-POC-Inf2PySpark-2026-11-26/ARCHITECTURE-SPINE.md
  - Documents/implementation-artifacts/build-report.md (D129 to D136)
---

# Architecture Spine — R12 to Fusion HCM Mapping Assistant, phase 1

The project keeps the shape that works in POC-Inf2PySpark and drops what D135 removed from it: no rule catalogue, no scoring and no candidate ranking. "Stage N" means a stage of `migration-plan.md`. "Agent workflow" means a skill on Mary's menu.

## Design Paradigm

**Pipes and filters over a file blackboard.** Every stage reads files and writes files. No stage calls another, and the Operator starts each one by hand. A stage may start only when the gate record of the stage before it is valid (AD-9). Inside the jar, **ports and adapters**: file formats are read and written only at the edges, and the checks work on plain rows.

```mermaid
flowchart LR
    subgraph People
        RQ[requester's r12-columns.csv]
        IN[knowledge/estates/hcm]
        HT[HCM team: decisions, delivery columns]
    end
    subgraph Jar
        IF[import-fusion] --> KB[(knowledge/kb/hcm)]
        ID[import-dbi] --> KB
        GT[gate]
        DB[dbi]
        RS[respond]
    end
    subgraph Agents
        M2[Mary: column mapping]
        M5[Mary: extract design]
        RV[Mary: review]
    end
    IN --> IF & ID
    RQ --> GT
    KB --> M2 --> GT
    HT --> M2
    KB --> DB --> M5 --> GT
    GT --> RS --> OUT[handover/hcm]
```

| Layer | Packages | May use |
|---|---|---|
| Command line | `hcm.cli` | everything below |
| Stages | `hcm.request`, `hcm.mapping`, `hcm.dbi`, `hcm.extract`, `hcm.respond` | `core`, `in`, `out` |
| Gates and records | `hcm.gate` (gate, records, questions, citations, assemble-doc, audit) | `core`, `in`, `out` |
| Inbound adapters | `hcm.in.csv`, `hcm.in.route` (route SQL reader), `hcm.in.extractxml` (FR-9, only once a sample exists) | `core` |
| Outbound adapters | `hcm.out.csv` | `core` |
| Core | `hcm.core` (`Quotes`, `Text`, `Layout`, `Cli`, `Options`, rows) | nothing |

The package names are proposals. Choosing them is part of building the new repository.

## Invariants & Rules

### AD-1 — The file system is the only boundary
- **Rule:** the jar and the agents meet only through files. No command calls an AI service or the network. No agent writes a file the writer table gives to the jar or to people. A requester and this project meet only through the request and the two responses, copied by a person (FR-5).
- **Why:** it is what kept the three teams of POC-Inf2PySpark apart (D129), and it is what lets any requester use the project.

### AD-2 — Every file has exactly one writer
- **Rule:** the writer table (Structural Seed) names one writer per file. Columns a second party fills (the HCM team's `decision` columns, the extract team's `choice`, the delivery columns) are named there as theirs, and the first writer leaves them empty and never overwrites them.
- **Why:** a sheet two parties fill is safe only if each owns its own columns.

### AD-3 — The request and the responses are contracts
- **Rule:** the columns of `r12-columns.csv`, the mapping response (`mapping.md`, `mapping.csv`) and the delivery response (`extract-design.md`, `delivery.csv`) are fixed in the migration plan, section 5. A requester's identifiers (`source_column_id`, `source_id`, `mappings`) are opaque: copied in, copied back, never parsed. Changing a contract column is a decision recorded in both projects' build reports, with a version line in the response summary.
- **Why:** POC-Inf2PySpark's gate 5 and its `[map:<source_column_id>]` citations read the mapping response as it is today (FR-19).

### AD-4 — Folders by requester and request
- **Rule:** a request lives in `requests/<requester>/<request>/`. Things built once per estate live in `knowledge/`. The decision register lives in `master/decisions.csv`. No command writes outside these and `build/`.
- **Why:** it ends the clash of today's `hcm/<group>/`, where an Informatica and an ODI group of the same name would meet.

### AD-5 — Decisions are per R12 column; everything after is per request
- **Rule:** the decision register holds one row per R12 column and part, whatever the requester. Stage 1 marks a registered column as decided, citing the register row, and stage 2 does not propose it. Join paths, row filters, DBI choices and the extract design are per request, because the rows and history one requester needs may differ from another's.
- **Why:** "shared columns are mapped once" (the note, section 4), without forcing one requester's grain on another.

### AD-6 — Names come from imported lists only
- **Rule:** a Fusion table or column is valid only if it is in `knowledge/kb/hcm/fusion/columns.csv`. A DBI is valid only if it is in `knowledge/kb/hcm/fusion/dbi-index.csv`. An existing extract or block is valid only if a quoted source names it, or `extracts.csv` holds it once FR-9 is built. Gates check every name an agent or a person writes, corrections included (FR-11, FR-14, FR-16).
- **Why:** a plausible name that does not exist is the failure an author cannot catch alone.

### AD-7 — The route reader reads only what it needs, and lists the rest
- **Rule:** `hcm.in.route` reads a route's `FROM` clause into `alias → table`, including joins written as `JOIN ... ON` and as comma lists, and replaces context placeholders (`&B1`, ...) before reading. It resolves a DBI definition only when it is one `alias.column` or a bare column of a single-table route. Anything else is `derived` when it is an expression over resolvable columns, and `unresolved`, with the reason and the text, when it cannot be read: subqueries in `FROM`, views it cannot see through, dynamic SQL, or a parse it does not finish. It has no general SQL parser and no library.
- **Why:** NFR-2 forbids a library such as `sqlglot`, and a partial parser that guesses would break NFR-1. Listing what it cannot read is the same rule as POC-Inf2PySpark's extractors (its AD-6).

### AD-8 — Quotes are checked one way
- **Rule:** every quote, in `evidence.csv` and `evidence-ref.csv`, is checked by `Quotes` as D134 defines it. Both texts are brought to plain form (tags and scripts become spaces, entities become characters, spaces, quotes and dashes are made uniform), and the words and their order must still be the file's. A file is read as HTML by its extension. Workbooks, Word files and PDFs are never read: a person saves a text, HTML or CSV copy.
- **Why:** carried over unchanged. It is the second of the two checks D135 kept.

### AD-9 — A passing gate writes a record; the next stage checks it
- **Rule:** the stage tokens and their order are `request` → `map` → `dbi` → `extract`. `respond --mapping` needs a valid `map` record and every row decided. `respond --delivery` needs a valid `extract` record and every delivery column filled. A record holds the fingerprints of the files the gate read: the request's files, the imported lists, and the evidence files the request quotes. `gate --check <token>` says whether it still holds. Every gate fails while a question is open (NFR-1).
- **Why:** the same mechanism as POC-Inf2PySpark (its AD-14), with HCM's stages.

### AD-10 — Citation forms
- **Rule:** an agent-written row cites what it rests on with `[req:<source_column_id>]` (a request row; replaces `[kb:]`), `[evidence:E<n>]`, `[decision:<r12_table>.<r12_column>.<part>]` (a register row), `[dbi:<dbi_name>]` (a dictionary row), or `[answer:<output>#Q<n>]`. Inside a citation, `]` is written `\]` and `\` is written `\\`.
- **Why:** each claim must point at something a gate can resolve. `[req:]` is new because this project has no Knowledge Base of code.
- **Open:** is `[kb:]` kept as an alias, so the carried-over requests stay byte-identical (FR-19)? If not, `mapping.csv` changes in its `sources` column and FR-19's comparison must ignore that column. This must be decided before the parity check.

### AD-11 — Agent workflows: checklists, one unit at a time, sub-agents optional
- **Rule:** stage 2 and stage 5 are skills on Mary's menu, written as checklists (D135). Stage 2 works one R12 table at a time, optionally through the `hcm-table` helper agent. Stage 5 works one block at a time. A helper writes nothing; Mary checks what it returns and writes the files. Skills are edited under `skills/` and copied to `.agents/skills/` by the build.
- **Why:** carried over. It keeps each unit inside NFR-7's context and keeps one writer per file.

### AD-12 — Oracle text stays out of the repository
- **Rule:** `knowledge/estates/hcm/ref/`, `fusion-pages/` and every `evidence-ref.csv` are git-ignored. A document an agent writes names an Oracle document and its section, never its words. `ref/documents.csv` (titles and links) is committed.
- **Why:** NFR-5 (D102, D135).

### AD-13 — One CSV contract, one command contract
- **Rule:** CSV is UTF-8, comma-separated, with one header row, quoted where needed, as in POC-Inf2PySpark (its AD-9). Every command prints one summary line. Exit codes are `0` (done, no findings), `2` (wrong usage, nothing written) and `3` (done, with findings). A command rewrites only its own files, and rerunning it on the same inputs writes the same bytes.
- **Why:** carried over (its AD-21), so people and the two projects read files the same way.

## Consistency Conventions

- File and column names are lower case with hyphens (files) or underscores (columns), as today.
- A Fusion name is written `TABLE.COLUMN` in upper case, and compared without regard to case.
- A sheet's own columns come first; the other party's columns come last, after a column the first writer leaves empty.
- Every document starts with what it is, "in short", and how to read it, and ends with `## Open questions` or `None.`

## Stack

| Part | Choice |
|---|---|
| Jar | Java 11+, `javac` and `jar` only, built by `build.sh` / `build.cmd`; no Maven, Gradle or library |
| Tests | the hand-written runner of POC-Inf2PySpark, copied |
| Agents | BMAD agents in GitHub Copilot agent mode; Mary's menu through `_bmad/custom/bmad-agent-analyst.toml` |
| Inputs | CSV, HTML and text files handed over by people |

## Structural Seed

```
<repo>/
  src/main/java/hcm/...              the jar (layers above)
  src/test/java/hcm/, src/test/fixtures/
  skills/                            map-columns, design-extract, review, conventions (edited here)
  .agents/skills/  .github/agents/   copies for Copilot; the hcm-table helper
  _bmad/custom/                      Mary's menu
  knowledge/estates/hcm/             collected inputs (migration plan, section 6)
  knowledge/kb/hcm/                  built by the jar (git-ignored)
  requests/<requester>/<request>/    one folder per request
  master/decisions.csv
  docs/                              how-tos; the design note
  Documents/                         planning and implementation artifacts
```

**Writers:**

| File | Writer | Columns owned by others |
|---|---|---|
| `knowledge/estates/hcm/**` | people (R12 DBA, Fusion technical team, HCM team, data engineering, Operator) | — |
| `knowledge/kb/hcm/fusion/columns.csv` | `import-fusion` | — |
| `knowledge/kb/hcm/fusion/dbi-index.csv`, `dbi-errors.csv` | `import-dbi` | — |
| `requests/.../inputs/r12-columns.csv` | the requester, copied by a person | — |
| `requests/.../inputs/answers/*.answers.md` | Mary, recording only what a person says | — |
| `mapping.csv` | Mary | `decision, correct_fusion_table, correct_fusion_column, decided_by, comment`: the HCM team |
| `join-paths.csv`, `evidence.csv`, `evidence-ref.csv`, `parts/mapping/` | Mary | — |
| `mapping.md`, `extract-design.md` | `assemble-doc` | — |
| `dbi.csv` | `dbi` | `choice, decided_by, comment`: the extract team |
| `extract-design.csv`, `parts/extract-design/` | Mary | `extract, block, file, file_column, format, confirmed_by`: the HCM team |
| `checks/**` | `gate`, `audit`, the review workflow (`*.review.csv`) | — |
| `handover/hcm/**`, `delivery.csv` | `respond` | — |
| `master/decisions.csv` | Mary, from decided rows only | — |

**Commands:**

| Command | Stage | Reads | Writes |
|---|---|---|---|
| `import-fusion` | 0 | `fusion/columns-export.csv`, `fusion-pages/` | `kb/hcm/fusion/columns.csv` |
| `import-dbi` | 0 | `fusion/dbi-export.csv` | `kb/hcm/fusion/dbi-index.csv`, `dbi-errors.csv` |
| `gate <token> <request>`, `gate --check` | all | the stage's files, the imported lists | `checks/gate-<token>.csv`, its record |
| `dbi <request>` | 4 | `mapping.csv`, `join-paths.csv`, `dbi-index.csv` | `dbi.csv` |
| `assemble-doc <file>` | 2, 5 | `parts/<output>/` | the document |
| `respond --mapping` / `--delivery` `<request>` | 3, 6 | the gate records, the sheets | `handover/hcm/` |
| `audit <request>` | any | every record | `checks/audit.csv` |
| `find <file.csv>` | any | one imported list or request file | stdout |

## Capability → Architecture Map

| Requirement | Where | Decisions |
|---|---|---|
| FR-1, FR-2 Request and reuse | `hcm.request`, gate `request` | AD-3, AD-5 |
| FR-3, FR-4 Responses | `hcm.respond` | AD-3, AD-9 |
| FR-5 No cross-reading | every command | AD-1, AD-4 |
| FR-6, FR-7 Inputs, Fusion list | `import-fusion` | AD-6 |
| FR-8 DBI dictionary | `import-dbi`, `hcm.in.route` | AD-7 |
| FR-9 Existing extracts | `hcm.in.extractxml` (when a sample exists) | AD-6 |
| FR-10 to FR-12 Mapping and decisions | stage-2 skill, gate `map` | AD-2, AD-5, AD-6, AD-8, AD-11 |
| FR-13, FR-14 DBI lookup | `dbi`, gate `dbi` | AD-6, AD-7 |
| FR-15 to FR-17 Extract design | stage-5 skill, gate `extract` | AD-2, AD-6, AD-11 |
| FR-18 Review | review skill | AD-11 |
| FR-19 Carve-out parity | gate `map`, `respond --mapping` | AD-3, AD-10 |

## Deferred

- Reconciliation query packs and the local comparison script (the note, section 13).
- Generated extract definition XML, CSV templates and fast formulas (the note, section 11).
- The release re-check after each quarterly Fusion release.
- More than one estate.
- Reading existing extract definitions (FR-9) until a real export is given.
