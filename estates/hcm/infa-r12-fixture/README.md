# HCM inputs of infa-r12-fixture: TEST DATA

Hand-written by the build for Story 4.1. None of it comes from R12, from Fusion or from Oracle's documentation: the
R12 descriptions, the Fusion column subset, the flexfield setup, the lookup codes, the HDL rows, the rules, the golden
mappings and the settings are invented to test step 4, and every value of `settings.csv` is a test value. The Fusion
names follow real Fusion HCM tables (`PER_JOBS_F`, `PER_JOBS_F_TL`, `PER_GRADES_F`, `PER_GRADES_F_TL`,
`HR_ALL_POSITIONS_F`), but the column subset is not checked against any release.

Which case of Story 4.1 each column tests:

| R12 column | Case | Expected |
|---|---|---|
| `HR_ALL_POSITIONS_F.EFFECTIVE_START_DATE` | exact match, effective dates (E2) | `HR_ALL_POSITIONS_F.EFFECTIVE_START_DATE`, Direct |
| `HR_ALL_POSITIONS_F.POSITION_ID` | surrogate key (E3) | same name, "key: values differ in Fusion" |
| `PER_JOBS.JOB_ID` | table rename (R2) | `PER_JOBS_F.JOB_ID` |
| `PER_GRADES.NAME` | `_TL` name rule (R9) | `PER_GRADES_F_TL.NAME`, filter `LANGUAGE = 'US'` |
| `PER_JOBS.NAME` | split (S1) | `PER_JOBS_F.JOB_CODE` and `PER_JOBS_F_TL.NAME`, always reviewed |
| `PER_JOBS.DATE_FROM` | grain change (C1) | `PER_JOBS_F.EFFECTIVE_START_DATE`, always reviewed |
| `PER_JOBS.ATTRIBUTE1` | flexfield segment (F1) | segment "Job Family", stored in `PER_JOBS_F.ATTRIBUTE3` |
| `PER_JOBS.ATTRIBUTE2` | disabled segment (T5) | Out of scope |
| `PER_JOBS.BENCHMARK_JOB_FLAG` | lookup needing translation (X4) | "lookup translation required", reviewed |
| `PER_JOBS.APPROVAL_AUTHORITY` | lookup covered by the code map (X4) | "lookup translation available" |
| `PER_GRADES.GRADE_ID` | HDL mapping decision (H2) | `PER_GRADES_F.GRADE_ID`, unverified, reviewed |
| `PER_JOBS.CREATED_BY` | WHO column (T1) | Out of scope |
| `PER_JOBS.BUSINESS_GROUP_ID` | open by rule (E4) | Open, reviewed |
| `PER_JOBS.JOB_DEFINITION_ID` | key flexfield, routed (X3) | candidates, Mary's pick |
| `PER_JOBS.EMP_RIGHTS_FLAG` | no rule fires | candidates, Mary's pick |
| `PER_GRADES.SEQUENCE` | no equivalent | candidates, Mary answers No equivalent |

`PER_JOBS` is the two-table join path (`PER_JOBS_F` and `PER_JOBS_F_TL`), written by Mary in step 4.
