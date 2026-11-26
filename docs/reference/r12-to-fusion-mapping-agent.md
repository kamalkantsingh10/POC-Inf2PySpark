# R12 to Fusion HCM Reporting Mapping Agent

*Design note: draft for discussion*

## Contents

1. Purpose and scope
2. Design principles
3. Data inputs and how to obtain them
4. Delivery approach: stages, gates and slices
5. End-to-end flow
6. Triage at scale
7. Stage 1: column mapping
8. Rule-based match: rule catalogue
9. Confidence scoring and routing
10. Stage 2: DBI mapping
11. Stage 3: extract design and accelerator
12. History requirements
13. Reconciliation
14. Master mapping sheet and review files
15. Risks and mitigations
16. Decisions so far and open questions

---

## 1. Purpose and scope

We are moving HR from Oracle E-Business Suite R12 (HRMS) to Oracle Fusion Cloud HCM ("R13"). New OLAP reports will be fed by **HCM Extracts delivered as CSV files**.

For each of the **~8,000 R12 columns** the current reports use, we need to know:

1. Which Fusion table and column holds the same information
2. Which database item (DBI) exposes it to HCM Extracts
3. Which extract, block and CSV column it lands in, for which OLAP fact or dimension

Oracle publishes no official column-level EBS R12 → Fusion HCM mapping. This note proposes an AI-assisted pipeline that **produces the mapping from real metadata, scores its confidence, documents its reasoning, routes uncertain rows to people, and proves the result with data**, without the AI ever seeing HR data.

## 2. Design principles

- **The agent picks, it doesn't invent.** The LLM may only choose from candidates retrieved from real metadata. Code checks every table, column and DBI name.
- **Rules first, LLM for judgement.** A versioned rule catalogue (section 8) handles everything it can. The LLM handles only the ambiguous rows.
- **The LLM never sees data.** It works on metadata only: table and column names, descriptions, flexfield definitions and DBI definitions. Reconciliation runs as scripts beside the data and returns only pass/fail.
- **File-based, not connected.** The agent does not connect to R12 or Fusion. It produces query packs; people run them and hand over the output files.
- **Humans decide the hard cases.** A review gate follows each stage, using CSV files.
- **Every row is explainable.** Confidence, rationale, sources, which rule fired and detailed notes are recorded on every row.
- **Deliver in vertical slices.** Each fact or dimension goes through all stages before the next starts.
- **Runs in our own tenant.** Model, vector search and orchestration stay inside the organisation's Azure environment (UK data processing).

## 3. Data inputs and how to obtain them

**Priority:** **Must** = the agent can't produce reliable mappings without it. **Nice** = it raises accuracy or saves review effort.

| Input | Priority | What it provides | Availability | How |
|---|---|---|---|---|
| R12 column list | **Must** | **The work queue**: which columns are in scope and which reports use them | Internal | Existing report inventory |
| EBS eTRM (table/column reference) | **Must** | R12 table and column descriptions: **the meaning of each source column**, so matching works on meaning, not just name | Oracle login / Internal | Query `FND_TABLES` / `FND_COLUMNS` in our own R12 (preferred); or etrm.oracle.com (MOS account, downloadable for local use) |
| R12 DFF / KFF definitions | **Must** | **What each ATTRIBUTEn and segment actually means**; without these, custom columns can't be mapped | Internal | SQL on R12 (3.2) |
| R12 custom tables | **Must** | Custom structures not covered by any Oracle documentation: **the custom scope** | Internal | SQL on R12 (3.2) + legacy technical docs |
| Fusion Tables and Views for HCM | **Must** | Every Fusion table and column, with data type, description and flexfield usage: **the candidate pool the agent maps to**. Older releases stay online, so you can compare releases. | **Public** | Crawl docs.oracle.com, or use a PDF/download if offered (3.1) |
| Fusion release version | **Must** | **Pins the mapping to the deployed release** | Internal | Fusion UI (*About This Application*) |
| Fusion flexfield configuration | **Must** | **Where the custom attributes landed** in Fusion EFFs/DFFs | Internal | Fusion UI / BI Publisher SQL (3.3) |
| DBI dictionary | **Must** | DBI → user entity → table.column: **the link from a Fusion column to what HCM Extracts can use** | Internal | BI Publisher SQL (3.4), run by a person, file handed over |
| CSV conventions | **Must** | Naming, headers, encoding, delivery: **consistent CSV column names and templates** | Internal | Workshop with ETL/warehouse team |
| OLAP model | **Must** | Facts, dimensions, grain, history per field: **groups the extracts and sets changes-only / snapshot settings** | Internal | Workshop with BI team |
| Golden test set | **Must** | Hand-confirmed mappings: **measures accuracy and sets the confidence threshold** | Internal | Functional + technical reviewers (3.5) |
| Cloud Readiness / BICC deprecation lists | **Must** (ongoing) | What changes each quarterly release: **triggers to re-run mapping and validation** | **Public** | Oracle Cloud Readiness pages per release |
| HDL migration mapping | Nice (high value) | R12 → HDL attribute decisions already made: **the biggest shortcut and a golden-set source** | Internal | Data migration team / SI |
| R12 report logic | Nice (top 20–30 reports recommended) | Filters, joins, derivations and date logic: **reproducing report numbers, not just columns**; defines populations for reconciliation | Internal | Export report definitions / RPD |
| R12 lookups | Nice | R12 code values: **value translation between R12 and Fusion codes** | Internal | SQL on R12 (3.2) |
| R12 aggregate profile | Nice | Null and distinct counts: **finds dead columns to drop from scope** | Internal | Aggregate SQL on R12 (3.2), run beside the data |
| Fusion lookups | Nice | Fusion code values: **builds value-translation rules** | Internal | Fusion UI / BI Publisher SQL (3.3) |
| Fusion HCM Analytics (FDI) table model | Nice | Oracle's prebuilt fact/dimension model for Fusion HCM: **a reference design for the OLAP model, grain and history decisions** (excludes DFF tables) | **Public** (downloadable ZIP) | FDI documentation on docs.oracle.com |
| HDL business objects / attributes | Nice | The Fusion load structure (objects, attributes, keys): **links data migration attributes to Fusion columns** | **Public** + Fusion UI | HDL guide on docs.oracle.com; *View Business Objects* task |
| HCM Extracts concepts, user entities | Nice | How extracts, blocks, user entities and delivery work: **background for extract design and the accelerator** | **Public** | *Administering HCM Extracts* guide on docs.oracle.com |
| EBS R12 HRMS functional docs | Nice | The R12 HR data model and business meaning: **context for interpreting R12 columns** | **Public** | EBS 12.2 documentation library on docs.oracle.com |
| HCM Cloud Solution Library | Nice | Annotated HDL templates and white papers: **worked examples of how R12-style data lands in Fusion** | Oracle login | Oracle Customer Connect, HCM Integrations community |
| Config workbooks / functional design | Nice | **Why Fusion is set up the way it is** (enterprise, legal employers, flexfield contexts) | Internal | Functional teams |
| Existing extract definitions | Nice | Blocks, data elements, naming patterns: **reuse and the skeleton for the accelerator** | Internal | *Extract Definitions* export (XML) |

> **SQL in this section is a starting point.** Names are standard for EBS R12 and recent Fusion releases, but **verify them against the deployed versions** first. R12 queries run on a read-only account; Fusion queries run as BI Publisher data models. **All queries return metadata only**, except the aggregate profile, which is run beside the data and never passed to the agent.

### 3.1 Public sources

| Source | Where | Notes for ingestion |
|---|---|---|
| Tables and Views for HCM | `https://docs.oracle.com/en/cloud/saas/human-resources/oedmh/` (release-specific versions under paths such as `/25a/oedmh/`) | One HTML page per table. Parse into JSON `{release, table, column, type, description, flexfield}`. **Pin to the deployed release.** |
| Fusion HCM Analytics (FDI) tables | FDI documentation on docs.oracle.com (downloadable ZIP per release) | Fact (`F`), dimension (`D`) and aggregate (`A`) tables: a reference for the OLAP design. |
| HCM Data Loader guide | `https://docs.oracle.com/en/cloud/saas/human-resources/fahdl/` | Business objects, attributes, keys. |
| Administering HCM Extracts guide | docs.oracle.com, Human Resources library | User entities, blocks, delivery, changes-only mode. |
| EBS 12.2 documentation library | `https://docs.oracle.com/cd/E26401_01/` | R12 HRMS data model background. |
| Cloud Readiness (What's New) | `https://docs.oracle.com/en/cloud/saas/readiness/` | Quarterly changes and deprecations. |

**Use of public documentation:** the pages are free to read, and some guides are offered as downloads; use those where they exist. Oracle documentation is copyrighted and covered by Oracle's website terms of use. Internal use by a licensed customer to support its own implementation is the normal, intended use, but **confirm with information governance or legal before ingesting it into an AI tool**. Keep copies internal (no republishing), crawl politely (rate-limited, off-peak), and record the source URL, release and download date for every page.

### 3.2 R12 queries (metadata)

**Column metadata (eTRM content from our own database)**

```sql
SELECT t.table_name, c.column_name, c.column_type, c.width, c.description
FROM   fnd_tables  t
JOIN   fnd_columns c ON c.application_id = t.application_id
                    AND c.table_id       = t.table_id
WHERE  t.table_name IN (/* in-scope tables */)
ORDER  BY t.table_name, c.column_sequence;
```

For tables not registered in FND (for example custom ones), fall back to `ALL_TAB_COLUMNS` joined to `ALL_COL_COMMENTS`.

**DFF definitions**

```sql
SELECT df.application_table_name,
       u.descriptive_flexfield_name,
       u.descriptive_flex_context_code AS context,
       u.application_column_name       AS column_name,
       u.end_user_column_name          AS segment_name,
       tl.form_left_prompt             AS prompt,
       u.flex_value_set_id,
       u.enabled_flag
FROM   fnd_descriptive_flexs df
JOIN   fnd_descr_flex_column_usages u
       ON  u.application_id             = df.application_id
       AND u.descriptive_flexfield_name = df.descriptive_flexfield_name
JOIN   fnd_descr_flex_col_usage_tl tl
       ON  tl.application_id                = u.application_id
       AND tl.descriptive_flexfield_name    = u.descriptive_flexfield_name
       AND tl.descriptive_flex_context_code = u.descriptive_flex_context_code
       AND tl.application_column_name       = u.application_column_name
       AND tl.language = 'US'
WHERE  df.application_table_name IN (/* in-scope tables */)
ORDER  BY 1, 2, 3, 4;
```

**KFF definitions (Job, Grade, Position, People Group, Costing)**

```sql
SELECT s.id_flex_code, st.id_flex_structure_code, s.segment_num,
       s.segment_name, s.application_column_name, s.flex_value_set_id
FROM   fnd_id_flex_segments   s
JOIN   fnd_id_flex_structures st
       ON  st.application_id = s.application_id
       AND st.id_flex_code   = s.id_flex_code
       AND st.id_flex_num    = s.id_flex_num
WHERE  (s.application_id = 800 AND s.id_flex_code IN ('JOB', 'GRD', 'POS'))
   OR  (s.application_id = 801 AND s.id_flex_code IN ('GRP', 'COST'))
ORDER  BY 1, 2, 3;
```

**Custom objects**

```sql
SELECT owner, table_name
FROM   all_tables
WHERE  owner LIKE 'XX%' OR table_name LIKE 'XX%';   -- adjust to local naming convention
```

**Lookups**

```sql
SELECT lookup_type, lookup_code, meaning, enabled_flag
FROM   hr_lookups
WHERE  lookup_type IN (/* types referenced by in-scope columns */)
ORDER  BY lookup_type, lookup_code;
```

**Aggregate profile (run beside the data; only the flags are passed on)**

```sql
SELECT COUNT(*)                 AS row_count,
       COUNT(DISTINCT <column>) AS distinct_count,
       SUM(CASE WHEN <column> IS NULL THEN 1 ELSE 0 END) AS null_count
FROM   <table>
WHERE  SYSDATE BETWEEN effective_start_date AND effective_end_date;
```

A local script turns these figures into flags (for example `always_null`, `single_value`). Only the flags go to the agent.

**Report logic:** export report definitions (OBIEE repository documentation, BI Publisher data models, custom SQL) for the top 20–30 reports. Record the filters, derivations and date logic per column.

### 3.3 Fusion queries and UI (metadata)

- **Release version:** user menu → *About This Application*.
- **Flexfield configuration:** *Setup and Maintenance* → *Manage Descriptive / Extensible Flexfields*; for bulk export:

```sql
SELECT s.descriptive_flexfield_code, s.context_code, s.segment_code,
       s.column_name, tl.name AS segment_name, s.value_set_id, s.enabled_flag
FROM   fnd_df_segments_b  s
JOIN   fnd_df_segments_tl tl
       ON  tl.application_id             = s.application_id
       AND tl.descriptive_flexfield_code = s.descriptive_flexfield_code
       AND tl.context_code               = s.context_code
       AND tl.segment_code               = s.segment_code
       AND tl.language = 'US'
ORDER  BY 1, 2, 3;
```

- **Lookups:** *Manage Common Lookups*, or BI Publisher on `FND_LOOKUP_VALUES_VL`.
- **HDL business objects:** *My Client Groups* → *Data Exchange* → *View Business Objects*.

### 3.4 Extract metadata

**DBI dictionary (BI Publisher data model)**

```sql
SELECT dbi.base_user_name        AS dbi_name,
       dbi.data_type,
       dbi.definition_text       AS column_expression,
       ue.base_user_entity_name  AS user_entity,
       r.base_route_name         AS route,
       r.text                    AS route_sql
FROM   ff_database_items dbi
JOIN   ff_user_entities  ue ON ue.user_entity_id = dbi.user_entity_id
JOIN   ff_routes         r  ON r.route_id        = ue.route_id
WHERE  ue.legislation_code IS NULL OR ue.legislation_code = 'GB';
```

Also export `FF_DATA_DICTIONARY` (documented as the data dictionary of database items and groups); it may simplify the DBI-to-column work.

- **Existing extract definitions:** *Data Exchange* → *Extract Definitions* → export (XML).
- **CSV conventions and OLAP model:** one-page interface spec agreed with the ETL and BI teams.

### 3.5 Golden test set

A set of **150–200 hand-confirmed mappings** used as the answer key:

- **Sampling:** stratified across tables and difficulty: simple one-to-one, table splits, DFF/KFF, custom tables, known "no equivalent" and "no DBI" cases, roughly in proportion to the full list.
- **Confirmation:** each row is confirmed by one functional and one technical reviewer.
- **Seeding:** from the HDL migration mapping if it exists.
- **Use:** measures accuracy by status type, sets the confidence threshold, and acts as a regression test after any rule or prompt change.
- **Growth:** reviewed corrections from the gates are added over time.

---

## 4. Delivery approach: stages, gates and slices

### Stages

| Stage | What happens | Output | Gate |
|---|---|---|---|
| **0. Preparation** | Collect metadata (query packs run by people), ingest public docs, triage, tag columns to OLAP objects | Knowledge store; tagged column list | BI team confirms tagging |
| **1. Column mapping** | R12 column → Fusion table.column (rules → retrieval → LLM → name check) | Stage 1 columns in master sheet | **Gate 1:** functional + technical review CSV |
| **2. DBI mapping** | Fusion table.column → DBI + user entity | Stage 2 columns | **Gate 2:** extract team reviews DBI exceptions CSV |
| **3. Extract** | Extract design, definition XML, CSV template, draft fast formulas, test pack | Stage 3 columns + build artefacts | Extract team builds/imports in test |
| **4. Reconciliation** | Paired query scripts run beside the data | Pass/fail per row | Slice is "done" only on pass |

### Vertical slices

The work runs **one OLAP object at a time through all stages**, not all 8,000 columns stage by stage.

- **Prerequisite:** every column is tagged with `olap_object` and `role` (attribute / measure / key). The agent proposes a first draft from table and report usage; the BI team confirms it.
- **Shared columns are mapped once:** keys and common dates used by several objects have one Stage 1 mapping, reused everywhere. Only Stages 2–3 differ by object.
- **Suggested order:**
  1. **Pilot: Dim Job or Dim Grade.** Small, with some flexfield segments: proves the full pipeline, including reconciliation, in one or two weeks.
  2. **Dim Organisation, Dim Position, Dim Person.** Person is the largest and holds most custom attributes.
  3. **Facts:** Assignment snapshot, Movements, Salary. Facts come last because they carry keys to the dimensions.
- **Lessons feed forward:** gate corrections become rules (section 8) and golden mappings, so each slice runs faster than the last.

## 5. End-to-end flow

```mermaid
flowchart TD
    P[Public Oracle docs<br/>Tables and Views, FDI, guides] --> K
    Q[Metadata query packs<br/>run by people, files handed over] --> K
    K[Knowledge store<br/>structured JSON + vector index] --> S1
    T[Triage + tagging<br/>facts / dimensions] --> S1

    subgraph ST1[Stage 1: Column mapping]
        S1[Rule-based match] -- no rule fired --> RT[Candidate retrieval]
        RT --> L[LLM decision]
        L --> NC[Name + type check]
        S1 -- rule fired --> NC
    end

    NC --> G1{{Gate 1<br/>review CSV}}
    G1 --> D[Stage 2: DBI lookup<br/>user entity choice]
    D --> G2{{Gate 2<br/>DBI exceptions CSV}}
    G2 --> X[Stage 3: Extract accelerator<br/>design, XML, CSV template]
    X --> RC[Reconciliation scripts<br/>run beside data, pass/fail only]
    RC --> M[(Master mapping sheet)]

    G1 -- corrections --> RL[Rule catalogue<br/>+ golden set]
    G2 -- corrections --> RL
    RL --> S1
```

## 6. Triage at scale

Before mapping, cut the ~8,000 columns down to real work:

| Triage rule | Action |
|---|---|
| Same column used by several reports | Deduplicate: map once, list all reports |
| Audit (WHO) columns, technical columns | Standard rule (section 8, T-rules); no individual mapping |
| Columns always null or single-valued (from local profile flags) | Propose out of scope; BI team confirms |
| DFF segments not enabled in R12 | Out of scope |
| Columns used only as join keys | Map as keys (rule M10); not displayed |
| Group the rest by table and flexfield context | One decision can cover a whole context |

## 7. Stage 1: column mapping

1. **Rule-based match:** the rule catalogue (section 8) runs in precedence order. The first rule that fires sets the target, status and base confidence and records its `rule_id`.
2. **Candidate retrieval** (rows with no rule fired): semantic search over Fusion columns (name, description, flexfield segment names) returns the top 5–10 candidates.
3. **LLM decision:** the model picks from the candidates only and returns structured JSON: target column(s), filter condition, status, confidence, rationale, sources, notes, open question.
4. **Name and type check:** code confirms that every target exists in the pinned release and that the data types are compatible. Any failure goes to Review with the reason.
5. **Gate 1:** the review CSV (section 14).

## 8. Rule-based match: rule catalogue

### How rules work

- Rules are stored as **versioned data** (YAML or CSV in source control), not hard-coded.
- They run in **precedence order**; the **first match wins**.
- Every mapped row records the **`rule_id`** that fired.
- Each rule has an **owner**, a **source** (Oracle docs, review decision, golden set) and a **verified** flag. An unverified rule can propose a mapping but always sends the row to review.
- **Guard rules (G)** apply after every match and can lower confidence or send a row to review.
- **Human decisions always win:** rules never override a Gate 1 or Gate 2 decision.
- A rule change triggers a re-run of the rows that rule touched.

### Precedence

| Order | Rule group | Purpose |
|---|---|---|
| 1 | **H**: Human / golden decisions | Already decided; reuse |
| 2 | **T**: Triage | Standard handling for audit, technical and dead columns |
| 3 | **X**: Exclusions / special routing | Send custom, DFF and KFF columns down the right path |
| 4 | **C**: Curated column renames | Known R12 → Fusion column changes |
| 5 | **S**: Table split rules | One R12 table spread over several Fusion tables |
| 6 | **R**: Table renames + same column | Fusion table renamed, column name kept |
| 7 | **E**: Exact match | Same table, same column |
| 8 | **F**: Flexfield segment match | DFF segment → Fusion flexfield segment by name |
| — | *No rule fired* | → candidate retrieval + LLM |

### Rule catalogue (seed)

> **All seed entries must be verified** against Tables and Views for the deployed release before their `verified` flag is set. Until then they propose and route to review. The lists are starting points, to be extended from reviews.

**H: Human / golden decisions**

| ID | Condition | Action | Base confidence |
|---|---|---|---|
| H1 | Row matches an approved Gate 1 decision or golden mapping | Reuse the decision | 1.00 |

**T: Triage**

| ID | Condition | Action | Status |
|---|---|---|---|
| T1 | WHO columns: `CREATED_BY`, `CREATION_DATE`, `LAST_UPDATED_BY`, `LAST_UPDATE_DATE`, `LAST_UPDATE_LOGIN` | Map to the same-named Fusion column on the target table (if a report uses them), else out of scope | Direct / Out of scope |
| T2 | `OBJECT_VERSION_NUMBER` | Same-named Fusion column; normally out of scope for reporting | Out of scope |
| T3 | `REQUEST_ID`, `PROGRAM_APPLICATION_ID`, `PROGRAM_ID`, `PROGRAM_UPDATE_DATE` | Out of scope unless a report uses them | Out of scope |
| T4 | Local profile flag `always_null` | Propose out of scope | Review |
| T5 | DFF segment not enabled in R12 | Out of scope | Out of scope |

**X: Exclusions / special routing**

| ID | Condition | Action |
|---|---|---|
| X1 | Custom table (`XX%` or local convention) | Never rule-matched: retrieval + LLM, then functional review |
| X2 | DFF column (`ATTRIBUTE1..n`, `ATTRIBUTE_CATEGORY`, `*_INFORMATION*`) | **Never match by column name** (R12 `ATTRIBUTE5` ≠ Fusion `ATTRIBUTE5`): resolve the segment meaning, then rule F1 or LLM |
| X3 | KFF segment column (`SEGMENT1..n` on job/grade/position definitions, people groups, cost allocation) | Resolve the segment meaning from KFF metadata, then LLM; never auto-accept |
| X4 | Column with a lookup type | Map normally **and** add transformation rule "lookup translation required" |

**C: Curated column renames (examples)**

| ID | R12 | Fusion | Notes |
|---|---|---|---|
| C1 | `PER_ALL_PEOPLE_F.EMPLOYEE_NUMBER` | `PER_ALL_PEOPLE_F.PERSON_NUMBER` | |
| C2 | `PER_PAY_PROPOSALS.PROPOSED_SALARY_N` | `CMP_SALARY.SALARY_AMOUNT` | Verify amount basis (annual vs. period) |
| C3 | `PER_PAY_PROPOSALS.CHANGE_DATE` | `CMP_SALARY.DATE_FROM` | |
| C… | *Added from reviews* | | |

**S: Table split rules: `PER_ALL_PEOPLE_F`**

| ID | R12 columns | Fusion target | Filter condition |
|---|---|---|---|
| S1 | `LAST_NAME`, `FIRST_NAME`, `MIDDLE_NAMES`, `TITLE`, `KNOWN_AS`, `FULL_NAME`, `PRE_NAME_ADJUNCT`, `SUFFIX` | `PER_PERSON_NAMES_F` (same column names) | `NAME_TYPE = 'GLOBAL'`; effective date |
| S2 | `SEX`, `MARITAL_STATUS` | `PER_PEOPLE_LEGISLATIVE_F` | `LEGISLATION_CODE = 'GB'`; effective date |
| S3 | `DATE_OF_BIRTH`, `TOWN_OF_BIRTH`, `COUNTRY_OF_BIRTH` | `PER_PERSONS` | Not date-tracked |
| S4 | `NATIONAL_IDENTIFIER` | `PER_NATIONAL_IDENTIFIERS.NATIONAL_IDENTIFIER_NUMBER` | Identifier type for the NI number |
| S5 | `EMAIL_ADDRESS` | `PER_EMAIL_ADDRESSES.EMAIL_ADDRESS` | Email type (e.g. work) |

Split rules set status **Direct (with filter)**. The filter condition is recorded on the row and carried into the DBI and extract stages.

**R: Table renames + same column (seed)**

| ID | R12 table | Fusion table(s) | Notes |
|---|---|---|---|
| R1 | `PER_ALL_ASSIGNMENTS_F` | `PER_ALL_ASSIGNMENTS_M` | Filter on `ASSIGNMENT_TYPE` (employee / contingent / employment terms) and `EFFECTIVE_LATEST_CHANGE = 'Y'` for one row per date |
| R2 | `PER_JOBS` | `PER_JOBS_F` (+ `PER_JOBS_F_TL` for name) | Name/description → TL rule (R9) |
| R3 | `PER_GRADES` | `PER_GRADES_F` (+ `PER_GRADES_F_TL`) | |
| R4 | `HR_ALL_ORGANIZATION_UNITS` | `HR_ALL_ORGANIZATION_UNITS_F` (+ `HR_ORGANIZATION_UNITS_F_TL`) | |
| R5 | `HR_ALL_POSITIONS_F` | `HR_ALL_POSITIONS_F` (+ `HR_ALL_POSITIONS_F_TL`) | |
| R6 | `PER_PAY_PROPOSALS` | `CMP_SALARY` | Columns via C-rules |
| R7 | `PER_PERIODS_OF_SERVICE` | `PER_PERIODS_OF_SERVICE` | Now the work relationship |
| R8 | `PER_PERSON_TYPE_USAGES_F` | `PER_PERSON_TYPE_USAGES_M` | Person type values differ: lookup translation |
| R9 | *TL rule:* name/description columns on any R12 base table | Matching Fusion `_TL` table | `LANGUAGE = 'US'` |
| R… | *Added from reviews* | | |

**E: Exact match**

| ID | Condition | Status | Base confidence |
|---|---|---|---|
| E1 | Same table name and same column name exist in Fusion | Direct | 0.85 (before guards) |
| E2 | Effective dates (`EFFECTIVE_START_DATE`, `EFFECTIVE_END_DATE`) on a mapped date-tracked table | Direct | 0.95 |
| E3 | Surrogate keys (`PERSON_ID`, `ASSIGNMENT_ID`, `JOB_ID`, `GRADE_ID`, `POSITION_ID`, `ORGANIZATION_ID`, `LOCATION_ID`) | Direct (role = key); **note: values differ in Fusion**, so reconcile via the integration key map | 0.90 |
| E4 | `BUSINESS_GROUP_ID` | **Open**: the concept changes (enterprise / legal employer); functional decision | — |

**F: Flexfield segment match**

| ID | Condition | Status | Base confidence |
|---|---|---|---|
| F1 | R12 DFF/KFF segment name or prompt exactly matches a Fusion flexfield segment name (same object area) | Direct | 0.85 |
| F2 | Close (not exact) name match | → LLM with both definitions | — |

**G: Guard rules (after every match)**

| ID | Check | Effect |
|---|---|---|
| G1 | Target table.column exists in the pinned Fusion release | Fail → Review, reason "target not found" |
| G2 | Data types compatible (text ↔ text, number ↔ number, date ↔ date/timestamp) | Mismatch → −0.20 and Review |
| G3 | Description similarity between R12 and Fusion column above threshold | Below → −0.15 (catches same name, different meaning) |
| G4 | Rule `verified = false` | Always Review |
| G5 | Target column already mapped from a different R12 column in the same object | Flag possible merge → Review |

### Rule file format (example)

```yaml
- id: S1
  group: split
  description: Person name columns move to PER_PERSON_NAMES_F
  match:
    r12_table: PER_ALL_PEOPLE_F
    r12_columns: [LAST_NAME, FIRST_NAME, MIDDLE_NAMES, TITLE, KNOWN_AS,
                  FULL_NAME, PRE_NAME_ADJUNCT, SUFFIX]
  target:
    fusion_table: PER_PERSON_NAMES_F
    fusion_column: "{same}"
    filter: "NAME_TYPE = 'GLOBAL'"
  status: Direct (with filter)
  base_confidence: 0.95
  source: Tables and Views for HCM (release pinned)
  owner: technical-lead
  verified: false
```

## 9. Confidence scoring and routing

The LLM's own rating alone is not reliable. The final score combines:

- **The rule that fired:** its base confidence.
- **Retrieval margin:** the gap between the first and second candidate (LLM path only).
- **LLM self-rating:** one input among several.
- **Guard results:** G1–G5 adjustments.
- **Data-verified (Stage 4):** a pass raises the score; a fail sends the row back to review.

**Routing**

- Split/merge, No DBI, No equivalent, Open and unverified-rule rows **always go to review**.
- Others: at or above the threshold → **Auto**, with sample spot-checks; below it → **Review**.
- The threshold is set from the golden test set: the cut-off where auto-accepted rows are almost always right.

## 10. Stage 2: DBI mapping

Deterministic code only: no LLM, no data.

1. **Load the DBI dictionary** (3.4): DBI name, definition text, user entity, route SQL.
2. **Parse each route:** replace context placeholders (`&B1` …) with bind variables, then parse with a SQL parser (for example `sqlglot`, Oracle dialect) to map aliases to tables.
3. **Resolve definitions:** alias + definition text → `TABLE.COLUMN`; mark DBIs whose definition is an expression as **derived**.
4. **Invert to an index:** `TABLE.COLUMN` → [DBI, user entity, data type, derived].
5. **Look up each approved Stage 1 row:**
   - **One DBI:** fill it in.
   - **Several:** choose the one whose user entity fits the object's grain (person- vs. assignment-level); record the alternatives.
   - **None:** status **No DBI** (first confirm that flexfield DBIs have been generated).
6. **Gate 2:** the extract team reviews No DBI, multiple-DBI and derived-DBI rows (decode vs. code, formatting).

Unparseable routes go to a person. The LLM may suggest an alias map, but code checks it against the table list before it is used. Re-export and compare the DBI dictionary after each quarterly release.

## 11. Stage 3: extract design and accelerator

### Grouping by facts and dimensions

- **The OLAP model decides the outputs:** one CSV feed (or output file) per fact or dimension, at its own grain.
- **The Fusion user entities decide the inside:** blocks follow the Fusion hierarchy (person → work relationship → assignment → salary …).

| OLAP object | Grain | Main source | Extract settings |
|---|---|---|---|
| Dim Person | Person version | Person, names, legislative data | Changes-only; history (SCD2) |
| Dim Job / Grade / Position | Object version | Jobs, grades, positions | Small; can share an extract with several outputs |
| Dim Organisation | Org version + hierarchy | Org units, trees | Hierarchy handled separately |
| Fact Assignment snapshot | Assignment × as-of date | Assignments | As-of run; headcount / FTE |
| Fact Movements | Assignment change event | Assignment actions/history | Event extraction |
| Fact Salary | Salary version | Salary | History |

Facts carry the keys to the dimensions; the accelerator checks that every fact key has a matching dimension feed.

### Accelerator outputs (approved rows only)

1. **Extract design spec:** blocks, records, root user entity, parameters (effective date, changes-only, scope), filters (from the rule and row filter conditions).
2. **Extract definition XML:** generated from a hand-built baseline extract that has been exported and used as a skeleton; imported into test, then validated and compiled. *Treat this as an experiment; if import is fragile, fall back to the design spec plus a build checklist.*
3. **CSV template:** BI Publisher (eText/delimited) layout generated from the CSV conventions: column order, headers, formats.
4. **Draft fast formulas:** for No DBI rows the extract team chose to derive; always reviewed by a developer.
5. **Test pack:** reconciliation queries for the slice (section 13).

**Guardrails:** only approved rows; test environments only; normal change process for production; all generated artefacts in version control; a performance review (threading, splitting by legal employer) before go-live.

## 12. History requirements

HR reporting answers questions about **how things were and how they changed**:

- Trends: headcount, FTE, vacancies over time
- Turnover and movements: starters, leavers, transfers, promotions
- Point-in-time reporting ("as at 31 March"; year-end and official returns)
- Pay and progression: salary history, time in grade
- **Back-dated changes:** retro changes are common; history lets past periods be restated correctly

If the warehouse only receives the current state, none of this can be rebuilt later.

**Per field, choose one:**

| Option | Use for | Examples |
|---|---|---|
| Full history (SCD2) | Attributes people trend or report "as at" | Grade, job, organisation, FTE, contract type, salary |
| Periodic snapshot | Facts measured at points in time | Monthly headcount |
| Current only | Attributes nobody trends | Phone, email, address details |

History multiplies volume and extract complexity, so it is decided **per field** (`history` column in the master sheet) by the BI team.

**Risk to check now:** how much history the data migration brings into Fusion. If only current records plus limited history are migrated, older history cannot come from Fusion extracts. It needs a **one-off historical load from R12 into the warehouse before R12 is switched off.**

## 13. Reconciliation

**The LLM never sees data.** The agent generates **query scripts and a comparison script**; people run them beside the data; only **pass / fail / reason** per row comes back.

| Level | Check | Sensitivity |
|---|---|---|
| 1. Aggregates | Row, distinct and null counts; min/max dates; sums | Low: run everywhere |
| 2. Distributions | Value frequencies after lookup translation | Low; small groups suppressed |
| 3. Record level | Person-by-person via migration keys, hashed values | High: controlled test environment only |

**Example (distribution check)**

```sql
-- R12
SELECT p.sex, COUNT(*)
FROM   per_all_people_f p
WHERE  :as_of BETWEEN p.effective_start_date AND p.effective_end_date
AND    p.person_id IN (/* in-scope population */)
GROUP  BY p.sex;

-- Fusion (BI Publisher data model)
SELECT pl.sex, COUNT(*)
FROM   per_people_legislative_f pl
WHERE  :as_of BETWEEN pl.effective_start_date AND pl.effective_end_date
AND    pl.legislation_code = 'GB'
AND    pl.person_id IN (/* same in-scope population */)
GROUP  BY pl.sex;
```

**How it runs**

1. The agent generates the query pack from approved templates: per row, per level.
2. People run the R12 queries and the Fusion queries (BI Publisher), or take the **HCM Extract CSV itself** for the Fusion side. The CSV comparison tests mapping, DBI and extract together.
3. The **comparison script runs locally** beside the outputs: it applies lookup translations, compares results, suppresses small groups (for example any value with fewer than 10 people), and writes `pass / fail / reason`.
4. Only the verdict file returns to the master sheet (`data_verified` column).

**Conditions:** same population definition and same as-of date (the conversion cutover); record-level joins use the HDL integration key map (verify the table name for the release); requires a mock conversion loaded into a test environment.

## 14. Master mapping sheet and review files

### One growing sheet

A single master sheet; each stage **adds** columns and never overwrites earlier ones. Filter by `olap_object` to see one slice.

| Group | Columns |
|---|---|
| **Identity** | `row_id`, `r12_table`, `r12_column`, `r12_meaning`, `reports_using`, `olap_object`, `role` (attribute/measure/key), `history` |
| **Stage 1** | `fusion_table`, `fusion_column`, `filter_condition`, `transformation_rule`, `s1_status`, `rule_id`, `confidence`, `rationale`, `sources`, `notes`, `open_question` |
| **Gate 1** | `review_flag` (Auto/Review), `review_action`, `reviewer_fusion_column`, `reviewer_notes`, `reviewer_name`, `review_date` |
| **Stage 2** | `dbi_name`, `user_entity`, `dbi_derived`, `dbi_alternatives`, `s2_status` |
| **Gate 2** | `g2_action`, `g2_notes`, `g2_reviewer`, `g2_date` |
| **Stage 3** | `extract_name`, `block`, `record`, `csv_file`, `csv_column`, `extract_mode` (changes-only/snapshot/event) |
| **Stage 4** | `data_verified` (pass/fail/not run), `verify_reason`, `verify_date` |
| **Tracking** | `stage_status` (e.g. `S1-review`, `S1-approved`, `S2-approved`, `S3-built`, `S4-verified`) |

### Statuses

| Status | Meaning | Owner |
|---|---|---|
| Direct | One-to-one (possibly renamed) | Technical |
| Direct (with filter) | One-to-one with a filter condition (e.g. name type) | Technical |
| Split / merge | One R12 column ↔ several Fusion columns | Technical: transformation rule |
| No DBI | Fusion column exists, no DBI | Extract team |
| No equivalent | No Fusion home | Functional team |
| Out of scope | Triage decision | BI team confirms |
| Open | Not yet resolved | Default |

### Review files (gates)

- **Gate 1 CSV:** an export of the slice's rows with the Identity, Stage 1 and Gate 1 columns. **All rows are included; reviewers work the `Review` rows** and spot-check a sample of `Auto` rows.
- **`review_action` values:** `Accept` / `Change` / `Reject` / `Needs functional input`.
- **Gate 2 CSV:** only the No DBI, multiple-DBI and derived-DBI rows, for the extract team.
- **On return, a script validates the file** before anything moves on: allowed values only, changed targets must exist in the pinned release, no `Review` row left without an action. Accepted and changed rows become **H1 rules / golden mappings**.

## 15. Risks and mitigations

| Risk | Mitigation |
|---|---|
| LLM invents table, column or DBI names | Candidate-only selection; guard G1; Gate 1 |
| Same column name, different meaning | Guard G3 (description similarity); DFF columns never name-matched (X2) |
| Custom attributes unmappable without context | DFF/KFF definitions and Fusion flexfield config are Must inputs |
| Overconfident auto-accepts | Multi-signal score; threshold set on the golden set; spot checks |
| Gates become bottlenecks at 8,000 rows | Triage; vertical slices; reviewers work only `Review` rows |
| False reconciliation failures | Strict population and as-of date alignment; report logic for the top reports |
| Quarterly Fusion updates change tables and DBIs | Re-ingest docs and the DBI dictionary each release; compare; re-run affected rows |
| History lost at switch-off | Confirm migration history scope; plan a one-off R12 historical load |
| Data exposure | LLM sees metadata only; local comparison scripts; small-group suppression; record-level checks in test only |
| Use of Oracle documentation | Governance/legal confirmation before ingestion; internal use only |

## 16. Decisions so far and open questions

### Decisions

| Topic | Decision |
|---|---|
| Scope | ~8,000 R12 columns used by current reports |
| Extract method | HCM Extracts to CSV (not BICC) |
| System access | Agent has no direct access; people run query packs and hand over files |
| Data visibility | LLM never sees data; reconciliation by scripts beside the data, pass/fail only |
| Review | CSV-based gates after Stage 1 and Stage 2 |
| Delivery | Vertical slices per fact/dimension; pilot on a small dimension |

### Open questions

| Question | Owner (suggested) |
|---|---|
| Does an HDL data migration mapping exist, and who owns it? | Data migration lead / SI |
| What is the target OLAP platform? | BI / architecture |
| Which fields need history (full, snapshot, current only)? | BI team |
| How much history is the data migration bringing into Fusion? Is a one-off R12 historical load needed? | Data migration lead + BI |
| When is the next mock conversion (needed for reconciliation)? | Programme / data migration |
| Is internal use of Oracle documentation in an AI tool approved? | Information governance / legal |
| Which dimension is the pilot slice (Job or Grade)? | Programme + BI |
