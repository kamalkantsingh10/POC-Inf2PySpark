---
title: Input reconciliation — Architecture Spine, POC-Inf2PySpark phase 1
date: 2026-11-26
spine: ../ARCHITECTURE-SPINE.md
decision-log: ../.memlog.md
inputs:
  - ../../../prds/prd-POC-Inf2PySpark-2026-11-26/prd.md (+ addendum.md, .memlog.md)
  - ../../../migration-plan.md
  - docs/reference/r12-to-fusion-mapping-agent.md (sections 3.5, 6-9, 14)
---

# Input reconciliation — Architecture Spine

The spine and its `.memlog.md` were treated as authoritative. Every input requirement, constraint and quiet rule was checked for an AD, a Consistency Convention, a Structural Seed entry or a Deferred item that covers it. Below, **Gap** means nothing in the spine covers it. **Contradiction** means the spine says the opposite of an input. **Stale input** means the spine made a decision (recorded in the memlog) and the input was never updated.

Severity: **High** blocks a story or makes two ADs collide. **Medium** leaves an agent or developer to guess. **Low** is wording or a stale input.

## 1. Top findings

| # | Severity | Finding | Inputs | Spine |
|---|---|---|---|---|
| T1 | High | **Files shared or re-cut across steps and groups break the gate-record fingerprints.** `mapping-sheet.csv` (one per estate, rewritten by `hcm-merge` whenever a later group runs step 4, and whenever a rule change re-runs touched rows, FR-15), `rules/rules.csv`, `golden/golden.csv` and the group's single `slice/` folder (re-cut for each step's units, FR-9, FR-10 "each runs `slice` itself") are all read by steps whose gate record stores their SHA-256. Once group B maps its columns, or step 5 re-slices, every earlier record of group A fails `gate --check`, `ready` and `audit`. No snapshot, per-step slice folder or per-group copy rule exists | PRD FR-9, FR-10, FR-15, FR-18, FR-25 (audit), FR-27; plan section 7 ("once per R12 column, reused") | AD-11, AD-14, AD-16, AD-20, Structural Seed (`work/<e>/<g>/slice/` single folder) |
| T2 | High | **No contract makes agent Markdown countable.** Only citations (AD-13) and open questions (AD-15) are machine-readable. Gates and `ready` must also count: design checklist items settled or N/A (FR-21, FR-27), mapping-to-program and target-to-program in the design (FR-21 gate), design items to stories (FR-22), as-is rules / filters / branches to test cases (FR-22, plan gate 6), each handout line confirmed, corrected or open (FR-14), each target column with a rule or open question (FR-20). No item IDs, fixed sections or companion CSVs are defined. Deferring "the gates' exact checks" does not cover the document shape the checks need. The checklist itself is not pinned, and the two inputs differ: the PRD FR-21 adds "lookup code translation" and "which libraries the code may use" to the plan's seven items | PRD FR-14, FR-20 to FR-22, FR-24, FR-27; plan sections 3 and step 6 notes | AD-14, AD-15, Deferred "gates' exact checks" |
| T3 | High | **The common jar cannot see the rows its gates must count.** AD-3 says the common jar never reads a native table, only the shared layer. But gate 1 needs the native dependency graph (sessions, mapplets, lookups, parameters a mapping depends on, FR-12). Gate 5 needs every transformation, port, filter, lookup and link (FR-19, plan gate 5). Every gate, `ready` and `audit` must prove that each `[kb:]` citation of a native row exists (FR-24, FR-27). The shared layer (`entities`, `target_columns`, `source_columns`, `column_lineage`, `group_members`) has no row index or dependency table. `group_members` might serve, but the spine does not say it lists every native row of the group with its kind and its dependencies | PRD FR-12, FR-19, FR-24, FR-25, FR-27 | AD-3, AD-4 |
| T4 | High | **The HCM step (step 4) is only partly architected.** No AD or convention covers: (a) the confidence formula (rule base confidence, candidate margin, agent rating never alone, G1 to G5 adjustments), threshold set from the golden set, routing, and the spot-check sample above threshold (FR-17, note section 9); (b) a writer for the outgoing Gate 1 review CSV (all rows, Identity + Stage 1 + Gate 1 columns, note section 14). The writer table lists only the returned `reviews/review-<n>.csv`; (c) the master-sheet column set and statuses (FR-18: identity = group + mappings in place of reports / `olap_object`; Direct, Direct with filter, Split or merge, No equivalent, Out of scope, Open; grain-change join / filter fields, FR-17; `transformation_rule` with R12 and Fusion code values, X4 / R8; key role, E3); (d) who turns accepted and changed reviews into H1 rules and golden rows (FR-17), given that AD-16 gives `rules.csv` and `golden.csv` to people only; (e) `picks.csv` (one candidate or `no_equivalent`) cannot hold several targets, a filter condition, a status or an open question, which the note's section 7 decision returns; (f) the grammar of the `match` column (the note uses structured YAML); (g) re-running the rows a changed rule touched (FR-15); (h) how the Fusion candidate pool, which exists as public HTML pages (addendum D), becomes the pinned-release input file the no-network jar reads, and who produces it | PRD FR-15 to FR-18, addendum B and D; note sections 7, 8, 9, 14 | AD-16 only |
| T5 | Medium | **Readiness CONCERNS cannot let step 7 start, and steps 3 and 6a have no defined gate.** AD-14 writes a gate record only when there are no findings, and Amelia's workflow checks the record of the step before it. A CONCERNS verdict therefore blocks step 7 for good, which contradicts FR-27 ("on CONCERNS ... starting it is the decision"). The plan adds a conflicting rule: CONCERNS "accepted in writing". The spine does not say whether `ready` writes the 6a record, what John's PASS / CONCERNS / FAIL does to it, or what `gate --check` step 4 runs against for step 3, which people do (FR-14; FR-24 says steps 1 to 7). It also does not say what records "the HCM team has confirmed" (FR-17, end of step 4) when no sign-off mechanism is built | PRD FR-14, FR-17, FR-24, FR-27; plan 6a row | AD-14, AD-17 |
| T6 | Medium | **The spine contradicts PRD lines and leaves no note on them.** (a) NFR-2 says "the jar is one file", but the spine builds three jars (memlog decision C). The PRD and the memlog's first constraint still say one jar. (b) FR-7 and NFR-4 require identical files on rerun, but AD-9 puts a timestamp in `manifest.csv` and AD-14 puts a date in the gate record. (c) FR-10 says an agent "reads only its slice", but AD-12 gives agents `find` over the whole Knowledge Base. (d) FR-26 needs an object-count comparison report that the Operator confirms, but no command, output file or writer-table row exists for it | PRD NFR-2, FR-7, NFR-4, FR-10, FR-26 | AD-3, AD-9, AD-12, AD-14, AD-20 |

## 2. PRD walk (FR-1 to FR-27, NFR-1 to NFR-10)

| Req | Covered by | Finding | Sev |
|---|---|---|---|
| FR-1 | AD-3, 4, 6, 7, 8, 9 | Gap: reading `.prm` files and where they sit (plan: `estates/<estate>/parameters/`) is not in the Structural Seed or any AD. Gap: "a shortcut is resolved and both are recorded" has no identifier rule for the shortcut and the target (AD-8 says nothing on shortcuts) | Medium |
| FR-2 | AD-3, 4, 6 | Covered. Master-repository topology is implied by native tables (Deferred) | — |
| FR-3 | AD-7 | Covered. The test cases (leading spaces, several lines, a value starting with `-` or `=`) are story detail | — |
| FR-4 | AD-4, AD-5 | Gap: "a target column that reaches no source column still has a row, with the reason" (constant, sequence, variable). `column_lineage` is "one row per hop ... ends at `source_columns`", and no reason column or terminal kind is defined | Medium |
| FR-5 | AD-6, AD-20 | Covered (exit 3 when there are errors) | — |
| FR-6 | AD-10 | Covered | — |
| FR-7 | AD-8, AD-9 | Contradiction: identical files on rerun versus the timestamp in `manifest.csv` (T6b) | Medium |
| FR-8 | AD-7 exception | Partly covered: the name patterns are not restated (acceptable), but no convention sets how a row is "marked withheld" (column name and value) | Low |
| FR-9 | AD-11, AD-12 | Gap: slicing "by an R12 list, or the rows a step names" (not just by group) has no input format. Collision: one `slice/` folder per group versus per-step units and per-step re-slicing (T1). Packet budget: 400 lines (assumption), covered | High (T1) |
| FR-10 | AD-17 | Contradiction: "reads only its slice" versus `find` over the whole KB (T6c). Seed omits `.github/agents/` (plan section 8, where the agents live) | Medium |
| FR-11 | AD-13, AD-14, AD-15 | Gap: `[answer:Q<n>]` does not name the output the answer belongs to. Q numbers are per output (`handout.answers.md`, `as-is.answers.md` ...), so `[answer:Q3]` is ambiguous across outputs and a gate cannot resolve it | Medium |
| FR-12 | AD-4 (`entities`), AD-11 | Gaps: no writer-table row for Mary's group proposal and order (step 1 output other than `group.csv`). The per-mapping knowledge-module list, with standard / custom taken from the export or else an open question, has no place: the jar cannot raise open questions, and the inventory is a jar output. Gate 1 needs the native dependency graph (T3) | Medium |
| FR-13 | AD-2, AD-13, AD-15 | Gap: how the R12 list knows which source columns are R12 (an estate may read non-R12 sources) and how "already mapped by an earlier group" is marked (needs `find` over the mapping sheet: allowed, but not stated) | Low |
| FR-14 | AD-15 (`handout.answers.md`) | Gap: no per-line confirmation format (confirmed / corrected / open) and no gate 3 (T2, T5) | Medium |
| FR-15 | AD-16 | Gaps: triage as a stage before the rules (note section 6) is not named; re-run on rule change; `match` grammar; X4 / R8 code values; E3 key role (T4) | High (T4) |
| FR-16 | AD-16 (`hcm-candidates`, `picks.csv`) | Gaps: ranking method (addendum B: token overlap plus type compatibility, Java only) not recorded; pinned-release input format and its production from HTML (T4h); `picks.csv` too narrow (T4e) | Medium |
| FR-17 | AD-16 (review validation) | Gaps: scoring, threshold and routing; outgoing review-file writer; spot-check sample; grain-change fields; step-4 "confirmed" signal (T4, T5). Covered: validating the returned review file. Covered: G5 in gate 4 by Deferred gate checks | High (T4) |
| FR-18 | AD-16 ("adds columns per stage") | Gap: column set, identity columns (group, mappings), status values not fixed (T4c). Covered: phase-1 fixture (Structural Seed `src/test/fixtures/`) | Medium |
| FR-19 | AD-11, 13, 15, 18 | Gap: gate 5 coverage of native rows (T3). "Flagged for the design" has no marker convention | Medium |
| FR-20 | AD-13 (`[map:]`), AD-15 | Gap: "each rule shows the expression it replaces, exactly as extracted" has no rule for agents copying text exactly (AD-7 binds the jar only). Countability of "every target column has a rule" (T2) | Low |
| FR-21 | AD-18, Deferred (code shape) | Gap: design checklist and design structure not machine-readable; checklist list not pinned, and the inputs differ (T2) | High (T2) |
| FR-22 | AD-13, AD-18 | Gap: design item to story and rule to test-case traceability IDs (T2) | High (T2) |
| FR-23 | AD-19 | Covered. Minor gap: `ledger.csv` `status` values undefined; gate 7 and its record per story or per group not said (one `gate-7.record.csv`) | Low |
| FR-24 | AD-14, AD-20 | Gap: gate for step 3 (FR-24 says steps 1 to 7); common jar cannot check native citations (T3) | Medium |
| FR-25 | AD-14, AD-18 | Partly covered: "audit ... runs the review" — `audit` is a jar command and the review is an agent skill; how audit triggers the review is not said. AD-18 lets the review correct the output while AD-2 gives that file to the agent (acceptable only if "the agent's own review skill" counts as the same writer; say so) | Low |
| FR-26 | AD-6 ("tests") | Gap: no comparison-report command, file or writer row; Operator confirmation not placed (T6d) | Medium |
| FR-27 | AD-14, AD-17 | Gaps: CONCERNS path blocked by AD-14; 6a record undefined; checklist check needs T2 | Medium (T5) |
| NFR-1 | AD-21 | Covered | — |
| NFR-2 | AD-3 | Contradiction: one file versus three jars (T6a). Stale input: the PRD needs amending | Medium |
| NFR-3 | AD-1 | Covered | — |
| NFR-4 | AD-9, AD-20 | Gaps: manifest timestamp and gate-record date versus "same result" (T6b). Not said: what a rerun of an agent step does when `progress.csv` shows every unit done (resume versus regenerate) | Medium |
| NFR-5 | Conventions | Covered (generated `.py` code is the natural exception, not stated) | Low |
| NFR-6 | AD-1, AD-17 | Covered | — |
| NFR-7 | AD-11, AD-12 | Covered | — |
| NFR-8 | AD-1 lists it under Binds | Gap: no rule keeps data out of agent reach. `supplied/` could receive data extracts; the T4 triage "always_null / single-valued" profile flags come from data; X4 / R8 lookup code values sit on the data boundary. No convention says what `supplied/` and `new-sources/hcm/` may hold | Medium |
| NFR-9 | AD-13, AD-15 | Covered | — |
| NFR-10 | none | Gap (minor): like-for-like has no rule and no review-lens check; arguably not architecture | Low |

Addendum: A (corpus) is covered by `estates/<estate>/` and fixtures. B (`REPOSITORY_VERSION` in the manifest) is covered by Stack. B (ODI reader keyed by class) is covered by AD-6. B (candidate ranking) is a gap (FR-16 row). C is a background list for "After phase 1". D is the fixture, which has its seed folder, but the production of the Fusion pool from HTML is a gap (T4h).

PRD memlog: every decision is reflected except "one jar" (overridden by spine decision C, PRD not amended) and "the agent translates expressions; no function table in the jar". The second is consistent with the spine but not stated in it; it is low risk.

## 3. Migration plan

| Item | Finding | Sev |
|---|---|---|
| Folder layout | Stale input or divergence: plan `new-sources/hcm/` (shared, with `r12-metadata/`, `fusion-metadata/`, `dbi/`, `conventions/`, `rules/`, `golden/`, `reviews/`) versus spine `new-sources/hcm/<estate>/` (memlog: per estate). The spine drops the input sub-folders and does not say where `matches.csv`, `candidates.csv` and `picks.csv` live. If they live in `new-sources/hcm/<estate>/` they are per estate, but they are per group and step 4, so group B overwrites group A (AD-2, AD-20) | Medium |
| Folder layout | Stale: plan `work/<group>/` versus spine `work/<estate>/<group>/`; plan diagram `kb/informatica · kb/odi` versus `kb/<estate>/` | Low |
| Folder layout | Gap: `estates/<estate>/parameters/` for `.prm` (FR-1 row) | Medium |
| Step closes (section 3) | Gate table: step 2 "R12 column read is listed", step 5 "port, link ... described", step 6 "rule in the as-is has no test case" all need T2 and T3. Step 4 gate "DBI named does not exist" is out of phase 1 (Deferred) and consistent | High (T2, T3) |
| Step closes | "The agent fixes its work until the gate passes" plus AD-14 "a gate fails while any open question has no answer": a step with open questions can never pass, so its record is never written until answers come in. This is consistent with NFR-9. The spine does not say the gate distinguishes "fix your work" findings from "waiting on answers" findings | Low |
| Design checklist (step 6 notes) | Plan list (7 items) ≠ PRD FR-21 list (9 items); spine pins neither (T2) | High |
| 6a readiness | Plan: "CONCERNS that the Operator has accepted in writing"; PRD: starting is the decision. The spine does not settle it, and AD-14 blocks CONCERNS (T5) | Medium |
| 6a readiness | Plan: "FAIL → back to step 5" (diagram) versus PRD "each finding goes back to the step it belongs to": the spine does not say how re-opening an earlier step invalidates later records. This follows from AD-14, but the cascade is not stated | Low |
| Section 8 | Agents in `.github/agents/`; "All: Review with the migration lens" is covered by AD-18; review in a new chat is covered | Low |
| Section 7 | "Once per R12 column, reused by a later group" collides with fingerprints (T1) | High (T1) |
| Section 5 export notes | "Note which knowledge modules are custom": no supplied-file convention for the Operator's KM list (FR-12 row) | Low |
| Readiness (section 10) / order of work (section 11) | Nothing architectural. The first result (steps 1 and 2 handout) is consistent with the jar-then-workflows order | — |

## 4. R12 to Fusion note (sections 3.5, 6 to 9, 14 as used by phase 1)

| Section | Rule | Spine | Sev |
|---|---|---|---|
| 3.5 | Golden set sets the threshold and is a regression test after any rule change | `golden/golden.csv` by people; threshold computation and regression run not owned by any command | Medium (T4a) |
| 6 | Dedupe a column used by several mappings, list all users | Implied by the per-estate sheet; the identity column `mappings` is not fixed | Medium (T4c) |
| 6 | T-rules for WHO and technical columns | Rule catalogue: covered by `rules.csv` | — |
| 6 | Always-null or single-valued from profile flags → propose out of scope | No input defined; data boundary (NFR-8) | Medium |
| 6 | DFF segments not enabled → out of scope | Needs the R12 flexfield metadata input; sub-folders dropped (section 3 row) | Low |
| 6 | Join-key-only columns map as keys ("M10", a rule missing from the note's catalogue) | Role (attribute / measure / key) comes from lineage, but the shared layer has no role field and the note's M10 is undefined. Flag back to the note | Low |
| 7.2 | Top 5 to 10 candidates | Count not fixed (AD-12 "fixed number" is for `find`) | Low |
| 7.3 | Decision returns targets, filter, status, confidence, rationale, sources, notes, open question | `picks.csv` too narrow (T4e) | Medium |
| 7.4 | Name and type check | AD-16 validation: covered | — |
| 8 | Versioned rules, precedence, first match, `rule_id`, owner / source / verified, unverified → review | `rules.csv` columns cover it; routing is not owned (T4a) | Medium |
| 8 | Guards G1 to G5 after every match; G3 description similarity threshold | No rule for where guards run (`hcm-match` versus `hcm-merge`) or their thresholds | Medium |
| 8 | Human decisions always win; rule change re-runs touched rows | First: AD-16. Second: gap (T4g) and fingerprint collision (T1) | High |
| 8 | Split rules record the filter, carried forward | Mapping-sheet `filter` column not fixed (T4c) | Medium |
| 9 | Score combination, agent rating never alone, threshold from golden, always-review classes, Auto with spot-checks | No AD (T4a) | High |
| 14 | One growing sheet, columns per stage, never overwrite | AD-16: covered in principle; columns not fixed (phase 1 needs Identity, Stage 1, Gate 1; Stages 2 to 4 deferred) | Medium |
| 14 | Statuses and owners | Not fixed (T4c) | Medium |
| 14 | Gate 1 CSV export of all rows; `review_action` values; validation on return; accepted → H1 / golden | Export writer missing (T4b); values: covered; validation: covered; H1 / golden writer conflict (T4d) | High |

## 5. What is cleanly covered

These were checked and need nothing: no AI or network in the jars; one writer per file; estates independent; recording XML wrapper and separate errors and not-read lists; source text exact; row identifier form; CSV contract; schema files in KB and slice; packets and resumable units; `find`; four citation forms; open questions and answers file; draft until reviewed with the migration lens in a new chat; agent workflows authored once, copied, menus by override, three abilities, Operator fallback when Copilot cannot run commands (PRD open question 4); text-only code check with ledger; exit codes 0 / 2 / 3; no build tool; Java 11; the DBI, extract design, code shape, steps 8 and 9 and "After phase 1" items deferred as the PRD says.
