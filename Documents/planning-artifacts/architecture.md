---
title: Architecture — POC-Inf2PySpark, phase 1
date: 2026-12-16
status: draft
---

# Architecture — POC-Inf2PySpark, phase 1

The rules every part keeps to. Numbers are those of the first spine (`Documents/archive/2026-11-26/`), because code comments name them. A rule given in one line here is unchanged, and its full text there still holds. AD-5, AD-10, AD-12, AD-13, AD-15, AD-17, AD-18 and AD-22 changed; AD-23 and AD-24 are new. **Where the two differ, this file wins.**

## 1. The shape

```mermaid
flowchart LR
    EX["knowledge/estates/infa, odi<br/>XML exports"] --> J["tool jars<br/>extract, slice"]
    J --> KB["knowledge/kb/TOOL<br/>CSV tables"]
    J --> SL["TOOL/GROUP/slice/STEP<br/>CSV tables + packets"]
    KB --> PY["tools/kb.py<br/>load, sql"]
    SL --> PY
    HM["inputs/hcm/mapping.csv<br/>from the HCM project"] --> PY
    PY --> DB[("SQLite, one file per<br/>Knowledge Base and slice")]
    DB --> AG["agent workflows<br/>in Copilot"]
    SL -- packets --> AG
    AG --> OUT["parts, data/*.csv"]
    OUT --> G["common jar<br/>gate, assemble-doc, audit"]
    SL --> G
    HM --> G
```

Files are the only thing that passes between parts. The jars write and check; `kb.py` loads and queries; the agents write documents and code.

| Part | In | May use |
|---|---|---|
| Tool jars: `extract`, `slice` | `inf2py.in.*`, `infa`, `odi`, `slice` | Java 11 standard library |
| Common jar: `gate`, `assemble-doc`, `audit`, `hcm-request` | `inf2py.gate`, `inf2py.hcm` | the same |
| Database tool | `tools/kb.py` | Python 3.8 standard library |
| Agent workflows | `skills/`, copied to `.agents/skills/` | reading, writing, the commands above |

## 2. New and changed rules

### AD-23 — What agents query is a SQLite database, loaded from the CSV tables (new)

- **Prevents:** agents reading CSV files one by one, joining by hand or from memory; a database out of step with what it was loaded from.
- **Rule:** `kb.py` loads a Knowledge Base or slice folder into `<folder>.sqlite`, beside the folder. It takes the tables from the folder's own `schema_tables.csv`, and every column is text. Each query first compares a fingerprint of the content of every file loaded, and loads again when it differs. The database is written beside the old one and renamed, so a failed load leaves the old one. `sql` runs one read-only `SELECT`.
- **Why beside and not inside:** a gate fingerprints every file of `slice/<step>/`. A database inside would make every record invalid.
- **Why the CSV tables stay:** Java cannot write SQLite without an added library (AD-22). They are also what the gates read and fingerprint. They are the jars' files; nobody else opens them.
- **Why the jar still cuts slices,** where POC-OBIEE-2-PBI cuts them with SQL: here the slicing and the packets are built and tested on both tools, and the gates rest on them. Doing it again in SQL would change nothing an agent sees.

### AD-24 — The HCM mapping is an input, behind one file contract (new; replaces AD-17)

- **Prevents:** two projects deciding one mapping; this project growing HCM logic again.
- **Rule:** two files cross the border, each copied by a person.
  - **Out:** `handover/r12-columns.csv` (`source_column_id, source_id, r12_table, r12_column, data_type, mappings`), written by `hcm-request` from `data/r12-list.csv` and `slice/4`.
  - **In:** `inputs/hcm/mapping.csv`, with at least `source_column_id, fusion_table, fusion_column, decision, correct_fusion_table, correct_fusion_column`. It may have more columns. `mapping.md` beside it is for people.
  - `source_column_id` is the key, returned unchanged.
  - The loader adds it to a slice's database as `hcm_mapping`, with `final_fusion_table` and `final_fusion_column` (the correction when there is one) and its `[map:...]` citation.
  - Gate 5 checks the columns, that every R12 list column has a row, and that the to-be reads only Fusion columns the mapping ends on. It does not check that a Fusion name is real: that is the HCM project's check.

### Changed

- **AD-5 Estates are independent.** One estate per tool (`infa`, `odi`). The sentence on HCM folders per estate is gone.
- **AD-10 Self-describing.** The schema tables are read from the database.
- **AD-12 Lookups.** Through `kb.py sql`, after reading the schema, joining only along links it gives. A whole Knowledge Base is queried only in step 1. The jars' `find` is a fallback until Python on the target is confirmed, and is then removed.
- **AD-13 Citations.** `[kb:]`, `[map:<source_column_id>]`, `[supplied:]`, `[answer:]`, `[finding:]`. `[evidence:]` and `[ref:]` belonged to the HCM step; a gate refuses `[evidence:]`.
- **AD-15 Steps.** `1 → 2 → 3 → 5 → 6-design → 6-stories → 6a → 7-<story>`. There is no gate 4. The as-is needs gate 3. The to-be also needs the mapping in `inputs/hcm/`.
- **AD-18 Workflows.** The only Python a workflow runs is `tools/kb.py`; a test checks it.
- **AD-22 Nothing to install.** `build.sh` and `build.cmd` use `javac` and `jar`; the tool uses Python's standard library. No Maven, no `pip`.

## 3. Rules that stand

| Rule | In one line |
|---|---|
| AD-1 | No jar or tool calls an AI or a network; no agent writes into a Knowledge Base or slice |
| AD-2 | Every file has one writer; agents write parts, `assemble-doc` writes documents |
| AD-3 | Three jars from one source tree; only the adapters know XML |
| AD-4 | Native tables per tool, plus one shared layer: `objects`, `dependencies`, `entities`, `target_columns`, `source_columns`, `column_lineage` |
| AD-6 | The extractor lists what it did not read; it never guesses |
| AD-7 | Source text is kept exactly; credentials are withheld |
| AD-8 | Row identifiers are `<estate>::<kind>::<qualified name>`, built one way |
| AD-9 | One CSV writer: UTF-8, every value quoted, fixed column order, sorted rows |
| AD-11 | One slice per step, cut into packets of at most 100,000 characters |
| AD-14 | A passed gate writes a record of file fingerprints; the next step checks it |
| AD-16 | What a gate counts is in a CSV beside the document, never only in prose |
| AD-19 | Nothing an AI wrote is ready until reviewed in a new chat |
| AD-20 | Generated code is checked as text: markers, ledger, target columns |
| AD-21 | Exit codes: `0` done, `2` wrong usage, `3` done with findings. `kb.py sql` uses `0` and `2` |

## 4. Folders

```
knowledge/estates/infa/  odi/         the exports
knowledge/kb/infa/  infa.sqlite       git-ignored, rebuilt by extract and kb.py
<tool>/<group>/                       infa/... or odi/...
  groups.md handout.md as-is.md to-be.md  source-to-target.csv
  inputs/supplied/  answers/  hcm/    what people hand over
  handover/r12-columns.csv            what goes to the HCM project
  data/  parts/  questions/  checks/
  slice/<step>/  <step>.sqlite        git-ignored
src/  tools/  skills/  .agents/skills/  _bmad/custom/  .github/agents/
```

## 5. Left open

- **The code's source names**: Fusion tables and columns, or the files of the HCM extract (PRD open question 4). It changes the to-be's `source_refs` and gate 5, so it comes before step 6.
- **The shape of the PySpark** (notebooks or programs, Fabric or Synapse): decided per group in step 6.
