---
title: Addendum — PRD phase 1
created: 2026-11-26
---

# Addendum — detail for the architecture

## A. Test corpus

The licensed samples are in the repository, one estate per folder: `knowledge/estates/infa/`, `knowledge/estates/infa/` and `knowledge/estates/odi/` (see `knowledge/estates/README.md` for source, commit and licence of each). The unlicensed ones stay outside the repository in `~/etl-corpus/`, for wider tests only.

| Repository | Commit | Licence | Use |
|---|---|---|---|
| RedPillAnalytics/checkmate-examples | `17444f9bfa3848e8d651155ff09dc8bf265f644b` | Apache-2.0 | **ODI estate.** ODI 12.2.1 Smart Export (`<SunopsisExport>`, `RepositoryVersion="05.02.02.07"`). An EDW star schema: 17 mappings (dimensions such as `DATE_D`, `CUSTOMER_D`, `ACCOUNT_D`, `BROKER_D`; facts `TRADE_F`, `ACCOUNT_ACTIVITY_F`; staging loads such as `MAP_Load_HR`), 2 reusable mappings, 1 package, 1 load plan, 5 models. Exported without cipher text |
| RedPillAnalytics/checkmate-odi | `08bdfcb8708d1d7b51de29e3b57246f4df07e99a` | none stated | Wider ODI coverage for the not-read list: 79 technologies, 17 MAP, 17 ACT, 15 VAR, 15 SCEN, 13 UFN, 6 SEQ, 6 CONN, 4 REUMAP, 4 MOD, 4 CONT, 3 PACK. Test only; not redistributed |
| codep-ai/informatica-to-dbt | `10c1da811b099a110e4c7dcda352d49149c61bfa` | Apache-2.0 | **Informatica estate.** `sample_exports/SALES_DW.xml` (`wf_NIGHTLY_SALES`) and `FINANCE_DW.xml` (`wf_FINANCE_MONTHLY`): synthetic but complete POWERMART exports with workflows and sessions, 6 mappings |
| cyphou/InformaticaToFabric | `c8a5fd6906e0a3127f4e741c09b11b0b5d11a2ad` | MIT per its README (no LICENSE file) | More PowerCenter: 6 workflows, 19 mappings, `.prm` parameter files, edge cases |
| Barry2904/Informatica | `a5dc89d46d62f2aca31cadb940716d150beabaff` | none | 32 workflows, real PowerCenter 10.x exports. **Also holds personal documents.** Use only the XML, test only, never copied into the repository |

Phase-1 groups on public data (confirmed by Kamal, 2026-11-26): Informatica: `wf_NIGHTLY_SALES`; ODI: one dimension of checkmate-examples, with the load plan that runs it.

**No public sample reads R12 HR tables.** Step 4 therefore needs a hand-made fixture, marked as test data. Section D sets out what it holds.

## B. Notes for the jar

- **Informatica reader** (FR-1): the export follows `powrmart.dtd`, which changes by release; record `REPOSITORY_VERSION` in the manifest.
- **ODI reader** (FR-2): the export is a generic `Object class=… / Field name=… type=…` serialisation of the SNP_* repository tables. A reader keyed by class name, with every unseen class and field going to the not-read list, fits the format.
- **Candidate ranking without libraries** (FR-16): token overlap on names and descriptions, plus data-type compatibility, computed in Java. Replaces the vector search of the HCM note.
- **Export commands** for both tools are in the migration plan, section 5.

## C. Comparison with common practice (web research, 2026-11-26)

Sources are mostly vendor-authored; forum sources are unverified.

- **Common shape:** assess → convert → validate/reconcile → operationalise (Databricks Lakebridge: Analyzer, transpilers, Reconciler; Impetus LeapLogic; Informatica PC2CDI). Assessment is estate-wide, with complexity scores used to plan waves (croz.net Lakebridge write-up; Microsoft Synapse migration guides).
- **Like-for-like first, optimise later:** advised by Informatica and Microsoft. Dissent: Datafold (row-by-row logic copied line for line performs poorly on Spark).
- **AI "in the loop, not in charge",** with sensitive data kept out of AI tools (Microsoft Fabric migration best practices).
- **Microsoft's non-functional list:** scheduling and triggers, monitoring and alerting, SLAs, managed identity and secret rotation, central parameters (Fabric Variable Libraries), side-by-side validation, rollback, rerun and performance validation before cutover.
- **Reconciliation levels:** schema, row hash, column-level mismatches on join keys (Lakebridge Reconciler). "Row counts tell you almost nothing" (Datafold).
- **Known conversion pain points:** lookups, Sequence Generators, Java/Custom transformations, Update Strategy, Oracle-specific SQL, hard-coded paths and parameters, UNION vs UNION ALL (croz.net). ODI: custom knowledge modules and load plans must be inventoried and reverse-engineered separately (unofficial).
- **Dead code:** compare the repository with run history; mappings not run in 6 months flagged (Datafold; its 40–60% inactive figure is unverified).
- **R12 → Fusion:** no 1:1 table mapping; practitioners map at business-object level because Fusion views are pre-joined and grain changes (Oracle forum). Oracle's BICC mapping changes each release. Incremental BICC extracts use prune time plus primary-key extracts to detect deletes. HCM Extracts vs BICC for warehouse feeds is unsettled.

**Gaps against our plan, as found:** estate-wide complexity and wave planning; dead-code pruning from run history; orchestration migration (dependencies, restart, SLAs); incremental loads and watermarks (`$$LastRunDate`, ODI journalising, BICC prune time and deletes); a standard for parameter files and environment config; surrogate key, sequence and SCD/MERGE strategy; parallel run with exit criteria and performance targets; cutover and rollback, including R12 history; operational design (logging, reject rows, alerting, idempotent reruns); security (managed identity, Key Vault, PII); tracking Fusion release changes; a named optimisation phase after like-for-like; column-level (not pass/fail-only) reconciliation; grain changes in the HCM mapping.

## D. Public material for the HCM step (web research, 2026-11-26)

| Side | Source | State | Use for the fixture |
|---|---|---|---|
| R12 columns | eTRM | **Not public**: redirects to My Oracle Support (doc 2736939.1) | None |
| R12 columns | EBS 12.1/12.2 HRMS guides (docs.oracle.com/cd/E18727-01, /cd/E26401_01) | Public; flexfields, EITs, DBI names, not full column lists | Background only |
| Fusion columns | Tables and Views for HCM, docs.oracle.com/en/cloud/saas/human-resources/oedmh/ ("FA Latest", July 2026) | **Public, static HTML**, one page per table: name, data type, length, not-null, comments, flexfield mapping, primary key. Discover pages through `oedmh/toc.htm` (page ids change between publications); skip audit tables ending in `_`; no PDF or ZIP; release-specific paths now redirect | The Fusion candidate pool. Internal use only, not redistributed; open question 3 (governance) applies |
| Fusion model | FDI Fusion HCM Analytics tables ZIP (26R1, 2.2 MB, 1,025 HTML files) | Public | Secondary: warehouse tables, not source tables |
| R12 → Fusion | Coexistence for HCM guide (11.1.x, 2013); HDL tutorials and guide | Public; process and keys only, **no column map** | None for rules |
| DBI dictionary | FF_DATABASE_ITEMS_B, FF_USER_ENTITIES_B, FF_DBI_USAGES pages in oedmh; HCM Extracts guide | Public structure, no extract XML | After phase 1 |
| Informatica on EBS HR | Oracle BI Applications 7.9.6 SDE_ORA mappings | **Not public** (licensed media only) | None |

**So the step-4 fixture is:** the R12 side written by hand (a few dozen well-known columns of `PER_JOBS`, `PER_GRADES` and their flexfield columns, plus a small Informatica mapping that reads them, all marked as test data); the Fusion side taken from the public Tables and Views pages for the matching tables (`PER_JOBS_F`, `PER_JOBS_F_TL`, `PER_GRADES_F`, `PER_GRADES_F_TL`); and the golden mappings and rules written by hand from the note's seed catalogue. Do not use unofficial mirrors (for example oracle-tables.pages.dev).
