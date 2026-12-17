---
title: Input reconciliation — PRD phase 1
created: 2026-11-26
checks: prd.md + addendum.md against brief (+memlog), migration-plan.md, brainstorm memlog, R12-to-Fusion HCM note
---

# Input reconciliation — PRD phase 1

Each input was checked against `prd.md` and `addendum.md`. Content the PRD memlog shows as later changed or superseded is ignored. That covers the brief's stage table (replaced by the migration plan), the unit of work (now a group), the "not converted" category (rejected), the shape of the code (now decided in design), expression translation (now done by the agent), sign-off mechanisms (none are built) and the estate-wide handout (now per group).

Severity: **high** means the PRD drops or contradicts a binding rule, or leaves a hole that changes what gets built. **Medium** means a stated rule or check is weakened or only implied. **Low** means detail or wording.

---

## 1. Product brief (`briefs/brief-POC-Inf2PySpark-2026-11-26/brief.md` + `.memlog.md`)

| # | The input says | Where | PRD / addendum | Severity |
|---|---|---|---|---|
| B1 | "The workflow is the specification. Conversion is like for like: no redesign of the tables or the logic on the way." | Brief, Rules; brief memlog l.16, l.19 (confirmed) | No FR or NFR states like-for-like. It shows up only in §6 Out of scope ("optimisation phase after the like-for-like migration…"). FR-21 gives the design step free choice of code shape and load method with no "no redesign" constraint. | high |
| B2 | Code check: "every transformation of the workflow is accounted for" (on top of "every target column is written" and "every block cites rows"). | Brief, Done when 5 | FR-23 and FR-24 (step 7) check target columns, citations and ledger/code agreement only. Nothing checks that every transformation (filter, router, update strategy, lookup) is covered in the code. The memlog rejects the "not converted" category, but not this coverage check. | high |
| B3 | ODI knowledge modules: "A standard knowledge module (incremental update, SCD) maps to a known load pattern. A custom one may need reading by hand." | Brief, Open questions | The PRD handles custom-KM SQL as an open question (FR-11, FR-19). It never requires the as-is or design to turn a standard KM into its load pattern. It also never says how the jar knows a KM is custom, although FR-12 counts custom KMs. | medium |
| B4 | ETL owners "confirm the as-is document"; the Data Engineering team runs and maintains the PySpark. | Brief, Who this serves | §2 has the group owner confirming only the handout. The as-is is only "read" by Reviewers, and Data Engineering is not named as a reader. The memlog's sign-off list (handout, HCM) does not explicitly drop the as-is confirmation. | medium |
| B5 | Open question: "Checking the code without libraries… whether the target system has Python to check that the code at least parses is unknown." Also: the target system does not allow imported libraries. | Brief, Open questions; The problem | This question was dropped from PRD §8. No requirement says whether the generated PySpark may use third-party Python packages. NFR-1 covers only the jar. | medium |
| B6 | Open question "The Fabric target: how are tables named, and how do connections and parameter files carry over?" | Brief, Open questions | Parameter files and environment settings are on the FR-21 checklist. Target table naming is not covered anywhere (FR-20 says only "the table on Azure"), and it was not carried into §8. | low |
| B7 | Document conventions: "a status line … numbered open questions with an `Answer:` line". | Brief, What we keep from OBIEE | FR-11 says both "an empty answer line" in the output and "answers are kept in a file of their own". Which one is authoritative is unclear. The status line is only implied by FR-25's "marked as a draft". | low |
| B8 | KB capture list for PowerCenter names expressions, lookups, filters and SQL overrides explicitly. | Brief, What the KB captures | FR-1 lists transformations and ports but leaves out expressions, lookups, filters and SQL overrides as captured objects. FR-3 covers them only as text. | low |
| B9 | "One command" builds the KB; "a second command" cuts a slice. The HCM inputs get their own folder (memlog l.24). | Brief, Done when 1–2; brief memlog l.24 | FR-1, FR-2 and FR-9 do not say that each is a single command. The PRD has no folder layout (`estates/`, `new-sources/hcm/`, `kb/`, `work/<group>/`) apart from `supplied/`. | low |

## 2. Migration plan (`planning-artifacts/migration-plan.md`)

| # | The input says | Where | PRD / addendum | Severity |
|---|---|---|---|---|
| P1 | The to-be is "written against the HCM files". Without the confirmed extract design, "Steps 5 onwards cannot name their inputs". | §2 step 5; §9 table; §1 | The memlog lets step 4 close on mapping confirmation, with the extract design not required. The PRD then contradicts itself: the glossary says the to-be is "written against the HCM files", while FR-20 says "against the confirmed HCM mapping". Nothing defines what the to-be and the code read (which file, CSV column names) when there is no extract design. | high |
| P2 | Step 4 gate fails when "two R12 columns land on one Fusion column without a note", or when "an R12 column on the list has no row". | §3 gate table | FR-16 and FR-17 check existence, types and the returned review file. The merge check (note guard G5) and the "every R12 column has a row" count are not stated. FR-24 is generic. | medium |
| P3 | Step 6 gate fails when "a mapping belongs to no program". | §3 gate table | FR-21 says the design lists "which mappings each covers", but no gate requires every mapping to be covered. FR-22 covers only "every design item has a story". | medium |
| P4 | Step 0 done when "the errors list is empty or every entry is explained; the not-read list has been looked at". | §2 step 0 | FR-5 makes any error a non-zero exit, with no "explained" path. Review of the not-read list is required only through FR-26 counts, so the PRD is stricter than the plan and doesn't match it. | medium |
| P5 | Group order: start with a small dimension that has some lookups and an update strategy; "dimensions before facts, because facts carry keys to the dimensions". | §2 step 1 note | FR-12 says only that Mary proposes "an order". The ordering rules are lost, and only the "small dimension" hint survives in §8 Q2. | medium |
| P6 | The column ledger holds "the original expression character for character". The review checks "nothing is lost or invented between steps". "The agent fixes its work until the gate passes". "The jar gate never builds or changes a KB". | §2 step 7; §3 | The glossary says only "the original expression". FR-25 lists only coverage and traceability checks, not lost or invented content. The fix-until-pass loop is not stated. Agents not writing to `kb/` is not stated. | low |
| P7 | Copilot mechanics: workflows added through `_bmad/custom/` overrides, agents in `.github/agents/`, skills in `.agents/skills/`. John and Amelia build "on top of the existing story/dev workflow". Estate name is lower-case, digits and hyphens. | §8; §5 | FR-10 says only "without editing the agent". The override path, the base workflows and the estate-name rule are gone. These may belong in the architecture, but nothing points there. | low |
| P8 | Step numbers follow the plan (0–9, 6a). | Whole plan | The PRD mixes numbering. UJ-1 has steps 1–9 (HCM is UJ step 5), while FR-10, FR-17 ("Step 4 is done"), FR-24 and FR-27 ("steps 1 to 6") use plan numbers without saying so. Readers can misread which step a rule applies to. | low |

## 3. Brainstorm memlog (`brainstorming/brainstorm-migration-steps-2026-11-26/.memlog.md`)

| # | The input says | Where | PRD / addendum | Severity |
|---|---|---|---|---|
| M1 | "Audit = re-run every jar check over a work folder plus a drift check against the KB, and an independent review skill in a new chat." | l.24 | FR-25 says only "a review can be run at any time … that is what an audit is". Re-running all gates and the drift check as part of an audit is dropped. A drift check exists only once, in FR-27 ("nothing has changed since it was confirmed"). | medium |
| M2 | Migration-fidelity lens: "first run the step's jar check, then verify each claim/citation against the KB slice, and that nothing in scope is missing; prepend step runs the jar checks". | l.38 | FR-25 says "extended with a migration lens" but does not say what the lens does. Running the gate first and checking every citation are not required. | medium |
| M3 | Guard G5: two sources onto one target are flagged. The confidence threshold and golden set come from the R12 note. | l.51, l.48 | Same hole as P2 and H3: no G5 requirement, and no rule saying the golden set sets the threshold. | medium |
| M4 | "Agents never write into kb/". Each agent reads "only its slice and the previous step's output folder". | l.26, l.27 | The PRD says the KB is "never edited" (glossary) and FR-10 has workflows state their inputs. It never forbids agents writing into `kb/` and never limits what an agent may read. | low |

## 4. R12 to Fusion HCM note (`docs/reference/r12-to-fusion-mapping-agent.md`): what step 4 relies on

**Citation check.** PRD §4.6 cites "sections 6 to 10 and 14". In the note these are 6 Triage at scale, 7 Stage 1 column mapping, 8 Rule catalogue, 9 Confidence scoring and routing, 10 Stage 2 DBI mapping, and 14 Master mapping sheet and review files. The numbers and contents match. The problems are:

- §10 (DBI) is cited as followed, but FR-17 makes the DBI lookup not required in phase 1.
- The PRD relies on sections it does not cite: §3 (the "Must" inputs, which the plan §5 and §9 also depend on), §3.5 (the golden set), §4 (vertical slices and order) and §12 (history per field).

| # | The input says | Where in note | PRD / addendum | Severity |
|---|---|---|---|---|
| H1 | X4: a column with a lookup type is mapped "**and** add transformation rule 'lookup translation required'". R8: person type values differ. E3: surrogate key "values differ in Fusion". | §8 X4, R8, E3 | The PRD has no requirement for code-value translation from R12 to Fusion, or for keys whose values differ. FR-15–FR-18 don't record a transformation rule, and FR-20 and FR-21 (the to-be and design checklist) don't cover it. Code written against Fusion could then compare R12 codes with Fusion codes. | high |
| H2 | Gate 1 CSV includes all rows: "reviewers work the `Review` rows **and spot-check a sample of `Auto` rows**". | §14 Review files; §9 Routing | FR-17 sends only the routed rows to the review CSV. Auto-accepted rows get no spot check. | medium |
| H3 | The confidence score combines the rule's base confidence, the retrieval margin, the LLM self-rating and guard adjustments. The threshold "is set from the golden test set". | §9; §3.5 | FR-16 records "confidence" with no method, and FR-17 uses "the confidence threshold" without saying where it comes from. The golden set appears only as an output (FR-17) and as fixture content (addendum A). | medium |
| H4 | Guards G3 (description similarity, −0.15) and G5 (target already mapped from another R12 column, so a possible merge goes to review). Rules have owner, source and verified flag. Seed rules must be verified before the flag is set. A rule change re-runs the rows it touched. | §8 How rules work, G table | FR-15 names a G group, and FR-16 checks only existence and type (G1, G2). Merges route to review only when already labelled as merges. Rule metadata, seed verification and rule-change re-runs are not stated. | medium |
| H5 | Master sheet identity columns `reports_using`, `olap_object`, `role`, `history`. Statuses: Direct, Direct (with filter), Split/merge, No DBI, No equivalent, Out of scope, Open. | §14 | FR-18 adopts §14 but does not say how report and OLAP columns become groups and mappings here. It defines no status vocabulary, and does not say who confirms "Out of scope" (the BI team in the note). | medium |
| H6 | §10 step 2 parses DBI routes "with a SQL parser (for example `sqlglot`)", which is a third-party library. §6 triage uses "local profile flags" (always null) from an aggregate profile run beside the data. §6 cites rule M10 for join keys. | §10, §6 | Addendum B replaces vector search but not the SQL parser, which conflicts with NFR-1 once the DBI lookup is built. The PRD doesn't say whether profile-based triage applies, since NFR-8 means no data, so T4 has no input. M10 does not exist in the note's catalogue, and FR-15 copies the group list without M. | low |
| H7 | The LLM returns structured output: target column(s), filter condition, status, confidence, rationale, sources, notes, open question. | §7 step 3 | FR-16 records confidence, reason and sources only. Filter condition, status and open question per row are missing, apart from the grain rows in FR-17. | low |
| H8 | History per field (SCD2, snapshot or current only) is decided by the BI team and recorded in the `history` column. | §12; §14 | Not cited. Deferring the extract design also drops per-field history decisions, and FR-21's SCD item doesn't say where history requirements come from. R12 history is out of phase 1 (§6), which is acceptable, but per-field history for the to-be isn't. | low |
