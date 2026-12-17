---
title: Knowledge Base confirmation — Informatica extractor
status: awaiting Operator confirmation
---

# Knowledge Base confirmation — Informatica extractor

Written by `./build.sh confirm-infa` (Story 1.9, FR-26), jar version 0.1.0. It compares what each sample export holds with what the Knowledge Base holds, object type by object type, explains every difference, and checks that a rerun gives byte-identical files. There is no earlier extractor to compare with, so the export itself is the reference.

Three counts are compared per object type: **raw**, a plain text count of `<TAG` start tags in the files (outside comments), made without any XML parser; **found**, the count the extractor's parser observed (`coverage.csv`); and **written** + **merged**, the rows in the Knowledge Base plus the identical repeats written once (build decision D17).

## infa-sample

Command: `java -jar build/inf2py-infa.jar extract knowledge/raw-inputs/infa` → exit code 3.

> extract infa-sample: read 2 files, skipped 1, 1451 rows, 4 not-read rows, 7 errors -> knowledge/csv/infa

| Object type | Table | Raw | Found | Written | Merged | Difference | Explanation |
|---|---|---|---|---|---|---|---|
| `ASSOCIATED_SOURCE_INSTANCE` | `instance_sources` | 8 | 8 | 8 | 0 | 0 |  |
| `ATTRIBUTE` | `attributes` | 24 | 24 | 24 | 0 | 0 |  |
| `CONFIGREFERENCE` | `config_references` | 1 | 1 | 1 | 0 | 0 |  |
| `CONNECTIONREFERENCE` | `connection_references` | 5 | 5 | 5 | 0 | 0 |  |
| `CONNECTOR` | `connectors` | 131 | 131 | 131 | 0 | 0 |  |
| `FOLDER` | `folders` | 2 | 2 | 2 | 0 | 0 |  |
| `GROUP` | `transformation_groups` | 6 | 6 | 6 | 0 | 0 |  |
| `INSTANCE` | `instances` | 39 | 39 | 39 | 0 | 0 |  |
| `MAPPING` | `mappings` | 5 | 5 | 5 | 0 | 0 |  |
| `MAPPINGVARIABLE` | `mapping_variables` | 3 | 3 | 3 | 0 | 0 |  |
| `POWERMART` | `manifest` | 2 | 2 | 2 | 0 | 0 |  |
| `RECURRING` | `recurrences` | 1 | 1 | 1 | 0 | 0 |  |
| `REPOSITORY` | `repositories` | 2 | 2 | 1 | 1 | 0 | the same object exported in more than one file, identical in every column, written once |
| `SCHEDULEINFO` | `schedules` | 2 | 2 | 2 | 0 | 0 |  |
| `SCHEDULER` | `schedulers` | 2 | 2 | 2 | 0 | 0 |  |
| `SESSION` | `sessions` | 5 | 5 | 5 | 0 | 0 |  |
| `SESSIONEXTENSION` | `session_extensions` | 5 | 5 | 5 | 0 | 0 |  |
| `SESSTRANSFORMATIONINST` | `session_instances` | 2 | 2 | 2 | 0 | 0 |  |
| `SOURCE` | `sources` | 7 | 7 | 7 | 0 | 0 |  |
| `SOURCEFIELD` | `source_fields` | 33 | 33 | 33 | 0 | 0 |  |
| `TABLEATTRIBUTE under TRANSFORMATION` | `transformation_attributes` | 69 (all parents) | 69 | 69 | 0 | 0 |  |
| `TARGET` | `targets` | 4 | 4 | 4 | 0 | 0 |  |
| `TARGETFIELD` | `target_fields` | 22 | 22 | 22 | 0 | 0 |  |
| `TARGETLOADORDER` | `target_load_orders` | 3 | 3 | 3 | 0 | 0 |  |
| `TASK` | `tasks` | 6 | 6 | 6 | 0 | 0 |  |
| `TASKINSTANCE` | `task_instances` | 11 | 11 | 11 | 0 | 0 |  |
| `TRANSFORMATION` | `transformations` | 25 | 25 | 25 | 0 | 0 |  |
| `TRANSFORMFIELD` | `ports` | 145 | 145 | 145 | 0 | 0 |  |
| `TRANSFORMFIELDATTR` | `port_attributes` | 14 | 14 | 14 | 0 | 0 |  |
| `VALUEPAIR` | `task_values` | 1 | 1 | 1 | 0 | 0 |  |
| `WORKFLOW` | `workflows` | 2 | 2 | 2 | 0 | 0 |  |
| `WORKFLOWLINK` | `workflow_links` | 9 | 9 | 9 | 0 | 0 |  |

**Errors (7).** Each is explained below: a fault in the sample export, or a place where lineage cannot be followed (D34).

| Kind | Object | Message | Why |
|---|---|---|---|
| `duplicate_identifier` | `infa-sample::port::FINANCE_DW.m_GL_TOP_ACCOUNTS.UN_GL.ACCOUNT_CODE` | 2 rows of ports have this identifier; all are written | several elements with one name where the export should have unique names; all rows are written |
| `duplicate_identifier` | `infa-sample::port::FINANCE_DW.m_GL_TOP_ACCOUNTS.UN_GL.AMOUNT` | 2 rows of ports have this identifier; all are written | several elements with one name where the export should have unique names; all rows are written |
| `duplicate_identifier` | `infa-sample::port::FINANCE_DW.m_GL_TOP_ACCOUNTS.UN_GL.CURRENCY` | 2 rows of ports have this identifier; all are written | several elements with one name where the export should have unique names; all rows are written |
| `duplicate_identifier` | `infa-sample::port::FINANCE_DW.m_GL_TOP_ACCOUNTS.UN_GL.POSTED_DATE` | 2 rows of ports have this identifier; all are written | several elements with one name where the export should have unique names; all rows are written |
| `lineage_stops` | `infa-sample::port::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.NRM_ADDRESS.EMAIL_OUT` | lineage is not followed through a normalizer transformation: its logic is not in its ports; target column infa-sample::tcol::SALES_DW.DIM_CUSTOMER.EMAIL | a transformation whose logic is not in its ports (build decision D34); to be described from its definition at step 5 |
| `lineage_stops` | `infa-sample::port::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.SP_AUDIT.CUSTOMER_ID` | lineage is not followed through a stored procedure transformation: its logic is not in its ports; target column infa-sample::tcol::SALES_DW.DIM_CUSTOMER.CUSTOMER_ID | a transformation whose logic is not in its ports (build decision D34); to be described from its definition at step 5 |
| `unresolved_reference` | `infa-sample::session::SALES_DW.s_m_FACT_INVOICE` | the mapping 'm_FACT_INVOICE' this session runs is not in folder SALES_DW of this estate | the export refers to an object it does not contain |

**Not read (4 rows in `unparsed.csv`).**

| File | Path | Type | Count | Example |
|---|---|---|---|---|
| FINANCE_DW.xml | `#comment` | comment | 1 |  Synthetic PowerCenter export (no customer data), second folder: covers Union, R… |
| FINANCE_DW.xml | `POWERMART/REPOSITORY/FOLDER#comment` | comment | 1 |  m_GL_TOP_ACCOUNTS: two SQs → Union → Expression (unconnected LKP + SETVARIABLE)… |
| SALES_DW.xml | `#comment` | comment | 1 |  Synthetic PowerCenter export written against the public repository DTD (grammar… |
| SALES_DW.xml | `POWERMART/REPOSITORY/FOLDER#comment` | comment | 6 |  reusable transformation at folder level  |

Comments and lines that are not `name=value` hold no data the export defines; they are listed so nothing is dropped silently.

**Rerun.** Extracted twice with `--timestamp 2026-11-26T00:00:00Z`: all 51 files byte-identical.

## infa-sample-2

Command: `java -jar build/inf2py-infa.jar extract knowledge/raw-inputs/infa` → exit code 3.

> extract infa-sample-2: read 9 files, skipped 0, 1630 rows, 21 not-read rows, 15 errors -> knowledge/csv/infa

| Object type | Table | Raw | Found | Written | Merged | Difference | Explanation |
|---|---|---|---|---|---|---|---|
| `ATTRIBUTE` | `attributes` | 120 | 120 | 120 | 0 | 0 |  |
| `CONFIG` | `session_configs` | 2 | 2 | 2 | 0 | 0 |  |
| `CONFIGREFERENCE` | `config_references` | 8 | 8 | 8 | 0 | 0 |  |
| `CONNECTOR` | `connectors` | 118 | 118 | 118 | 0 | 0 |  |
| `DBCONNECTION` | `db_connections` | 1 | 1 | 1 | 0 | 0 |  |
| `FOLDER` | `folders` | 8 | 8 | 7 | 1 | 0 | the same object exported in more than one file, identical in every column, written once |
| `FTPCONNECTION` | `ftp_connections` | 1 | 1 | 1 | 0 | 0 |  |
| `MAPPING` | `mappings` | 5 | 5 | 5 | 0 | 0 |  |
| `MAPPLET` | `mapplets` | 3 | 3 | 3 | 0 | 0 |  |
| `POWERMART` | `manifest` | 8 | 8 | 8 | 0 | 0 |  |
| `REPOSITORY` | `repositories` | 8 | 8 | 1 | 7 | 0 | the same object exported in more than one file, identical in every column, written once |
| `SCHEDULEINFO` | `schedules` | 2 | 2 | 2 | 0 | 0 |  |
| `SCHEDULER` | `schedulers` | 2 | 2 | 2 | 0 | 0 |  |
| `SESSION` | `sessions` | 8 | 8 | 8 | 0 | 0 |  |
| `SESSTRANSFORMATIONINST` | `session_instances` | 20 | 20 | 20 | 0 | 0 |  |
| `SOURCE` | `sources` | 7 | 7 | 7 | 0 | 0 |  |
| `SOURCEFIELD` | `source_fields` | 48 | 48 | 48 | 0 | 0 |  |
| `TABLEATTRIBUTE under TRANSFORMATION` | `transformation_attributes` | 55 (all parents) | 54 | 54 | 0 | 0 |  |
| `TABLEATTRIBUTE under TRANSFORMFIELD` | `port_table_attributes` | 55 (all parents) | 1 | 1 | 0 | 0 |  |
| `TARGET` | `targets` | 8 | 8 | 8 | 0 | 0 |  |
| `TARGETFIELD` | `target_fields` | 49 | 49 | 49 | 0 | 0 |  |
| `TARGETLOADORDER` | `target_load_orders` | 8 | 8 | 8 | 0 | 0 |  |
| `TASK` | `tasks` | 12 | 12 | 12 | 0 | 0 |  |
| `TASKINSTANCE` | `task_instances` | 21 | 21 | 21 | 0 | 0 |  |
| `TRANSFORMATION` | `transformations` | 29 | 29 | 29 | 0 | 0 |  |
| `TRANSFORMFIELD` | `ports` | 174 | 174 | 174 | 0 | 0 |  |
| `WORKFLOW` | `workflows` | 2 | 2 | 2 | 0 | 0 |  |
| `WORKFLOWLINK` | `workflow_links` | 25 | 25 | 25 | 0 | 0 |  |
| `WORKLET` | `worklets` | 1 | 1 | 1 | 0 | 0 |  |
| `prm parameter` | `parameters` | (lines) | 19 | 19 | 0 | 0 |  |

**Errors (15).** Each is explained below: a fault in the sample export, or a place where lineage cannot be followed (D34).

| Kind | Object | Message | Why |
|---|---|---|---|
| `duplicate_identifier` | `infa-sample-2::attribute::FINANCE_ETL.WF_COMPLEX_FINANCE_ETL.ASG_INIT_VARS.Assignment Expression` | 3 rows of attributes have this identifier; all are written | several elements with one name where the export should have unique names; all rows are written |
| `duplicate_identifier` | `infa-sample-2::attribute::FINANCE_ETL.WF_COMPLEX_FINANCE_ETL.ASG_INIT_VARS.Assignment Variable` | 3 rows of attributes have this identifier; all are written | several elements with one name where the export should have unique names; all rows are written |
| `duplicate_identifier` | `infa-sample-2::folder::SALES_ETL` | 3 rows of folders have this identifier; all are written | several elements with one name where the export should have unique names; all rows are written |
| `duplicate_identifier` | `infa-sample-2::transformation_attribute::ADVANCED_ETL.M_COMPLEX_MULTI_SOURCE.RTR_VALUE_TIER.Router Group` | 2 rows of transformation_attributes have this identifier; all are written | several elements with one name where the export should have unique names; all rows are written |
| `duplicate_identifier` | `infa-sample-2::transformation_attribute::ADVANCED_ETL.M_COMPLEX_MULTI_SOURCE.RTR_VALUE_TIER.Router Group Condition` | 2 rows of transformation_attributes have this identifier; all are written | several elements with one name where the export should have unique names; all rows are written |
| `no_instances` | `infa-sample-2::mapping::ADVANCED_ETL.M_COMPLEX_MULTI_SOURCE` | this mapping or mapplet has 46 connectors but no INSTANCE elements, so the instances its connectors name cannot be resolved; a PowerCenter export normally holds an INSTANCE for every source, target and transformation used | the sample's mappings have no INSTANCE elements, which a PowerCenter export always has |
| `no_instances` | `infa-sample-2::mapping::HR_ETL.M_LOAD_EMPLOYEES` | this mapping or mapplet has 4 connectors but no INSTANCE elements, so the instances its connectors name cannot be resolved; a PowerCenter export normally holds an INSTANCE for every source, target and transformation used | the sample's mappings have no INSTANCE elements, which a PowerCenter export always has |
| `no_instances` | `infa-sample-2::mapping::SALES_ETL.M_LOAD_CUSTOMERS` | this mapping or mapplet has 21 connectors but no INSTANCE elements, so the instances its connectors name cannot be resolved; a PowerCenter export normally holds an INSTANCE for every source, target and transformation used | the sample's mappings have no INSTANCE elements, which a PowerCenter export always has |
| `no_instances` | `infa-sample-2::mapping::SALES_ETL.M_LOAD_ORDERS` | this mapping or mapplet has 28 connectors but no INSTANCE elements, so the instances its connectors name cannot be resolved; a PowerCenter export normally holds an INSTANCE for every source, target and transformation used | the sample's mappings have no INSTANCE elements, which a PowerCenter export always has |
| `no_instances` | `infa-sample-2::mapping::SALES_ETL.M_UPSERT_INVENTORY` | this mapping or mapplet has 19 connectors but no INSTANCE elements, so the instances its connectors name cannot be resolved; a PowerCenter export normally holds an INSTANCE for every source, target and transformation used | the sample's mappings have no INSTANCE elements, which a PowerCenter export always has |
| `unresolved_reference` | `infa-sample-2::session::FINANCE_ETL.WF_COMPLEX_FINANCE_ETL.S_LOAD_BALANCES` | the mapping 'M_LOAD_BALANCES' this session runs is not in folder FINANCE_ETL of this estate | the export refers to an object it does not contain |
| `unresolved_reference` | `infa-sample-2::session::FINANCE_ETL.WF_COMPLEX_FINANCE_ETL.S_LOAD_FX_RATES` | the mapping 'M_LOAD_FX_RATES' this session runs is not in folder FINANCE_ETL of this estate | the export refers to an object it does not contain |
| `unresolved_reference` | `infa-sample-2::session::FINANCE_ETL.WF_COMPLEX_FINANCE_ETL.S_LOAD_TRANSACTIONS` | the mapping 'M_COMPLEX_MULTI_SOURCE' this session runs is not in folder FINANCE_ETL of this estate | the export refers to an object it does not contain |
| `unresolved_reference` | `infa-sample-2::session::FINANCE_ETL.WF_COMPLEX_FINANCE_ETL.WKL_RECONCILIATION.S_RECONCILE_TOTALS` | the mapping 'M_RECONCILE_TOTALS' this session runs is not in folder FINANCE_ETL of this estate | the export refers to an object it does not contain |
| `unresolved_reference` | `infa-sample-2::session::FINANCE_ETL.WF_COMPLEX_FINANCE_ETL.WKL_RECONCILIATION.S_VARIANCE_REPORT` | the mapping 'M_VARIANCE_REPORT' this session runs is not in folder FINANCE_ETL of this estate | the export refers to an object it does not contain |

**Not read (21 rows in `unparsed.csv`).**

| File | Path | Type | Count | Example |
|---|---|---|---|---|
| M_COMPLEX_MULTI_SOURCE.xml | `POWERMART/REPOSITORY/FOLDER#comment` | comment | 12 |  =====================================================================  |
| M_COMPLEX_MULTI_SOURCE.xml | `POWERMART/REPOSITORY/FOLDER/MAPPING#comment` | comment | 19 |  Source Qualifier: Transactions  |
| M_COMPLEX_MULTI_SOURCE.xml | `POWERMART/REPOSITORY/FOLDER/MAPPING/TRANSFORMATION#comment` | comment | 3 |  Input group  |
| M_LOAD_CUSTOMERS.xml | `POWERMART/REPOSITORY/FOLDER#comment` | comment | 6 |  ============================================================  |
| M_LOAD_CUSTOMERS.xml | `POWERMART/REPOSITORY/FOLDER/MAPPING#comment` | comment | 4 |  Source Qualifier  |
| M_LOAD_EMPLOYEES.xml | `POWERMART/REPOSITORY/FOLDER#comment` | comment | 12 |  ================================================================  |
| M_LOAD_EMPLOYEES.xml | `POWERMART/REPOSITORY/FOLDER/MAPPING#comment` | comment | 6 |  Source Qualifier  |
| M_LOAD_ORDERS.xml | `POWERMART/REPOSITORY/FOLDER#comment` | comment | 7 |  ================================================================  |
| M_LOAD_ORDERS.xml | `POWERMART/REPOSITORY/FOLDER/MAPPING#comment` | comment | 7 |  Source Qualifier with SQL Override  |
| M_UPSERT_INVENTORY.xml | `POWERMART/REPOSITORY/FOLDER#comment` | comment | 3 |  ============================================================  |
| M_UPSERT_INVENTORY.xml | `POWERMART/REPOSITORY/FOLDER/MAPPING#comment` | comment | 4 |  Source Qualifier  |
| WF_COMPLEX_FINANCE_ETL.xml | `POWERMART/REPOSITORY/FOLDER#comment` | comment | 6 |  ======================================================================  |
| WF_COMPLEX_FINANCE_ETL.xml | `POWERMART/REPOSITORY/FOLDER/WORKFLOW#comment` | comment | 23 |  =============== TASKS ===============  |
| WF_DAILY_SALES_LOAD.xml | `POWERMART/REPOSITORY/FOLDER#comment` | comment | 4 |  ============================================================  |
| WF_DAILY_SALES_LOAD.xml | `POWERMART/REPOSITORY/FOLDER/WORKFLOW#comment` | comment | 9 |  Start Task  |
| parameters/params_daily_load.prm | `[]` | comment | 1 | # ============================================================ |
| parameters/params_daily_load.prm | `[]` | comment | 1 | # ============================================================ |
| parameters/params_daily_load.prm | `[]` | comment | 1 | # Parameter File: params_daily_load.prm |
| parameters/params_daily_load.prm | `[]` | comment | 1 | # Used by: WF_DAILY_SALES_LOAD and related workflows |
| session_config.xml | `POWERMART/REPOSITORY/FOLDER#comment` | comment | 8 |  ============================================================  |
| session_config.xml | `POWERMART/REPOSITORY/FOLDER/CONFIG#comment` | comment | 9 |  Performance settings  |

Comments and lines that are not `name=value` hold no data the export defines; they are listed so nothing is dropped silently.

**Rerun.** Extracted twice with `--timestamp 2026-11-26T00:00:00Z`: all 52 files byte-identical.

## Result

Every object type's raw count equals the parser's count, and every difference between the source and the Knowledge Base is explained. Reruns are byte-identical.

## Operator confirmation

Epic 1 is not done until the Operator has read this report and confirmed it here (Story 1.9).

- Confirmed by: _(not yet confirmed)_
- Date:
- Notes:
