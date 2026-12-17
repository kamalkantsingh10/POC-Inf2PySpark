---
title: Knowledge Base confirmation — ODI extractor
status: awaiting Operator confirmation
---

# Knowledge Base confirmation — ODI extractor

Written by `./build.sh confirm-odi` (Story 2.5, FR-26), jar version 0.1.0. ODI publishes no schema for its export, so the reader was built from the exports themselves, and this report is the proof of what it covers: per object class, the count in the source and in the Knowledge Base, every difference with its explanation, every class and field not read, the errors, and a byte-identical rerun check.

Counts per class: **raw**, `<Object class=…>` occurrences counted in the raw text without an XML parser; **found**, what the reader observed; **written** + **merged**, the rows in the Knowledge Base plus the identical repeats written once (D56). For the two text classes, written means texts placed in their owners' rows (D53).

## odi-sample

Command: `java -jar build/inf2py-odi.jar extract knowledge/raw-inputs/odi` → exit code 3.

> extract odi-sample: read 27 files, skipped 1, 10051 rows, 1 not-read rows, 6 errors -> knowledge/csv/odi

| Class | Table | Raw | Found | Written | Merged | Difference | Explanation |
|---|---|---|---|---|---|---|---|
| `DwgExportSummary` | `manifest` | 27 | 27 | 27 | 0 | 0 |  |
| `SnpCol` | `odi_columns` | 389 | 389 | 389 | 0 | 0 |  |
| `SnpDeploySpec` | `odi_deploy_specs` | 17 | 17 | 17 | 0 | 0 |  |
| `SnpExecUnit` | `odi_exec_units` | 34 | 34 | 34 | 0 | 0 |  |
| `SnpExecUnitGrp` | `odi_exec_unit_groups` | 34 | 34 | 34 | 0 | 0 |  |
| `SnpFKXRef` | — | 3397 | 3397 | 3397 | 0 | 0 | read to resolve each file's internal numbers (D110); no table of its own |
| `SnpFolder` | `odi_folders` | 21 | 21 | 2 | 19 | 0 | the same object exported in more than one file, identical in every field, written once |
| `SnpKey` | `odi_keys` | 5 | 5 | 5 | 0 | 0 |  |
| `SnpKeyCol` | `odi_key_columns` | 5 | 5 | 5 | 0 | 0 |  |
| `SnpLineTrt` | `odi_tasks` | 2 | 2 | 2 | 0 | 0 |  |
| `SnpLoadPlan` | `odi_load_plans` | 1 | 1 | 1 | 0 | 0 |  |
| `SnpLpStep` | `odi_load_plan_steps` | 3 | 3 | 3 | 0 | 0 |  |
| `SnpMapAttr` | `odi_attributes` | 576 | 576 | 576 | 0 | 0 |  |
| `SnpMapComp` | `odi_components` | 66 | 66 | 66 | 0 | 0 |  |
| `SnpMapConn` | `odi_connections` | 47 | 47 | 47 | 0 | 0 |  |
| `SnpMapCp` | `odi_connector_points` | 137 | 137 | 137 | 0 | 0 |  |
| `SnpMapExpr` | `odi_expressions` | 412 | 412 | 412 | 0 | 0 |  |
| `SnpMapExprRef` | `odi_expression_refs` | 327 | 327 | 327 | 0 | 0 |  |
| `SnpMapProp` | `odi_map_properties` | 778 | 778 | 778 | 0 | 0 |  |
| `SnpMapRef` | `odi_map_references` | 910 | 910 | 910 | 0 | 0 |  |
| `SnpMapping` | `odi_mappings` | 19 | 19 | 19 | 0 | 0 |  |
| `SnpModFolder` | `odi_model_folders` | 5 | 5 | 2 | 3 | 0 | the same object exported in more than one file, identical in every field, written once |
| `SnpModel` | `odi_models` | 5 | 5 | 5 | 0 | 0 |  |
| `SnpOrigTxt` | — | 1 | 1 | 0 | 0 | 1 | not read, by decision D52 (as amended by D110); listed in `unparsed.csv` with its count |
| `SnpPackage` | `odi_packages` | 1 | 1 | 1 | 0 | 0 |  |
| `SnpPhyExpr` | `odi_physical_expressions` | 294 | 294 | 294 | 0 | 0 |  |
| `SnpPhyNode` | `odi_physical_nodes` | 86 | 86 | 86 | 0 | 0 |  |
| `SnpProject` | `odi_projects` | 21 | 21 | 1 | 20 | 0 | the same object exported in more than one file, identical in every field, written once |
| `SnpReferencedObject` | `odi_referenced_objects` | 14 | 14 | 11 | 3 | 0 | the same object exported in more than one file, identical in every field, written once |
| `SnpScenFolder` | `odi_scenario_folders` | 1 | 1 | 1 | 0 | 0 |  |
| `SnpSubModel` | `odi_submodels` | 5 | 5 | 5 | 0 | 0 |  |
| `SnpTable` | `odi_datastores` | 28 | 28 | 28 | 0 | 0 |  |
| `SnpTrt` | `odi_knowledge_modules`, `odi_procedures` | 1 | 1 | 1 | 0 | 0 |  |
| `SnpTxtHeader` | (owners' text columns) | 2 | 2 | 2 | 0 | 0 |  |

**Fields not read:** none.

**Errors (6).**

| Kind | Object | Message |
|---|---|---|
| `lineage_break` | `odi-sample::odi_expression_ref::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_KEY.1.R0` | the sequence :JUMP.ACCOUNT_KEY the expression uses is not in this estate; its definition is needed; target column odi-sample::tcol::EDW.ACCOUNT_D.ACCOUNT_KEY |
| `lineage_break` | `odi-sample::odi_expression_ref::JUMP.EDW Loads.Load BROKER_D.BROKER_D.OUTPUT1.BROKER_KEY.1.R0` | the sequence BROKER_KEY.NEXTVAL the expression uses is not in this estate; its definition is needed; target column odi-sample::tcol::EDW.BROKER_D.BROKER_KEY |
| `lineage_break` | `odi-sample::odi_expression_ref::JUMP.EDW Loads.Load COMPANY_D.COMPANY_D.OUTPUT1.COMPANY_KEY.1.R0` | the sequence JUMP.CUSTOMER_KEY.NEXTVAL the expression uses is not in this estate; its definition is needed; target column odi-sample::tcol::EDW.COMPANY_D.COMPANY_KEY |
| `lineage_break` | `odi-sample::odi_expression_ref::JUMP.EDW Loads.Load CUSTOMER_D.CUSTOMER_D.OUTPUT1.CUSTOMER_KEY.1.R0` | the sequence JUMP.CUSTOMER_KEY.NEXTVAL the expression uses is not in this estate; its definition is needed; target column odi-sample::tcol::EDW.CUSTOMER_D.CUSTOMER_KEY |
| `lineage_break` | `odi-sample::odi_expression_ref::JUMP.EDW Loads.Load SECURITY_D.SECURITY_D.OUTPUT1.SECURITY_KEY.1.R0` | the sequence JUMP.SECURITY_KEY.NEXTVAL the expression uses is not in this estate; its definition is needed; target column odi-sample::tcol::EDW.SECURITY_D.SECURITY_KEY |
| `unresolved_reference` | `odi-sample::odi_load_plan_step::_global.Test Load Plan.root_step.Serial.TEST_PACKAGE` | the scenario 'TEST_PACKAGE' version '001' this load plan step runs is not in this estate; export the scenario, or the project holding the mapping or package it was generated from |

Each is a sequence an expression uses that the export does not hold: its definition is needed at step 5.

**Rerun.** Extracted twice with `--timestamp 2026-11-26T00:00:00Z`: all 71 files byte-identical.

## checkmate-odi (wider test corpus, `~/etl-corpus/`, no licence: counts and class names only)

Command: `java -jar build/inf2py-odi.jar extract ~/etl-corpus/checkmate-odi` → exit code 3.

> extract checkmate-odi: read 197 files, skipped 78, 41816 rows, 38 not-read rows, 3899 errors -> knowledge/csv/checkmate-odi

| Class | Table | Raw | Found | Written | Merged | Difference | Explanation |
|---|---|---|---|---|---|---|---|
| `DwgExportSummary` | `manifest` | 194 | 194 | 194 | 0 | 0 |  |
| `SnpAction` | `odi_actions` | 66 | 66 | 66 | 0 | 0 |  |
| `SnpCol` | `odi_columns` | 772 | 772 | 772 | 0 | 0 |  |
| `SnpConnect` | `odi_data_servers` | 9 | 9 | 9 | 0 | 0 |  |
| `SnpContext` | `odi_contexts` | 6 | 6 | 6 | 0 | 0 |  |
| `SnpConvDt` | — | 43334 | 43334 | 0 | 0 | 43334 | not read, by decision D52 (as amended by D110); listed in `unparsed.csv` with its count |
| `SnpDeploySpec` | `odi_deploy_specs` | 34 | 34 | 34 | 0 | 0 |  |
| `SnpDt` | `odi_datatypes` | 1081 | 1081 | 1081 | 0 | 0 |  |
| `SnpExecUnit` | `odi_exec_units` | 68 | 68 | 68 | 0 | 0 |  |
| `SnpExecUnitGrp` | `odi_exec_unit_groups` | 68 | 68 | 68 | 0 | 0 |  |
| `SnpFKXRef` | — | 10429 | 10429 | 10429 | 0 | 0 | read to resolve each file's internal numbers (D110); no table of its own |
| `SnpFolder` | `odi_folders` | 4 | 4 | 4 | 0 | 0 |  |
| `SnpGrpAction` | `odi_action_groups` | 22 | 22 | 22 | 0 | 0 |  |
| `SnpIndexType` | `odi_index_types` | 88 | 88 | 88 | 0 | 0 |  |
| `SnpKey` | `odi_keys` | 10 | 10 | 10 | 0 | 0 |  |
| `SnpKeyCol` | `odi_key_columns` | 10 | 10 | 10 | 0 | 0 |  |
| `SnpKmTemplate` | `odi_km_templates` | 196 | 196 | 196 | 0 | 0 |  |
| `SnpKmTemplateJoin` | `odi_km_template_uses` | 1180 | 1180 | 1180 | 0 | 0 |  |
| `SnpLineAction` | `odi_action_lines` | 86 | 86 | 86 | 0 | 0 |  |
| `SnpLineTrt` | `odi_tasks` | 619 | 619 | 619 | 0 | 0 |  |
| `SnpLineTrtUe` | `odi_task_options` | 438 | 438 | 438 | 0 | 0 |  |
| `SnpLoadPlan` | `odi_load_plans` | 1 | 1 | 1 | 0 | 0 |  |
| `SnpLocRep` | `odi_repositories` | 1 | 1 | 1 | 0 | 0 |  |
| `SnpLpStep` | `odi_load_plan_steps` | 5 | 5 | 5 | 0 | 0 |  |
| `SnpLschema` | `odi_logical_schemas` | 11 | 11 | 11 | 0 | 0 |  |
| `SnpMapAttr` | `odi_attributes` | 1165 | 1165 | 1165 | 0 | 0 |  |
| `SnpMapComp` | `odi_components` | 137 | 137 | 137 | 0 | 0 |  |
| `SnpMapConn` | `odi_connections` | 97 | 97 | 97 | 0 | 0 |  |
| `SnpMapCp` | `odi_connector_points` | 282 | 282 | 282 | 0 | 0 |  |
| `SnpMapExpr` | `odi_expressions` | 839 | 839 | 839 | 0 | 0 |  |
| `SnpMapExprRef` | `odi_expression_refs` | 657 | 657 | 657 | 0 | 0 |  |
| `SnpMapProp` | `odi_map_properties` | 1857 | 1857 | 1857 | 0 | 0 |  |
| `SnpMapRef` | `odi_map_references` | 1932 | 1932 | 1932 | 0 | 0 |  |
| `SnpMapping` | `odi_mappings` | 40 | 40 | 40 | 0 | 0 |  |
| `SnpModFolder` | `odi_model_folders` | 2 | 2 | 2 | 0 | 0 |  |
| `SnpModel` | `odi_models` | 8 | 8 | 8 | 0 | 0 |  |
| `SnpMtxt` | (owners' text columns) | 392 | 392 | 388 | 4 | 0 | the same object exported in more than one file, identical in every field, written once |
| `SnpOrigTxt` | — | 57 | 57 | 0 | 0 | 57 | not read, by decision D52 (as amended by D110); listed in `unparsed.csv` with its count |
| `SnpPackage` | `odi_packages` | 6 | 6 | 6 | 0 | 0 |  |
| `SnpPhyExpr` | `odi_physical_expressions` | 612 | 612 | 612 | 0 | 0 |  |
| `SnpPhyNode` | `odi_physical_nodes` | 170 | 170 | 170 | 0 | 0 |  |
| `SnpProject` | `odi_projects` | 5 | 5 | 3 | 2 | 0 | the same object exported in more than one file, identical in every field, written once |
| `SnpPschema` | `odi_physical_schemas` | 10 | 10 | 10 | 0 | 0 |  |
| `SnpPschemaCont` | `odi_context_schemas` | 28 | 28 | 28 | 0 | 0 |  |
| `SnpReferencedObject` | `odi_referenced_objects` | 3860 | 3860 | 528 | 3332 | 0 | the same object exported in more than one file, identical in every field, written once |
| `SnpScen` | `odi_scenarios` | 23 | 23 | 23 | 0 | 0 |  |
| `SnpScenFolder` | `odi_scenario_folders` | 3 | 3 | 3 | 0 | 0 |  |
| `SnpScenStep` | `odi_scenario_steps` | 87 | 87 | 87 | 0 | 0 |  |
| `SnpScenTask` | `odi_scenario_tasks` | 1123 | 1123 | 1123 | 0 | 0 |  |
| `SnpSeqScen` | `odi_scenario_sequences` | 14 | 14 | 14 | 0 | 0 |  |
| `SnpSequence` | `odi_sequences` | 11 | 11 | 11 | 0 | 0 |  |
| `SnpStep` | `odi_package_steps` | 36 | 36 | 36 | 0 | 0 |  |
| `SnpSubModel` | `odi_submodels` | 8 | 8 | 8 | 0 | 0 |  |
| `SnpTable` | `odi_datastores` | 54 | 54 | 54 | 0 | 0 |  |
| `SnpTechno` | `odi_technologies` | 79 | 79 | 79 | 0 | 0 |  |
| `SnpTemplateJoin` | `odi_template_references` | 276 | 276 | 276 | 0 | 0 |  |
| `SnpTrt` | `odi_knowledge_modules`, `odi_procedures` | 176 | 176 | 176 | 0 | 0 |  |
| `SnpTxtHeader` | (owners' text columns) | 1259 | 1259 | 1259 | 0 | 0 |  |
| `SnpUfunc` | `odi_user_functions` | 17 | 17 | 17 | 0 | 0 |  |
| `SnpUfuncImpl` | `odi_function_impls` | 35 | 35 | 35 | 0 | 0 |  |
| `SnpUfuncTechno` | `odi_function_technologies` | 157 | 157 | 157 | 0 | 0 |  |
| `SnpUserExit` | `odi_options` | 450 | 450 | 450 | 0 | 0 |  |
| `SnpUserExitGroup` | `odi_option_groups` | 42 | 42 | 42 | 0 | 0 |  |
| `SnpVar` | `odi_variables` | 20 | 20 | 20 | 0 | 0 |  |

**Fields not read:** none.

**Errors (3899).** By kind and table:

- `duplicate_identifier in odi_attributes`: 576
- `duplicate_identifier in odi_columns`: 386
- `duplicate_identifier in odi_components`: 66
- `duplicate_identifier in odi_connections`: 47
- `duplicate_identifier in odi_connector_points`: 137
- `duplicate_identifier in odi_context_schemas`: 12
- `duplicate_identifier in odi_contexts`: 1
- `duplicate_identifier in odi_data_servers`: 3
- `duplicate_identifier in odi_datastores`: 27
- `duplicate_identifier in odi_datatypes`: 64
- `duplicate_identifier in odi_deploy_specs`: 17
- `duplicate_identifier in odi_exec_unit_groups`: 34
- `duplicate_identifier in odi_exec_units`: 34
- `duplicate_identifier in odi_folders`: 2
- `duplicate_identifier in odi_function_impls`: 4
- `duplicate_identifier in odi_function_technologies`: 65
- `duplicate_identifier in odi_key_columns`: 5
- `duplicate_identifier in odi_keys`: 5
- `duplicate_identifier in odi_km_template_uses`: 2
- `duplicate_identifier in odi_km_templates`: 11
- `duplicate_identifier in odi_knowledge_modules`: 4
- `duplicate_identifier in odi_logical_schemas`: 4
- `duplicate_identifier in odi_map_properties`: 922
- `duplicate_identifier in odi_mappings`: 19
- `duplicate_identifier in odi_model_folders`: 1
- `duplicate_identifier in odi_models`: 4
- `duplicate_identifier in odi_options`: 42
- `duplicate_identifier in odi_package_steps`: 18
- `duplicate_identifier in odi_packages`: 3
- `duplicate_identifier in odi_physical_nodes`: 85
- `duplicate_identifier in odi_physical_schemas`: 4
- `duplicate_identifier in odi_procedures`: 1
- `duplicate_identifier in odi_projects`: 1
- `duplicate_identifier in odi_referenced_objects`: 1
- `duplicate_identifier in odi_scenario_folders`: 1
- `duplicate_identifier in odi_scenario_steps`: 19
- `duplicate_identifier in odi_scenario_tasks`: 253
- `duplicate_identifier in odi_scenarios`: 4
- `duplicate_identifier in odi_sequences`: 5
- `duplicate_identifier in odi_submodels`: 4
- `duplicate_identifier in odi_task_options`: 120
- `duplicate_identifier in odi_tasks`: 68
- `duplicate_identifier in odi_user_functions`: 4
- `duplicate_identifier in odi_variables`: 5
- `duplicate_identifier in source_columns`: 386
- `duplicate_identifier in target_columns`: 386
- `unresolved_reference in SnpAction #1`: 17
- `unresolved_reference in SnpMapRef #133`: 1
- `unresolved_reference in SnpMapRef #134`: 1
- `unresolved_reference in SnpMapRef #135`: 1
- `unresolved_reference in SnpMapRef #136`: 1
- `unresolved_reference in SnpMapRef #137`: 1
- `unresolved_reference in SnpMapRef #138`: 1
- `unresolved_reference in SnpMapRef #141`: 1
- `unresolved_reference in SnpMapRef #143`: 1
- `unresolved_reference in SnpMapRef #144`: 1
- `unresolved_reference in SnpMapRef #145`: 1
- `unresolved_reference in SnpMapRef #243`: 1
- `unresolved_reference in SnpMapRef #244`: 1
- `unresolved_reference in SnpMapRef #245`: 1
- `unresolved_reference in SnpMapRef #246`: 1
- `unresolved_reference in SnpMapRef #247`: 1
- `unresolved_reference in SnpMapRef #248`: 1
- `unresolved_reference in SnpMapRef #249`: 1
- `unresolved_reference in SnpMapRef #250`: 1
- `unresolved_reference in SnpMapRef #253`: 1
- `unresolved_reference in SnpMapRef #255`: 1

The corpus holds the same objects exported more than once from different repositories or at different times: duplicates differ in audit fields (`last_date`, `int_version`) or internal numbers, so they are reported, not merged. The unresolved references are topology Actions exported without their action group (open point O13).

**Rerun.** Extracted twice with `--timestamp 2026-11-26T00:00:00Z`: all 71 files byte-identical.

## Result

Every class's raw count equals the reader's, and every difference is explained. Reruns are byte-identical.

## Operator confirmation

Epic 2 is not done until the Operator has read this report and confirmed it here (Story 2.5).

- Confirmed by: _(not yet confirmed)_
- Date:
- Notes:
