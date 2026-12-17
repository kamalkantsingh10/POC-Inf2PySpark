---
title: Implementation readiness — POC-Inf2PySpark phase 1
date: 2026-11-26
---

# Implementation readiness, first run: FAIL

An independent reviewer read the PRD, architecture spine, epics, migration plan and HCM note. Verdict: FAIL, 13 findings. All were fixed the same day in the spine, the epics, PRD FR-10 and the migration plan; the gate was then run again (see the end of this file).

| # | Severity | Finding | Fixed in |
|---|---|---|---|
| 1 | Critical | Gate fingerprints included files written after the gate (`.review.csv`, assembled `.md`, step 3's confirmations in `handout.csv`, the shared `ledger.csv`) and the record's date, so `ready` and `audit` could never pass | AD-14, AD-15, AD-16, AD-19, writer table; Stories 3.3, 3.4, 3.6, 3.9, 7.1, 7.2 |
| 2 | High | No record of which target columns a story covers | AD-16 `stories/index.csv`; Stories 6.3, 7.1 |
| 3 | High | Mapping sheet columns and `[map:]` row identifier undefined | AD-17 |
| 4 | High | Formats of R12 inputs, golden, learned rules, to-review, review files and gate findings undefined | AD-14, AD-17, AD-19 |
| 5 | High | Gate 6a had nothing countable to read | AD-15, AD-16 `readiness.csv`; Story 6.4 |
| 6 | High | Step 4 command order, per-group files, and the confidence weights, spot-check rate and G3 threshold undefined | AD-17 `settings.csv`, `groups/<group>/`; Stories 4.1, 4.3–4.6 |
| 7 | High | Work unit defined for steps 1 and 5 only; who cuts slices unclear | AD-11 unit table; Stories 3.1, 3.5 |
| 8 | Medium | Stories written outside `assemble-doc`; one `code.review.csv` shared by all stories | Writer table; Stories 6.3, 7.3 |
| 9 | Medium | Forward dependencies in Epic 3 (status line, `[map:]` check) | Stories 3.3, 3.4, 3.6, 4.6 |
| 10 | Medium | No story built the common jar's `find` | Story 4.6 |
| 11 | Medium | NFR-3 to NFR-10 in no story; step-3 menu item missing from FR-10 | Story 1.1 and Implements lines; PRD FR-10 |
| 12 | Medium | Migration plan disagreed with the PRD and spine (draft status, 7-item checklist, DBI in gate 4, "Gate 1/2" names, `kb/` paths, 6a FAIL arrow) | migration-plan.md |
| 13 | Low | Stale preamble sentence about NFR-2 | Spine preamble |

# Second run: CONCERNS, then fixed

The same reviewer re-checked: findings 1–10 and 13 fixed, 11 and 12 mostly fixed, plus four gaps the fixes introduced. All were fixed:

- Public groups could not pass gate 4 (no `settings.csv`, `golden.csv`, R12 inputs): added to Story 4.1.
- Two stories could edit one code file: code now lives in `code/<story id>/` (AD-20, Story 7.1).
- The slice manifest timestamp changed the record hash: `manifest.csv` left out of the fingerprint scope (AD-14).
- Step-3 corrections had no question number: each correction is now an open question answered by the group owner (Story 3.9).
- PRD FR-27 still said starting step 7 was the CONCERNS decision: aligned with AD-15.
- Location of `picks.answers.md` and `picks.review.csv`, and which story runs gate 7's whole-group check: recorded in AD-17 and AD-20.
- Migration plan: step-4 row, flowchart, §8 menu and the step-3 note aligned to phase 1.

Verdict after these fixes: **PASS** (judged by the planner on the reviewer's specific findings; no third independent run).
