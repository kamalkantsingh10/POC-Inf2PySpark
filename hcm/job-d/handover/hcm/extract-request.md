Status: draft, not reviewed

# Extract request: group job-d

*TEST DATA: written by the build standing in for the AI analyst, from the group's mapping, which rests on a hand-made export and stand-in notes. The HCM team's decisions on the mapping are not recorded yet, so this is a draft of what the extract must deliver.*

## What this document is

It is for the HCM team member who builds the HCM Extract. It lists **exactly what the group `job-d` needs delivered from Fusion**: which Fusion tables, which columns of each, which rows, and how the tables link. It is worked out from the group's mapping ([mapping.md](../../../../hcm/job-d/mapping.md)), so nothing here is new: it is the same mapping, turned round to face Fusion.

The HCM team then fills in how each column will be delivered (database item, extract, block, file, column name in the file) in the sheet [extract-request.csv](../../../../hcm/job-d/extract-request.csv). Filled in, it tells the data engineering team what will arrive and what each file column is.

## In short

- **5 Fusion tables, 20 columns**: 12 hold data the old code reads, 8 are needed only to join the tables or to pick the right rows. The second kind is easy to leave out of an extract, and the data cannot be put together without it.
- **Suggested shape:** one block per Fusion table, linked as shown in each section.
- **Neither the list of database items nor the existing extract definitions was available**, so no database item is suggested here and nothing says whether a column is already delivered by an extract. With those two lists this request could suggest the item for each column. **The database item for each column is the HCM team's to fill in.**

## What is not known yet

These cannot be worked out from the mapping. Each needs an answer before the extract is built; the "Agreed" column is empty until it has one.

| Question | Who knows | What the mapping says | Agreed |
|---|---|---|---|
| One extract for this group, or columns added to an extract that exists? | HCM team | Nothing: no list of existing extracts was available | |
| Every run a full file, or only what changed? | Data engineering team, with the HCM team | Nothing: the request to the HCM team does not say how the old code loads | |
| How often, and by when? | Data engineering team | Nothing | |
| Today's rows only, or every dated row? | HCM team, with the data engineering team | HR_ALL_POSITIONS_F, PER_GRADES_F, PER_JOBS_F, PER_JOBS_F_TL keep one row per period. `PER_JOBS.DATE_FROM` needs the **earliest** row of each job, so today's row alone is not enough for `PER_JOBS_F`. | |
| Which languages? | HCM team | The mapping reads the `US` rows of PER_GRADES_F_TL, PER_JOBS_F_TL | |
| Codes as they are, or their meanings? | Data engineering team, with the HCM team | PER_JOBS_F.APPROVAL_AUTHORITY, PER_JOBS_F.BENCHMARK_JOB_FLAG hold codes. The mapping uses the codes | |
| How are old and new keys matched? | HCM team | HR_ALL_POSITIONS_F.POSITION_ID, PER_GRADES_F.GRADE_ID, PER_JOBS_F.JOB_ID do not hold the R12 values. The data engineering team needs the key map (old id, new id) as a file too, or the old and new data cannot be compared | |
| File format: delimiter, date format, encoding, header row | HCM team, with the data engineering team | Nothing | |
## Block: `HR_ALL_POSITIONS_F`

- **Replaces:** `HR_ALL_POSITIONS_F`
- **Rows needed:** `HR_ALL_POSITIONS_F.EFFECTIVE_START_DATE <= :as_of_date AND HR_ALL_POSITIONS_F.EFFECTIVE_END_DATE >= :as_of_date`
- **Links to the first block of its group by:** nothing: it is the first block
- **Date-effective.** Fusion holds its rows from: 2015-01-01

| Fusion column | Type | Needed | Serves | What happens to the value | Note | Database item | Column in the file |
|---|---|---|---|---|---|---|---|
| HR_ALL_POSITIONS_F.EFFECTIVE_START_DATE | DATE | holds data, and to filter | HR_ALL_POSITIONS_F.EFFECTIVE_START_DATE | Use as it is |  | | |
| HR_ALL_POSITIONS_F.POSITION_ID | NUMBER | holds data | HR_ALL_POSITIONS_F.POSITION_ID | The key values are not the R12 values: match old and new rows through the integration key map | key of the table (Fusion comment) | | |
| HR_ALL_POSITIONS_F.EFFECTIVE_END_DATE | DATE | to filter | (no old column) |  |  | | |
## Block: `PER_GRADES_F`

- **Replaces:** `PER_GRADES`
- **Rows needed:** `PER_GRADES_F.EFFECTIVE_START_DATE <= :as_of_date`
- **Links to the first block of its group by:** nothing: it is the first block
- **Date-effective.** Fusion holds its rows from: 2015-01-01

| Fusion column | Type | Needed | Serves | What happens to the value | Note | Database item | Column in the file |
|---|---|---|---|---|---|---|---|
| PER_GRADES_F.GRADE_ID | NUMBER | holds data, and to join | PER_GRADES.GRADE_ID | The key values are not the R12 values: match old and new rows through the integration key map | key of the table (Fusion comment) | | |
| PER_GRADES_F.EFFECTIVE_START_DATE | DATE | to filter | (no old column) |  |  | | |
## Block: `PER_GRADES_F_TL`

- **Replaces:** `PER_GRADES`
- **Rows needed:** `PER_GRADES_F_TL.LANGUAGE = 'US'`
- **Links to the first block of its group by:** `PER_GRADES_F_TL.GRADE_ID = PER_GRADES_F.GRADE_ID`

| Fusion column | Type | Needed | Serves | What happens to the value | Note | Database item | Column in the file |
|---|---|---|---|---|---|---|---|
| PER_GRADES_F_TL.NAME | VARCHAR2 | holds data | PER_GRADES.NAME | Use as it is |  | | |
| PER_GRADES_F_TL.GRADE_ID | NUMBER | to join | (no old column) |  | key of the table (Fusion comment) | | |
| PER_GRADES_F_TL.LANGUAGE | VARCHAR2 | to filter | (no old column) |  |  | | |
## Block: `PER_JOBS_F`

- **Replaces:** `PER_JOBS`
- **Rows needed:** `PER_JOBS_F.EFFECTIVE_START_DATE <= :as_of_date AND PER_JOBS_F.EFFECTIVE_END_DATE >= :as_of_date`
- **Links to the first block of its group by:** nothing: it is the first block
- **Date-effective.** Fusion holds its rows from: 2015-01-01

| Fusion column | Type | Needed | Serves | What happens to the value | Note | Database item | Column in the file |
|---|---|---|---|---|---|---|---|
| PER_JOBS_F.APPROVAL_AUTHORITY | VARCHAR2 | holds data | PER_JOBS.APPROVAL_AUTHORITY | Translate the code: 1 becomes L1, 2 becomes L2 | holds a code (R12 lookup JOB_APPROVAL) | | |
| PER_JOBS_F.ATTRIBUTE3 | VARCHAR2 | holds data | PER_JOBS.ATTRIBUTE1 | Use as it is; note the segment moved from ATTRIBUTE1 to ATTRIBUTE3 | flexfield segment | | |
| PER_JOBS_F.BENCHMARK_JOB_FLAG | VARCHAR2 | holds data | PER_JOBS.BENCHMARK_JOB_FLAG | Use as it is: Y and N are kept | holds a code (R12 lookup YES_NO) | | |
| PER_JOBS_F.EFFECTIVE_START_DATE | DATE | holds data, and to filter and to join | PER_JOBS.DATE_FROM | One R12 row is several Fusion rows over time: take the earliest start date |  | | |
| PER_JOBS_F.EMPLOYEE_RIGHTS_FLAG | VARCHAR2 | holds data | PER_JOBS.EMP_RIGHTS_FLAG | Use as it is; the column is renamed |  | | |
| PER_JOBS_F.JOB_CODE | VARCHAR2 | holds data | PER_JOBS.NAME | First of two: the job code. Which of the two the target needs is for the to-be |  | | |
| PER_JOBS_F.JOB_ID | NUMBER | holds data, and to join | PER_JOBS.JOB_ID | The key values are not the R12 values: match old and new rows through the integration key map | key of the table (Fusion comment) | | |
| PER_JOBS_F.EFFECTIVE_END_DATE | DATE | to filter | (no old column) |  |  | | |
## Block: `PER_JOBS_F_TL`

- **Replaces:** `PER_JOBS`
- **Rows needed:** `PER_JOBS_F_TL.LANGUAGE = 'US'`
- **Links to the first block of its group by:** `PER_JOBS_F_TL.JOB_ID = PER_JOBS_F.JOB_ID AND PER_JOBS_F_TL.EFFECTIVE_START_DATE = PER_JOBS_F.EFFECTIVE_START_DATE`
- **Date-effective.** Fusion holds its rows from: 2015-01-01

| Fusion column | Type | Needed | Serves | What happens to the value | Note | Database item | Column in the file |
|---|---|---|---|---|---|---|---|
| PER_JOBS_F_TL.NAME | VARCHAR2 | holds data | PER_JOBS.NAME | Second of two: the display name |  | | |
| PER_JOBS_F_TL.EFFECTIVE_START_DATE | DATE | to join | (no old column) |  |  | | |
| PER_JOBS_F_TL.JOB_ID | NUMBER | to join | (no old column) |  | key of the table (Fusion comment) | | |
| PER_JOBS_F_TL.LANGUAGE | VARCHAR2 | to filter | (no old column) |  |  | | |
## What the data engineering team will receive

Not filled in yet. When the HCM team has completed the last columns of the sheet (database item, extract, block, file, column in the file, format), this section lists each file with its columns, and for each column the Fusion column it is and the old column it replaces.
## Open questions

None for the analyst. What the teams must agree is in "What is not known yet".
