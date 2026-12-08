Status: draft, not reviewed

# HCM mapping: group job-d

*TEST DATA: written by the build standing in for the AI analyst, for a hand-made export. The source it quotes is a stand-in for a real team's notes. No HCM team decision is recorded: those columns are empty until a real person fills them.*

## What this document is

The Informatica group `job-d` reads 16 columns from 3 Oracle R12 tables (`HR_ALL_POSITIONS_F`, `PER_GRADES`, `PER_JOBS`). In Oracle Fusion HCM those tables are replaced by others, some columns are renamed, and some are not held at all. This document says, for each column, where the same data is held in Fusion, what to do with the value, how sure we are, and what the HCM team decided once they have. A reader needs nothing else; every file it rests on is linked.

## In short

| Outcome | Rows | What it means |
|---|---|---|
| Direct | 8 | The value is held in one Fusion column and is used as it is |
| Direct with filter | 2 | The value is held in one Fusion column, but only some rows count (one language, one date) |
| Split or merge | 2 | One old column is held in two Fusion columns |
| No equivalent | 3 | Fusion does not hold this data; the to-be must say what the target column gets instead |
| Out of scope | 2 | The column is not migrated |

How sure the proposal was before the HCM team looked: **sure** 11, **likely** 5, **unsure** 1. **The HCM team has not decided any row yet**: the decision columns of the sheet are empty.

## How to read it

- **How sure** is the analyst's own judgement of the proposal. *Sure*: a source says it outright. *Likely*: a source says it, but part of it is the analyst's reading. *Unsure*: the sources do not settle it; the reason says what is missing.
- **Why** gives the reason in words and quotes the source. The quote is copied word for word and was checked against the file by the tool.
- **HCM team** is their decision: *ok*, or *change* with the correct column. Their decision is final; where they changed a proposal, the Fusion column shown is theirs.
- A Fusion table or column named here exists in the Fusion column list of the release in use; the tool checked every name.
- "Nothing in Fusion" (no equivalent) cannot be proven by a tool. The reason says where the analyst looked, so that the HCM team can check it.

## Sources scanned

Every source that was available for this group, whether or not it had anything to say, and the ones that were not available. A source that is missing means more rows marked likely or unsure.

| Source | What it is | Scanned? | What it gave |
|---|---|---|---|
| [R12 column list](../../../../knowledge/estates/hcm/r12/columns.csv) | Every R12 column with its meaning | Yes | The meaning of each column the group reads |
| [Fusion column export](../../../../knowledge/estates/hcm/fusion/columns-export.csv) | Every Fusion table and column of the release in use | Yes | Every Fusion name in this document; searched for each column with no equivalent |
| [The HCM team's notes on jobs, grades and positions](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md) | What the team recorded when it implemented Fusion (test data) | Yes | Quoted for 16 of the 16 columns and for every join |
| [R12 flexfields](../../../../knowledge/estates/hcm/r12/flexfields.csv), [Fusion flexfields](../../../../knowledge/estates/hcm/fusion/flexfields.csv) | What each flexfield segment holds | Yes | Confirmed what ATTRIBUTE1 and ATTRIBUTE2 hold, and that Job Family is on ATTRIBUTE3 |
| [R12 lookups](../../../../knowledge/estates/hcm/r12/lookups.csv), [R12 lookup values](../../../../knowledge/estates/hcm/r12/lookup-values.csv), [Fusion lookup values](../../../../knowledge/estates/hcm/fusion/lookup-values.csv) | Which columns hold codes, and the codes | Yes | That BENCHMARK_JOB_FLAG and APPROVAL_AUTHORITY hold codes |
| [Test notes on jobs](../../../../knowledge/estates/hcm/ref/test-job-notes.txt) | The one document in the Oracle documents folder (a hand-written test document, not Oracle's) | Yes | Agrees with the notes on EMP_RIGHTS_FLAG and on grade order; not quoted |
| [History dates](../../../../knowledge/estates/hcm/history.csv) | From what date Fusion holds each date-effective table | Yes | The dates in the last section |
| The conversion (data migration) mapping | Where each R12 field was loaded | **Not available** | Would settle most rows outright |
| Oracle's table descriptions (Tables and Views for HCM) and guides | | **Not available** | The Fusion export has short comments only |
| Custom attributes beyond the descriptive flexfields (extensible flexfields in Fusion; extra and special information types in R12) | | **Not available** | None of this group's columns is one, as far as the column lists show |
| The list of database items, and the extract definitions that exist | | **Not available** | Needed for the extract request, not for this mapping |
| Earlier decisions of the HCM team | [decisions.csv](../../../../hcm/master/decisions.csv) | Yes | Nothing: no decision is recorded yet |

The mapping as a sheet, to filter and to record decisions in: [mapping.csv](../../../../hcm/job-d/mapping.csv). The passages quoted: [evidence.csv](../../../../hcm/job-d/evidence.csv).
## What needed the HCM team's judgement

These are the rows a senior should look at first: the ones the analyst was not sure of, the splits, and the columns with nothing in Fusion.

**PER_GRADES.SEQUENCE** (Order of the grade in its business group) → **nothing in Fusion**. No equivalent, likely.

- Why: The notes say grades have no sequence number. I also searched the Fusion column list for SEQ, ORDER and RANK: no column of PER_GRADES_F or PER_GRADES_F_TL has any of them. PER_GRADES_F holds only EFFECTIVE_START_DATE, GRADE_CODE and GRADE_ID.
- Source: "Grades are not ordered by a sequence number in Fusion." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- HCM team: not decided yet

**PER_JOBS.BUSINESS_GROUP_ID** (Business group of the job) → **nothing in Fusion**. No equivalent, likely.

- Why: The notes say Fusion has no business group. I also searched the Fusion column list for BUSINESS: no column of any job table has it.
- Source: "Fusion has no business group. PER_JOBS.BUSINESS_GROUP_ID has no counterpart on jobs." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- HCM team: not decided yet

**PER_JOBS.DATE_FROM** (Date the job becomes active) → **PER_JOBS_F.EFFECTIVE_START_DATE**. Direct with filter, likely.

- Why: The notes say what DATE_FROM became. "Likely" and not "sure" because taking the earliest row is my reading of "the first effective-dated row".
- Source: "PER_JOBS.DATE_FROM became the start of the first effective-dated row, PER_JOBS_F.EFFECTIVE_START_DATE." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- HCM team: not decided yet

**PER_JOBS.JOB_DEFINITION_ID** (Key flexfield combination of the job name segments) → **nothing in Fusion**. No equivalent, unsure.

- Why: The notes say the id has no counterpart and its segments are columns of PER_JOBS_F. I searched the Fusion column list for DEFINITION: nothing. "Unsure" because the target may need the segments (JOB_CODE) and not the id: that depends on what the report does with it.
- Source: "Fusion has no job key flexfield combination. JOB_DEFINITION_ID has no counterpart; its segments live as columns of PER_JOBS_F." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- HCM team: not decided yet

**PER_JOBS.NAME** (Job name, the job key flexfield segments joined) → **PER_JOBS_F.JOB_CODE**. Split or merge, likely.

- Why: The notes say the R12 name is held as a code and a display name.
- Source: "The R12 job name was the job key flexfield segments joined. In Fusion the code is PER_JOBS_F.JOB_CODE and the display name is PER_JOBS_F_TL.NAME." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- HCM team: not decided yet

**PER_JOBS.NAME** (Job name, the job key flexfield segments joined) → **PER_JOBS_F_TL.NAME**. Split or merge, likely.

- Source: "The R12 job name was the job key flexfield segments joined. In Fusion the code is PER_JOBS_F.JOB_CODE and the display name is PER_JOBS_F_TL.NAME." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- HCM team: not decided yet

## `HR_ALL_POSITIONS_F`

**Where its rows are in Fusion.** One Fusion table holds them.

| Old table | # | Fusion table | Joined to the first table by | Which rows count |
|---|---|---|---|---|
| HR_ALL_POSITIONS_F | 1 | HR_ALL_POSITIONS_F | (the first table) | `HR_ALL_POSITIONS_F.EFFECTIVE_START_DATE <= :as_of_date AND HR_ALL_POSITIONS_F.EFFECTIVE_END_DATE >= :as_of_date` |

**No join is needed:** one Fusion table holds the rows.

```sql
FROM   HR_ALL_POSITIONS_F
WHERE  HR_ALL_POSITIONS_F.EFFECTIVE_START_DATE <= :as_of_date
AND    HR_ALL_POSITIONS_F.EFFECTIVE_END_DATE >= :as_of_date
```

**Its columns.**

| Old column | What it holds | Held in Fusion as | Outcome | Which rows count | What to do with the value | How sure | HCM team |
|---|---|---|---|---|---|---|---|
| HR_ALL_POSITIONS_F.EFFECTIVE_START_DATE | Start of the position row | HR_ALL_POSITIONS_F.EFFECTIVE_START_DATE | Direct | as the table | Use as it is | sure | not decided yet |
| HR_ALL_POSITIONS_F.POSITION_ID | System-generated primary key of the position | HR_ALL_POSITIONS_F.POSITION_ID | Direct | as the table | The key values are not the R12 values: match old and new rows through the integration key map | sure | not decided yet |

**Why, column by column.**

- **HR_ALL_POSITIONS_F.EFFECTIVE_START_DATE → HR_ALL_POSITIONS_F.EFFECTIVE_START_DATE.** The table keeps its name, and the Fusion column list has the same column with the same meaning ("Start of the position row"). Source: "HR_ALL_POSITIONS_F keeps its name and stays date-effective." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- **HR_ALL_POSITIONS_F.POSITION_ID → HR_ALL_POSITIONS_F.POSITION_ID.** Same table, same column; the notes say the key was regenerated. Source: "Surrogate keys were regenerated at conversion: JOB_ID, GRADE_ID and POSITION_ID values are not the R12 values." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
## `PER_GRADES`

**Where its rows are in Fusion.** 2 Fusion tables hold them, joined as shown.

| Old table | # | Fusion table | Joined to the first table by | Which rows count |
|---|---|---|---|---|
| PER_GRADES | 1 | PER_GRADES_F | (the first table) | `PER_GRADES_F.EFFECTIVE_START_DATE <= :as_of_date` |
| PER_GRADES | 2 | PER_GRADES_F_TL | `PER_GRADES_F_TL.GRADE_ID = PER_GRADES_F.GRADE_ID` | `PER_GRADES_F_TL.LANGUAGE = 'US'` |

**The join, written out.**

```sql
FROM   PER_GRADES_F
JOIN   PER_GRADES_F_TL
       ON  PER_GRADES_F_TL.GRADE_ID = PER_GRADES_F.GRADE_ID
WHERE  PER_GRADES_F.EFFECTIVE_START_DATE <= :as_of_date
AND    PER_GRADES_F_TL.LANGUAGE = 'US'
```

**Its columns.**

| Old column | What it holds | Held in Fusion as | Outcome | Which rows count | What to do with the value | How sure | HCM team |
|---|---|---|---|---|---|---|---|
| PER_GRADES.GRADE_ID | System-generated primary key of the grade | PER_GRADES_F.GRADE_ID | Direct | as the table | The key values are not the R12 values: match old and new rows through the integration key map | sure | not decided yet |
| PER_GRADES.NAME | Grade name | PER_GRADES_F_TL.NAME | Direct with filter | PER_GRADES_F_TL.LANGUAGE = 'US' | Use as it is | sure | not decided yet |
| PER_GRADES.SEQUENCE | Order of the grade in its business group | (nothing) | No equivalent | as the table | Nothing to read: the target column this fed needs a decision in the to-be | likely | not decided yet |

**Why, column by column.**

- **PER_GRADES.GRADE_ID → PER_GRADES_F.GRADE_ID.** The conversion notes name the Fusion column the grade ids were loaded into. Source: "Conversion loaded R12 grade ids into PER_GRADES_F.GRADE_ID through the Grade object (GradeId)." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md)); "Surrogate keys were regenerated at conversion: JOB_ID, GRADE_ID and POSITION_ID values are not the R12 values." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- **PER_GRADES.NAME → PER_GRADES_F_TL.NAME.** The notes say the grade name is in the translation table. Source: "PER_GRADES is replaced by PER_GRADES_F, with the grade name in PER_GRADES_F_TL, joined on GRADE_ID." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- **PER_GRADES.SEQUENCE → nothing in Fusion.** The notes say grades have no sequence number. I also searched the Fusion column list for SEQ, ORDER and RANK: no column of PER_GRADES_F or PER_GRADES_F_TL has any of them. PER_GRADES_F holds only EFFECTIVE_START_DATE, GRADE_CODE and GRADE_ID. Source: "Grades are not ordered by a sequence number in Fusion." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
## `PER_JOBS`

**Where its rows are in Fusion.** 2 Fusion tables hold them, joined as shown.

| Old table | # | Fusion table | Joined to the first table by | Which rows count |
|---|---|---|---|---|
| PER_JOBS | 1 | PER_JOBS_F | (the first table) | `PER_JOBS_F.EFFECTIVE_START_DATE <= :as_of_date AND PER_JOBS_F.EFFECTIVE_END_DATE >= :as_of_date` |
| PER_JOBS | 2 | PER_JOBS_F_TL | `PER_JOBS_F_TL.JOB_ID = PER_JOBS_F.JOB_ID AND PER_JOBS_F_TL.EFFECTIVE_START_DATE = PER_JOBS_F.EFFECTIVE_START_DATE` | `PER_JOBS_F_TL.LANGUAGE = 'US'` |

**The join, written out.**

```sql
FROM   PER_JOBS_F
JOIN   PER_JOBS_F_TL
       ON  PER_JOBS_F_TL.JOB_ID = PER_JOBS_F.JOB_ID
       AND PER_JOBS_F_TL.EFFECTIVE_START_DATE = PER_JOBS_F.EFFECTIVE_START_DATE
WHERE  PER_JOBS_F.EFFECTIVE_START_DATE <= :as_of_date
AND    PER_JOBS_F.EFFECTIVE_END_DATE >= :as_of_date
AND    PER_JOBS_F_TL.LANGUAGE = 'US'
```

**Its columns.**

| Old column | What it holds | Held in Fusion as | Outcome | Which rows count | What to do with the value | How sure | HCM team |
|---|---|---|---|---|---|---|---|
| PER_JOBS.APPROVAL_AUTHORITY | Approval level of the job | PER_JOBS_F.APPROVAL_AUTHORITY | Direct | as the table | Translate the code: 1 becomes L1, 2 becomes L2 | sure | not decided yet |
| PER_JOBS.ATTRIBUTE1 | Descriptive flexfield segment | PER_JOBS_F.ATTRIBUTE3 | Direct | as the table | Use as it is; note the segment moved from ATTRIBUTE1 to ATTRIBUTE3 | sure | not decided yet |
| PER_JOBS.ATTRIBUTE2 | Descriptive flexfield segment | (nothing) | Out of scope | as the table | Not migrated | sure | not decided yet |
| PER_JOBS.BENCHMARK_JOB_FLAG | Whether the job is a benchmark job | PER_JOBS_F.BENCHMARK_JOB_FLAG | Direct | as the table | Use as it is: Y and N are kept | sure | not decided yet |
| PER_JOBS.BUSINESS_GROUP_ID | Business group of the job | (nothing) | No equivalent | as the table | Nothing to read: the target column this fed needs a decision in the to-be | likely | not decided yet |
| PER_JOBS.CREATED_BY | Standard who column | (nothing) | Out of scope | as the table | Not migrated | sure | not decided yet |
| PER_JOBS.DATE_FROM | Date the job becomes active | PER_JOBS_F.EFFECTIVE_START_DATE | Direct with filter | The first row of the job: the lowest PER_JOBS_F.EFFECTIVE_START_DATE for the JOB_ID | One R12 row is several Fusion rows over time: take the earliest start date | likely | not decided yet |
| PER_JOBS.EMP_RIGHTS_FLAG | Whether employees in this job have extended rights | PER_JOBS_F.EMPLOYEE_RIGHTS_FLAG | Direct | as the table | Use as it is; the column is renamed | sure | not decided yet |
| PER_JOBS.JOB_DEFINITION_ID | Key flexfield combination of the job name segments | (nothing) | No equivalent | as the table | Nothing to read: the target column this fed needs a decision in the to-be | unsure | not decided yet |
| PER_JOBS.JOB_ID | System-generated primary key of the job | PER_JOBS_F.JOB_ID | Direct | as the table | The key values are not the R12 values: match old and new rows through the integration key map | sure | not decided yet |
| PER_JOBS.NAME | Job name, the job key flexfield segments joined | PER_JOBS_F.JOB_CODE | Split or merge | as the table | First of two: the job code. Which of the two the target needs is for the to-be | likely | not decided yet |
| PER_JOBS.NAME | Job name, the job key flexfield segments joined | PER_JOBS_F_TL.NAME | Split or merge | PER_JOBS_F_TL.LANGUAGE = 'US' | Second of two: the display name | likely | not decided yet |

**Why, column by column.**

- **PER_JOBS.APPROVAL_AUTHORITY → PER_JOBS_F.APPROVAL_AUTHORITY.** Same column name in PER_JOBS_F; the notes give the change of codes. Source: "Columns of PER_JOBS that exist in PER_JOBS_F under the same name hold the same data." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md)); "Approval authority codes changed: R12 JOB_APPROVAL 1 and 2 are JOB_APPROVAL_LEVEL L1 and L2." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- **PER_JOBS.ATTRIBUTE1 → PER_JOBS_F.ATTRIBUTE3.** It is the flexfield segment Job Family; the notes say which Fusion attribute column it is configured on. Not ATTRIBUTE1 of PER_JOBS_F, which the same-name rule would give. Source: "The job descriptive flexfield segment Job Family (R12 ATTRIBUTE1) is configured on ATTRIBUTE3 in Fusion." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- **PER_JOBS.ATTRIBUTE2 → nothing in Fusion.** The segment was disabled before migration. Source: "The segment Old Job Code (R12 ATTRIBUTE2) was disabled before migration and was not converted." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- **PER_JOBS.BENCHMARK_JOB_FLAG → PER_JOBS_F.BENCHMARK_JOB_FLAG.** Same column name in PER_JOBS_F; the notes say the codes did not change. Source: "Columns of PER_JOBS that exist in PER_JOBS_F under the same name hold the same data." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md)); "BENCHMARK_JOB_FLAG keeps its Y and N codes." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- **PER_JOBS.BUSINESS_GROUP_ID → nothing in Fusion.** The notes say Fusion has no business group. I also searched the Fusion column list for BUSINESS: no column of any job table has it. Source: "Fusion has no business group. PER_JOBS.BUSINESS_GROUP_ID has no counterpart on jobs." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- **PER_JOBS.CREATED_BY → nothing in Fusion.** An audit (who) column. Source: "Who columns (CREATED_BY, LAST_UPDATE_DATE and the like) are not migrated." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- **PER_JOBS.DATE_FROM → PER_JOBS_F.EFFECTIVE_START_DATE.** The notes say what DATE_FROM became. "Likely" and not "sure" because taking the earliest row is my reading of "the first effective-dated row". Source: "PER_JOBS.DATE_FROM became the start of the first effective-dated row, PER_JOBS_F.EFFECTIVE_START_DATE." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- **PER_JOBS.EMP_RIGHTS_FLAG → PER_JOBS_F.EMPLOYEE_RIGHTS_FLAG.** The notes give the new name, and the Fusion column's comment has the same meaning. Source: "PER_JOBS.EMP_RIGHTS_FLAG was renamed EMPLOYEE_RIGHTS_FLAG." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- **PER_JOBS.JOB_DEFINITION_ID → nothing in Fusion.** The notes say the id has no counterpart and its segments are columns of PER_JOBS_F. I searched the Fusion column list for DEFINITION: nothing. "Unsure" because the target may need the segments (JOB_CODE) and not the id: that depends on what the report does with it. Source: "Fusion has no job key flexfield combination. JOB_DEFINITION_ID has no counterpart; its segments live as columns of PER_JOBS_F." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- **PER_JOBS.JOB_ID → PER_JOBS_F.JOB_ID.** Same column name in PER_JOBS_F; the notes say the key was regenerated. Source: "Columns of PER_JOBS that exist in PER_JOBS_F under the same name hold the same data." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md)); "Surrogate keys were regenerated at conversion: JOB_ID, GRADE_ID and POSITION_ID values are not the R12 values." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- **PER_JOBS.NAME → PER_JOBS_F.JOB_CODE.** The notes say the R12 name is held as a code and a display name. Source: "The R12 job name was the job key flexfield segments joined. In Fusion the code is PER_JOBS_F.JOB_CODE and the display name is PER_JOBS_F_TL.NAME." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
- **PER_JOBS.NAME → PER_JOBS_F_TL.NAME.** Source: "The R12 job name was the job key flexfield segments joined. In Fusion the code is PER_JOBS_F.JOB_CODE and the display name is PER_JOBS_F_TL.NAME." ([notes](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md))
## What the new code will read from Fusion

Every Fusion table the group needs delivered, with the columns it uses. The columns named in the joins and filters above are needed too.

| Fusion table | Columns used | History held from |
|---|---|---|
| HR_ALL_POSITIONS_F | EFFECTIVE_START_DATE, POSITION_ID | 2015-01-01 |
| PER_GRADES_F | GRADE_ID | 2015-01-01 |
| PER_GRADES_F_TL | NAME | not recorded |
| PER_JOBS_F | APPROVAL_AUTHORITY, ATTRIBUTE3, BENCHMARK_JOB_FLAG, EFFECTIVE_START_DATE, EMPLOYEE_RIGHTS_FLAG, JOB_ID, JOB_CODE | 2015-01-01 |
| PER_JOBS_F_TL | NAME | 2015-01-01 |
## Open questions

None.
