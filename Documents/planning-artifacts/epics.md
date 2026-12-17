---
title: Epics — POC-Inf2PySpark, after the reboot
date: 2026-12-16
status: draft
---

# Epics

Numbering starts again at 1. What the first build finished (both extractors, slices, gates, steps 1, 2, 3 and 5) is not planned again. Each story is done when its checks pass and `./build.sh` is green.

| Epic | Result | Requirements |
|---|---|---|
| 1 | The HCM step is out, and agents query SQLite | FR-28, FR-29, FR-30 |
| 2 | What is built is proven with people and in Copilot | FR-10, FR-13, FR-14, FR-19, FR-20, FR-26 |
| 3 | A group has a design, stories, a test plan and a readiness verdict | FR-21, FR-22, FR-27 |
| 4 | Two groups are PySpark that passes its gates | FR-23 |

## Epic 1: The HCM step is out, and agents query SQLite

**1.1 Remove the HCM step.** Built, for review.
- The HCM skill, its helper, menu entry M4, `hcm-import-fusion`, `hcm-response`, gate 4, `hcm/` and `knowledge/estates/hcm/` are gone.
- `hcm-request` writes the same bytes as before for `job-d`.
- The gate records of all three groups are still valid.

**1.2 Take the returned mapping as an input of the to-be.** Built, for review.
- Gate 5 names a missing mapping, a missing column, and an R12 list column the mapping does not hold.
- The to-be workflow reads it as `hcm_mapping`, corrections already applied.

**1.3 Load a Knowledge Base or slice into SQLite, and query it.** Built, for review.
- `load` and `sql` as in AD-23, with tests.
- Every workflow uses `sql`; none reads the CSV tables or calls `find`, except as the named fallback.

**1.4 Confirm the target machine, then retire `find`.**
- Given the target machine, when `python -c "import sqlite3"` and `python tools/kb.py sql` on a slice are run there, then both work, on Windows too if that is what it is.
- Then `find` is removed from the three jars with its tests and the fallback line in the conventions.
- If Python is missing, stop and decide again: AD-23 rests on it.

## Epic 2: What is built is proven with people and in Copilot

**2.1 The Operator confirms the two extractor reports.** `kb-confirmation-infa.md` and `kb-confirmation-odi.md`, each signed at its end. (Old stories 1.9 and 2.5.)

**2.2 Run step 2 in Copilot on SQL.** Mary writes a handout for a group from scratch in Copilot. Note every query that failed or misled. A trap in the data is fixed by a better `note` in the schema, not by a special case in a skill.

**2.3 The owners confirm the two phase-1 groups.** `wf-nightly-sales` and `account-d` wait at gate 3 for verdicts on their findings. An agent never writes a verdict.

**2.4 Close step 5 on both groups.** The as-is and to-be are written again where the confirmations change them; gate 5 passes; each is reviewed in a new chat.

**2.5 Someone who knows the source tool reads an as-is.** Their corrections are recorded. (First half of SM-3.)

## Epic 3: A group is designed and ready to build

Starts once PRD open question 4 (which source names the code reads) is answered.

**3.1 The design workflow** on Winston's menu: programs, load types, run order, the nine checklist items.
**3.2 Gate 6-design:** every mapping is in a program; no target is loaded by two; every checklist item is settled or not applicable with a reason.
**3.3 The stories and test plan workflow** on John's menu, and gate 6-stories: every design item has a story; every target column is in exactly one story; every filter, branch, unmatched lookup and update path has a test case.
**3.4 The readiness check:** the jar's half (records, questions, citations) and John's half (could a developer build it without asking?).
**3.5 Take both groups through 6a.**

## Epic 4: Two groups are PySpark

**4.1 The implement workflow** on Amelia's menu: one story at a time, each block citing its rows, with a ledger row per target column.
**4.2 Gate 7:** code, markers and ledger agree; the last story also accounts for every transformation of the group.
**4.3 Review the code** against the rows and the to-be, and audit the group.
**4.4 Take both groups to PySpark and close phase 1** (SM-2, SM-3).
