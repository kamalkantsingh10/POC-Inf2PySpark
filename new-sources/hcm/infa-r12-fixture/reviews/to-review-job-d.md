# Step 4 review: R12 to Fusion HCM column mapping, group job-d

**For:** the HCM team, to review and confirm. **Prepared:** 2 December 2026, from the step 4 outputs.

> **TEST DATA.** The estate `infa-r12-fixture` was hand-written by the build to exercise every step 4 case.
> The Fusion columns are not checked against any release. Earlier review answers marked "TEST REVIEW" were
> written by the build, not by the HCM team.

The group is the Informatica mapping `m_DIM_JOB`, which loads `DIM_JOB` from `PER_JOBS`, `PER_GRADES` and
`HR_ALL_POSITIONS_F`.

**How to review:** go through each row and fill in the **Decision** column with one of `accept`, `change`,
`reject` or `needs_functional_input`. These are the actions `hcm-merge` takes. For a `change`, name the Fusion
table and column in **Reviewer notes**. Leave nothing blank: an `Open` row fails gate 4.

**Sources:**
- `new-sources/hcm/infa-r12-fixture/mapping-sheet.csv`;
- `join-paths.csv`, `landing-layout.csv` and `threshold.csv` in the same folder;
- `estates/hcm/infa-r12-fixture/rules/rules.csv`.

Where every field comes from: [hcm-step-4-where-everything-comes-from.md](../../../../docs/hcm-step-4-where-everything-comes-from.md).

## Summary

The 16 R12 columns give 17 mapping rows, because `PER_JOBS.NAME` splits into two Fusion columns.

| Final status | Rows | Meaning |
|---|---|---|
| Direct | 8 | Copied to the named Fusion column |
| Direct with filter | 2 | Copied, with a row filter applied |
| Split or merge | 2 | One R12 column feeds two Fusion columns |
| No equivalent | 3 | Nothing in Fusion holds it |
| Out of scope | 2 | Not migrated (audit column, disabled segment) |

- **12 rows** were decided in the earlier test reviews (`review-job-d-1.csv`, `review-job-d-2.csv`).
- **5 rows** were settled by a rule alone and were never reviewed, because their confidence (0.90 or 1.00) is at or above the
  0.90 threshold. They are rows 2, 4, 8, 11 and 15 below. **Check them first.**

## Column mapping

"Decided by" gives each row's full trail, with a link to the line it comes from:
- **1st match:** the matching rule or HDL row, with a link to its line in the rule catalogue and in `matches.csv`.
- **Mary's pick:** shown when no rule settled the row.
- **Review:** each review decision.
- **Now:** the learned rule (`H1`) that settles the row on every later run.

What each rule means is explained in [hcm-matching-and-confidence.md](../../../../docs/hcm-matching-and-confidence.md#2-the-rule-catalogue-rulesrulescsv).

| # | R12 column | What it holds | Fusion HCM column | Filter / transformation | Status | Conf. | Decided by | Decision | Reviewer notes |
|---|---|---|---|---|---|---|---|---|---|
| 1 | HR_ALL_POSITIONS_F.EFFECTIVE_START_DATE | Start of the position row | HR_ALL_POSITIONS_F.EFFECTIVE_START_DATE |  | Direct | 1.00 | **1st match:** rule [E2](../../../../estates/hcm/infa-r12-fixture/rules/rules.csv#L13) — effective-date column kept on the same table and name (0.95), [match row](../groups/job-d/matches.csv#L2)<br>**Review 1:** [accept](../../../../estates/hcm/infa-r12-fixture/reviews/review-job-d-1.csv#L7)<br>**Now:** learned rule [H1](../rules/learned.csv#L2) |  |  |
| 2 | HR_ALL_POSITIONS_F.POSITION_ID | System-generated primary key of the position | HR_ALL_POSITIONS_F.POSITION_ID | Key: values differ in Fusion; reconcile through the integration key map | Direct | 0.90 | **1st match:** rule [E3](../../../../estates/hcm/infa-r12-fixture/rules/rules.csv#L14) — surrogate key, same table and name (0.90), [match row](../groups/job-d/matches.csv#L3)<br>**Not reviewed:** confidence is at or above the [0.90 threshold](../threshold.csv#L2) |  |  |
| 3 | PER_GRADES.GRADE_ID | System-generated primary key of the grade | PER_GRADES_F.GRADE_ID |  | Direct | 1.00 | **1st match:** H2, the [HDL mapping row](../../../../estates/hcm/infa-r12-fixture/hdl/mapping.csv#L2) Grade.GradeId; unverified (0.85), [match row](../groups/job-d/matches.csv#L4)<br>**Review 1:** [accept](../../../../estates/hcm/infa-r12-fixture/reviews/review-job-d-1.csv#L8)<br>**Now:** learned rule [H1](../rules/learned.csv#L3) |  |  |
| 4 | PER_GRADES.NAME | Grade name | PER_GRADES_F_TL.NAME | `LANGUAGE = 'US'` | Direct with filter | 0.90 | **1st match:** rule [R9](../../../../estates/hcm/infa-r12-fixture/rules/rules.csv#L9) — grade name moves to the `_TL` table, US row (0.90), [match row](../groups/job-d/matches.csv#L5)<br>**Not reviewed:** confidence is at or above the [0.90 threshold](../threshold.csv#L2) |  |  |
| 5 | PER_GRADES.SEQUENCE | Order of the grade in its business group | — |  | No equivalent | 1.00 | **1st match:** no rule fired, [match row](../groups/job-d/matches.csv#L6)<br>**Mary's pick:** [No equivalent](../groups/job-d/picks.csv#L3) — no candidate holds a grade sequence<br>**Review 1:** [accept](../../../../estates/hcm/infa-r12-fixture/reviews/review-job-d-1.csv#L9)<br>**Now:** learned rule [H1](../rules/learned.csv#L4) |  |  |
| 6 | PER_JOBS.APPROVAL_AUTHORITY | Approval level of the job | PER_JOBS_F.APPROVAL_AUTHORITY | Lookup translation available: JOB_APPROVAL codes in [lookup-map.csv](../../../../estates/hcm/infa-r12-fixture/rules/lookup-map.csv) | Direct | 1.00 | **1st match:** rule [R2](../../../../estates/hcm/infa-r12-fixture/rules/rules.csv#L11) — `PER_JOBS` → `PER_JOBS_F`, same column (0.90), [match row](../groups/job-d/matches.csv#L7)<br>**Review 1:** [accept](../../../../estates/hcm/infa-r12-fixture/reviews/review-job-d-1.csv#L10)<br>**Now:** learned rule [H1](../rules/learned.csv#L5) |  |  |
| 7 | PER_JOBS.ATTRIBUTE1 | Descriptive flexfield segment "Job Family" | PER_JOBS_F.ATTRIBUTE3 |  | Direct | 1.00 | **1st match:** rule [F1](../../../../estates/hcm/infa-r12-fixture/rules/rules.csv#L16) — enabled flexfield segment matched by its segment name (0.85), [match row](../groups/job-d/matches.csv#L8)<br>**Review 1:** [accept](../../../../estates/hcm/infa-r12-fixture/reviews/review-job-d-1.csv#L11)<br>**Now:** learned rule [H1](../rules/learned.csv#L6) |  |  |
| 8 | PER_JOBS.ATTRIBUTE2 | Descriptive flexfield segment (disabled) | — |  | Out of scope | 1.00 | **1st match:** rule [T5](../../../../estates/hcm/infa-r12-fixture/rules/rules.csv#L3) — flexfield segment not enabled in R12, [match row](../groups/job-d/matches.csv#L9)<br>**Not reviewed:** confidence is at or above the [0.90 threshold](../threshold.csv#L2) |  |  |
| 9 | PER_JOBS.BENCHMARK_JOB_FLAG | Whether the job is a benchmark job | PER_JOBS_F.BENCHMARK_JOB_FLAG | Lookup translation required (YES_NO) | Direct | 0.90 | **1st match:** rule [R2](../../../../estates/hcm/infa-r12-fixture/rules/rules.csv#L11) — `PER_JOBS` → `PER_JOBS_F`, same column (0.90); sent to review because YES_NO codes are not in the lookup map, [match row](../groups/job-d/matches.csv#L10)<br>**Review 1:** [needs_functional_input](../../../../estates/hcm/infa-r12-fixture/reviews/review-job-d-1.csv#L12)<br>**Review 2:** [accept](../../../../estates/hcm/infa-r12-fixture/reviews/review-job-d-2.csv#L2) — "Y and N are kept as they are"<br>**Now:** learned rule [H1](../rules/learned.csv#L7) |  |  |
| 10 | PER_JOBS.BUSINESS_GROUP_ID | Business group of the job | — |  | No equivalent | 1.00 | **1st match:** rule [E4](../../../../estates/hcm/infa-r12-fixture/rules/rules.csv#L10) — business group is always left Open for a person, [match row](../groups/job-d/matches.csv#L11)<br>**Review 1:** [change, no target](../../../../estates/hcm/infa-r12-fixture/reviews/review-job-d-1.csv#L13) — "no business group in Fusion for jobs"<br>**Now:** learned rule [H1](../rules/learned.csv#L8) |  |  |
| 11 | PER_JOBS.CREATED_BY | Standard WHO column | — |  | Out of scope | 1.00 | **1st match:** rule [T1](../../../../estates/hcm/infa-r12-fixture/rules/rules.csv#L2) — WHO columns are not migrated, [match row](../groups/job-d/matches.csv#L12)<br>**Not reviewed:** confidence is at or above the [0.90 threshold](../threshold.csv#L2) |  |  |
| 12 | PER_JOBS.DATE_FROM | Date the job becomes active | PER_JOBS_F.EFFECTIVE_START_DATE | `EFFECTIVE_START_DATE <= :as_of_date AND EFFECTIVE_END_DATE >= :as_of_date` | Direct with filter | 1.00 | **1st match:** rule [C1](../../../../estates/hcm/infa-r12-fixture/rules/rules.csv#L6) — grain change: a dated row in Fusion (0.90), [match row](../groups/job-d/matches.csv#L13)<br>**Review 1:** [accept](../../../../estates/hcm/infa-r12-fixture/reviews/review-job-d-1.csv#L14)<br>**Now:** learned rule [H1](../rules/learned.csv#L9) |  |  |
| 13 | PER_JOBS.EMP_RIGHTS_FLAG | Whether employees in this job have extended rights | PER_JOBS_F.EMPLOYEE_RIGHTS_FLAG |  | Direct | 1.00 | **1st match:** no rule fired, [match row](../groups/job-d/matches.csv#L14)<br>**Mary's pick:** [top candidate](../groups/job-d/picks.csv#L2) — same meaning by description (0.85)<br>**Review 1:** [accept](../../../../estates/hcm/infa-r12-fixture/reviews/review-job-d-1.csv#L15)<br>**Now:** learned rule [H1](../rules/learned.csv#L10) |  |  |
| 14 | PER_JOBS.JOB_DEFINITION_ID | Key flexfield combination of the job name segments | — |  | No equivalent | 1.00 | **1st match:** rule [X3](../../../../estates/hcm/infa-r12-fixture/rules/rules.csv#L5) — key flexfield, always sent to candidates, [match row](../groups/job-d/matches.csv#L15)<br>**Mary's pick:** [No equivalent](../groups/job-d/picks.csv#L4), see Q1 in [picks.answers.md](../groups/job-d/picks.answers.md)<br>**Review 1:** [accept](../../../../estates/hcm/infa-r12-fixture/reviews/review-job-d-1.csv#L16)<br>**Now:** learned rule [H1](../rules/learned.csv#L11) |  |  |
| 15 | PER_JOBS.JOB_ID | System-generated primary key of the job | PER_JOBS_F.JOB_ID |  | Direct | 0.90 | **1st match:** rule [R2](../../../../estates/hcm/infa-r12-fixture/rules/rules.csv#L11) — `PER_JOBS` → `PER_JOBS_F`, same column (0.90); R2 comes before the key rule E3, so no key note was added, [match row](../groups/job-d/matches.csv#L16)<br>**Not reviewed:** confidence is at or above the [0.90 threshold](../threshold.csv#L2) |  |  |
| 16 | PER_JOBS.NAME (part 1) | Job name, the job key flexfield segments joined | PER_JOBS_F.JOB_CODE |  | Split or merge | 1.00 | **1st match:** rule [S1](../../../../estates/hcm/infa-r12-fixture/rules/rules.csv#L7) — split, part 1 of 2 (0.80), [match row](../groups/job-d/matches.csv#L17)<br>**Review 1:** [accept](../../../../estates/hcm/infa-r12-fixture/reviews/review-job-d-1.csv#L17)<br>**Now:** learned rule [H1](../rules/learned.csv#L12) |  |  |
| 17 | PER_JOBS.NAME (part 2) | Job name, the job key flexfield segments joined | PER_JOBS_F_TL.NAME | `LANGUAGE = 'US'` | Split or merge | 1.00 | **1st match:** rule [S1](../../../../estates/hcm/infa-r12-fixture/rules/rules.csv#L8) — split, part 2 of 2 (0.80), [match row](../groups/job-d/matches.csv#L18)<br>**Review 1:** [accept](../../../../estates/hcm/infa-r12-fixture/reviews/review-job-d-1.csv#L18)<br>**Now:** learned rule [H1](../rules/learned.csv#L13) |  |  |

## Rows that need a closer look

- **Keys (rows 2, 3, 15).** Fusion generates its own IDs, so R12 key values will not match. Confirm how they are
  reconciled. Row 2 points at the integration key map, and rows 3 and 15 say nothing about it.
- **Split (rows 16, 17).** `PER_JOBS.NAME` becomes both a job code and a translated name. Confirm how the
  value is divided between them.
- **Grain change (row 12).** R12 `DATE_FROM` becomes a dated row in Fusion. Confirm the as-of-date filter
  is what reporting needs.
- **Lookups (rows 6, 9).** Row 6 uses the code map in `rules/lookup-map.csv`. Row 9 keeps Y/N as they are.
  Confirm both.
- **Flexfield (row 7).** Confirm that "Job Family" is set up as ATTRIBUTE3 in Fusion.
- **No equivalent (rows 5, 10, 14).** `DIM_JOB` loses these columns. Confirm nothing downstream needs them.

## Join paths

How each R12 table is rebuilt from Fusion tables. All five were accepted in the test review `review-job-d-1.csv`.

| R12 table | Seq | Fusion table | Join condition | Row filter | Decision | Reviewer notes |
|---|---|---|---|---|---|---|
| HR_ALL_POSITIONS_F | 1 | HR_ALL_POSITIONS_F | — | `EFFECTIVE_START_DATE <= :as_of_date AND EFFECTIVE_END_DATE >= :as_of_date` | | |
| PER_GRADES | 1 | PER_GRADES_F | — | `EFFECTIVE_START_DATE <= :as_of_date` | | |
| PER_GRADES | 2 | PER_GRADES_F_TL | `PER_GRADES_F_TL.GRADE_ID = PER_GRADES_F.GRADE_ID` | `LANGUAGE = 'US'` | | |
| PER_JOBS | 1 | PER_JOBS_F | — | `EFFECTIVE_START_DATE <= :as_of_date AND EFFECTIVE_END_DATE >= :as_of_date` | | |
| PER_JOBS | 2 | PER_JOBS_F_TL | `PER_JOBS_F_TL.JOB_ID = PER_JOBS_F.JOB_ID AND PER_JOBS_F_TL.EFFECTIVE_START_DATE = PER_JOBS_F.EFFECTIVE_START_DATE` | `LANGUAGE = 'US'` | | |

`PER_GRADES_F` filters on the start date only, while the other dated tables also check the end date. Confirm whether that is intended.

## Confirmation

| | |
|---|---|
| Reviewed by | |
| Role / team | |
| Date | |
| Result | ☐ All rows confirmed as shown  ☐ Confirmed with the changes noted above  ☐ Not confirmed |
| Comments | |

Once signed off, the decisions go into a review file in `estates/hcm/infa-r12-fixture/reviews/`. `hcm-merge`
then applies them, and gate 4 is rerun.
