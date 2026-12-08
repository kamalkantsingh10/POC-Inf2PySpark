Status: draft, not reviewed

# As-is: group account-d

*TEST RUN (Story 5.5): drafted by the build from the step-5 slice, standing in for Winston. Each object of the group is listed with its citation; logic is quoted exactly as extracted. The summaries are written from these rows.*

## odi_mapping Load ACCOUNT_D (part 1 of 2)

**Summary.** `Load ACCOUNT_D` [kb:odi-sample::odi_mapping::JUMP.EDW Loads.Load ACCOUNT_D] takes the accounts of the reusable mapping `Extract ACCOUNTS` (its component `EXTRACT_ACCOUNTS` [kb:odi-sample::odi_component::JUMP.EDW Loads.Load ACCOUNT_D.EXTRACT_ACCOUNTS]), keeps those with `EXTRACT_ACCOUNTS.ACCOUNT_STATUS in ('New Customer','New Account')` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.FILTER.FILTER_CONDITION.1], and writes `ACCOUNT_D` [kb:odi-sample::odi_component::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D]. `ACCOUNT_KEY` comes from the sequence `:JUMP.ACCOUNT_KEY`, which the export does not hold [answer:groups#Q1]; `BATCH_ID`, `EXPIRATION_DATE` and `IS_CURRENT` come from the user functions `GET_BATCH_ID()`, `GET_EXPIRATION_DATE()` and `GET_CURRENT_IND()`, which the export does not hold either; they return the run's id, `9999-12-31` and `Y` [answer:as-is#Q1]. Flagged for the design: the three functions and the sequence.

**How it loads.** The physical design names the knowledge modules `IKM Oracle Insert` [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.5] and `LKM SQL to Oracle (Built-In)` [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.3]; the export holds their names and the options the mapping sets, not their code. `ACCOUNT_D` is created when it does not exist (`CREATE_TARGET_TABLE` `true` [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.KM_PROCEDURE_OPTIONS.CREATE_TARGET_TABLE]), emptied (`TRUNCATE_TARGET_TABLE` `true` [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.KM_PROCEDURE_OPTIONS.TRUNCATE_TARGET_TABLE]), and every row inserted: see the handout's Targets table and finding F1.

**Operational behaviour, item by item.** Incremental loads: none in the mapping; no filter on a date or a variable, no journalising. Surrogate keys and sequences: `ACCOUNT_KEY` from `:JUMP.ACCOUNT_KEY` [answer:groups#Q1]. Slowly changing dimensions: `EFFECTIVE_DATE`, `EXPIRATION_DATE` and `IS_CURRENT` suggest a history-keeping dimension, but the table is emptied on every run and the functions return constants: no history is kept (handout finding F2). Logging, rejects and alerting: none in the mapping. Safe reruns: a rerun reloads the table in full, and gives each account a new `ACCOUNT_KEY` (handout finding F1). Orchestration: no package or load plan of the export runs this mapping (decision D74).

### Objects, attributes and logic

- odi_mapping **Load ACCOUNT_D** [kb:odi-sample::odi_mapping::JUMP.EDW Loads.Load ACCOUNT_D]: is_reusable N
  - odi_component **ACCOUNT_D** [kb:odi-sample::odi_component::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D]: is_cardinal 0; is_derived_name 1; is_hidden 0; sort_pos 0; type_name DATASTORE
    - odi_connector_point **INPUT1** [kb:odi-sample::odi_connector_point::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.INPUT1]: cardinality M; cp_order 1; direction I
    - odi_connector_point **OUTPUT1** [kb:odi-sample::odi_connector_point::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1]: cardinality M; cp_order 1; direction O
      - odi_attribute **ACCOUNT_DESC** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_DESC]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 0; length 50; sort_pos 4
        - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_DESC.1]: exec_on_hint N; is_parsed 1; parsed_txt `@{R0}`; text_hash `1244730663`; text_only `0`; txt `EXTRACT_ACCOUNTS.ACCOUNT_NAME`
          - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_DESC.1.R0]: is_valid 0; ref_key R0; ref_text `EXTRACT_ACCOUNTS.ACCOUNT_NAME`
        - odi_map_property **CHECK_NOT_NULL_INDICATOR** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_DESC.CHECK_NOT_NULL_INDICATOR]: is_hidden 0; prop_order -1; prop_type B; prop_value `false`
      - odi_attribute **ACCOUNT_ID** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_ID]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 1; sort_pos 2
        - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_ID.1]: exec_on_hint N; is_parsed 1; parsed_txt `@{R0}`; text_hash `-892558665`; text_only `0`; txt `EXTRACT_ACCOUNTS.ACCOUNT_ID`
          - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_ID.1.R0]: is_valid 0; ref_key R0; ref_text `EXTRACT_ACCOUNTS.ACCOUNT_ID`
        - odi_map_property **CHECK_NOT_NULL_INDICATOR** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_ID.CHECK_NOT_NULL_INDICATOR]: is_hidden 0; prop_order -1; prop_type B; prop_value `true`
      - odi_attribute **ACCOUNT_KEY** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_KEY]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 1; sort_pos 1
        - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_KEY.1]: exec_on_hint N; is_parsed 1; parsed_txt `:{R0}_NEXTVAL`; text_hash `-1019026826`; text_only `0`; txt `:JUMP.ACCOUNT_KEY_NEXTVAL`
          - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_KEY.1.R0]: is_valid 0; ref_key R0; ref_text `:JUMP.ACCOUNT_KEY`
        - odi_map_property **CHECK_NOT_NULL_INDICATOR** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_KEY.CHECK_NOT_NULL_INDICATOR]: is_hidden 0; prop_order -1; prop_type B; prop_value `true`
        - odi_map_property **KEY_INDICATOR** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_KEY.KEY_INDICATOR]: is_hidden 0; prop_order -1; prop_type B; prop_value `true`
      - odi_attribute **BATCH_ID** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.BATCH_ID]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 0; sort_pos 9
        - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.BATCH_ID.1]: exec_on_hint N; is_parsed 1; parsed_txt `@{R0}()`; text_hash `-1012289014`; text_only `0`; txt `GET_BATCH_ID()`
          - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.BATCH_ID.1.R0]: is_valid 0; ref_key R0; ref_text `GET_BATCH_ID`
        - odi_map_property **CHECK_NOT_NULL_INDICATOR** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.BATCH_ID.CHECK_NOT_NULL_INDICATOR]: is_hidden 0; prop_order -1; prop_type B; prop_value `false`
      - odi_attribute **EFFECTIVE_DATE** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.EFFECTIVE_DATE]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 0; sort_pos 7
        - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.EFFECTIVE_DATE.1]: exec_on_hint N; is_parsed 1; parsed_txt `@{R0}`; text_hash `56900030`; text_only `0`; txt `EXTRACT_ACCOUNTS.ACTION_TS`
          - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.EFFECTIVE_DATE.1.R0]: is_valid 0; ref_key R0; ref_text `EXTRACT_ACCOUNTS.ACTION_TS`
        - odi_map_property **CHECK_NOT_NULL_INDICATOR** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.EFFECTIVE_DATE.CHECK_NOT_NULL_INDICATOR]: is_hidden 0; prop_order -1; prop_type B; prop_value `false`
      - odi_attribute **EXPIRATION_DATE** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.EXPIRATION_DATE]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 0; sort_pos 8
        - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.EXPIRATION_DATE.1]: exec_on_hint N; is_parsed 1; parsed_txt `@{R0}()`; text_hash `2127579126`; text_only `0`; txt `GET_EXPIRATION_DATE()`
          - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.EXPIRATION_DATE.1.R0]: is_valid 0; ref_key R0; ref_text `GET_EXPIRATION_DATE`
        - odi_map_property **CHECK_NOT_NULL_INDICATOR** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.EXPIRATION_DATE.CHECK_NOT_NULL_INDICATOR]: is_hidden 0; prop_order -1; prop_type B; prop_value `false`
      - odi_attribute **IS_CURRENT** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.IS_CURRENT]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 0; length 1; sort_pos 6
        - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.IS_CURRENT.1]: exec_on_hint N; is_parsed 1; parsed_txt `@{R0}()`; text_hash `44482897`; text_only `0`; txt `GET_CURRENT_IND()`
          - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.IS_CURRENT.1.R0]: is_valid 0; ref_key R0; ref_text `GET_CURRENT_IND`
        - odi_map_property **CHECK_NOT_NULL_INDICATOR** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.IS_CURRENT.CHECK_NOT_NULL_INDICATOR]: is_hidden 0; prop_order -1; prop_type B; prop_value `false`
      - odi_attribute **STATUS** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.STATUS]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 0; length 20; sort_pos 3
        - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.STATUS.1]: exec_on_hint N; is_parsed 1; parsed_txt 

```
CASE
WHEN @{R0} like 'New%'
THEN 'Active'
ELSE 'Inactive'
END
```
; text_hash `-632442558`; text_only `0`; txt 

```
CASE
WHEN EXTRACT_ACCOUNTS.CURRENT_ACCOUNT_STATUS like 'New%'
THEN 'Active'
ELSE 'Inactive'
END
```

          - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.STATUS.1.R0]: is_valid 0; ref_key R0; ref_text `EXTRACT_ACCOUNTS.CURRENT_ACCOUNT_STATUS`
        - odi_map_property **CHECK_NOT_NULL_INDICATOR** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.STATUS.CHECK_NOT_NULL_INDICATOR]: is_hidden 0; prop_order -1; prop_type B; prop_value `false`
      - odi_attribute **TAX_STATUS** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.TAX_STATUS]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 0; sort_pos 5
        - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.TAX_STATUS.1]: exec_on_hint N; is_parsed 1; parsed_txt `@{R0}`; text_hash `898152642`; text_only `0`; txt `EXTRACT_ACCOUNTS.ACCOUNT_TAX_STATUS`
          - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.TAX_STATUS.1.R0]: is_valid 0; ref_key R0; ref_text `EXTRACT_ACCOUNTS.ACCOUNT_TAX_STATUS`
        - odi_map_property **CHECK_NOT_NULL_INDICATOR** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.TAX_STATUS.CHECK_NOT_NULL_INDICATOR]: is_hidden 0; prop_order -1; prop_type B; prop_value `false`
    - odi_map_property **UPDATE_KEY** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.UPDATE_KEY]: is_hidden 0; prop_order -1; prop_type R
  - odi_component **EXTRACT_ACCOUNTS** [kb:odi-sample::odi_component::JUMP.EDW Loads.Load ACCOUNT_D.EXTRACT_ACCOUNTS]: is_cardinal 0; is_derived_name 0; is_hidden 0; sort_pos 1; type_name REUSABLEMAPPING
    - odi_connector_point **OUTPUTSIGNATURE** [kb:odi-sample::odi_connector_point::JUMP.EDW Loads.Load ACCOUNT_D.EXTRACT_ACCOUNTS.OUTPUTSIGNATURE]: cardinality M; cp_order 1; direction O
      - odi_attribute **ACCOUNT_ID** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Load ACCOUNT_D.EXTRACT_ACCOUNTS.OUTPUTSIGNATURE.ACCOUNT_ID]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 1; length 11; sort_pos 4
      - odi_attribute **ACCOUNT_NAME** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Load ACCOUNT_D.EXTRACT_ACCOUNTS.OUTPUTSIGNATURE.ACCOUNT_NAME]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 1; length 50; sort_pos 3
      - odi_attribute **ACCOUNT_STATUS** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Load ACCOUNT_D.EXTRACT_ACCOUNTS.OUTPUTSIGNATURE.ACCOUNT_STATUS]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 1; length 20; sort_pos 6
      - odi_attribute **ACCOUNT_TAX_STATUS** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Load ACCOUNT_D.EXTRACT_ACCOUNTS.OUTPUTSIGNATURE.ACCOUNT_TAX_STATUS]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 1; length 1; sort_pos 5
      - odi_attribute **ACTION_TS** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Load ACCOUNT_D.EXTRACT_ACCOUNTS.OUTPUTSIGNATURE.ACTION_TS]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 1; sort_pos 1
      - odi_attribute **CURRENT_ACCOUNT_STATUS** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Load ACCOUNT_D.EXTRACT_ACCOUNTS.OUTPUTSIGNATURE.CURRENT_ACCOUNT_STATUS]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 1; length 20; sort_pos 0
    - odi_map_property **SUBSELECT_ENABLED** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.EXTRACT_ACCOUNTS.SUBSELECT_ENABLED]: is_hidden 0; prop_order -1; prop_type B; prop_value `true`
  - odi_component **FILTER** [kb:odi-sample::odi_component::JUMP.EDW Loads.Load ACCOUNT_D.FILTER]: is_cardinal 0; is_derived_name 0; is_hidden 0; sort_pos 2; type_name FILTER
    - odi_connector_point **INPUT1** [kb:odi-sample::odi_connector_point::JUMP.EDW Loads.Load ACCOUNT_D.FILTER.INPUT1]: cardinality M; cp_order 1; direction I
    - odi_connector_point **OUTPUT1** [kb:odi-sample::odi_connector_point::JUMP.EDW Loads.Load ACCOUNT_D.FILTER.OUTPUT1]: cardinality M; cp_order 1; direction O
    - odi_map_property **FILTER_CONDITION** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.FILTER.FILTER_CONDITION]: is_hidden 0; prop_order -1; prop_type E
      - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.FILTER.FILTER_CONDITION.1]: exec_on_hint N; is_parsed 1; parsed_txt `@{R0} in ('New Customer','New Account')`; text_hash `147644883`; text_only `0`; txt `EXTRACT_ACCOUNTS.ACCOUNT_STATUS in ('New Customer','New Account')`
        - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Load ACCOUNT_D.FILTER.FILTER_CONDITION.1.R0]: is_valid 0; ref_key R0; ref_text `EXTRACT_ACCOUNTS.ACCOUNT_STATUS`
  - odi_connection **Extract_ACCOUNTS.OUTPUTSIGNATURE_TO_FILTER.INPUT1** [kb:odi-sample::odi_connection::JUMP.EDW Loads.Load ACCOUNT_D.Extract_ACCOUNTS\\.OUTPUTSIGNATURE_TO_FILTER\\.INPUT1]: is_hidden 0
  - odi_connection **FILTER.OUTPUT1_TO_ACCOUNT_D.INPUT1** [kb:odi-sample::odi_connection::JUMP.EDW Loads.Load ACCOUNT_D.FILTER\\.OUTPUT1_TO_ACCOUNT_D\\.INPUT1]: is_hidden 0
  - odi_deploy_spec **Physical** [kb:odi-sample::odi_deploy_spec::JUMP.EDW Loads.Load ACCOUNT_D.Physical]: cleanup_on_error 0; is_concurrent 0; is_frozen 0; sync_reqd 0
    - odi_exec_unit_group **SOURCE_GROUP** [kb:odi-sample::odi_exec_unit_group::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP]
      - odi_exec_unit **Trade_Data_UNIT** [kb:odi-sample::odi_exec_unit::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT]
        - odi_physical_node **CUS_ACCOUNTS** [kb:odi-sample::odi_physical_node::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.CUS_ACCOUNTS]: ind_fixed_by_hint 0; ind_fixed_by_techno 0; is_fixed_eu 0; node_type B
          - odi_map_property **RMC_STACK** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.CUS_ACCOUNTS.RMC_STACK]: disp_name_key RMC_STACK; is_hidden 1; prop_order -1; prop_type S
        - odi_physical_node **FILTER** [kb:odi-sample::odi_physical_node::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.FILTER]: ind_fixed_by_hint 0; ind_fixed_by_techno 0; is_fixed_eu 0; node_type B
        - odi_physical_node **FILTER_ACCOUNTS** [kb:odi-sample::odi_physical_node::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.FILTER_ACCOUNTS]: ind_fixed_by_hint 0; ind_fixed_by_techno 0; is_fixed_eu 0; node_type B
          - odi_map_property **RMC_STACK** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.FILTER_ACCOUNTS.RMC_STACK]: disp_name_key RMC_STACK; is_hidden 1; prop_order -1; prop_type S
        - odi_physical_node **GET_ACCOUNT_STATUS_ACCOUNTS** [kb:odi-sample::odi_physical_node::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.GET_ACCOUNT_STATUS_ACCOUNTS]: ind_fixed_by_hint 0; ind_fixed_by_techno 0; is_fixed_eu 0; node_type B
          - odi_map_property **RMC_STACK** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.GET_ACCOUNT_STATUS_ACCOUNTS.RMC_STACK]: disp_name_key RMC_STACK; is_hidden 1; prop_order -1; prop_type S
          - odi_physical_expression **1** [kb:odi-sample::odi_physical_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.GET_ACCOUNT_STATUS_ACCOUNTS.1]: pushed_by_hint 0
        - odi_physical_node **GET_CURRENT_ACCOUNT_STATUS_ACC** [kb:odi-sample::odi_physical_node::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.GET_CURRENT_ACCOUNT_STATUS_ACC]: ind_fixed_by_hint 0; ind_fixed_by_techno 0; is_fixed_eu 0; node_type B
          - odi_map_property **RMC_STACK** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.GET_CURRENT_ACCOUNT_STATUS_ACC.RMC_STACK]: disp_name_key RMC_STACK; is_hidden 1; prop_order -1; prop_type S
          - odi_physical_expression **1** [kb:odi-sample::odi_physical_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.GET_CURRENT_ACCOUNT_STATUS_ACC.1]: pushed_by_hint 0
        - odi_physical_node **OUTPUTSIGNATURE_ACCOUNTS** [kb:odi-sample::odi_physical_node::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.OUTPUTSIGNATURE_ACCOUNTS]: ind_fixed_by_hint 0; ind_fixed_by_techno 0; is_fixed_eu 0; node_type B
          - odi_map_property **RMC_STACK** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.OUTPUTSIGNATURE_ACCOUNTS.RMC_STACK]: disp_name_key RMC_STACK; is_hidden 1; prop_order -1; prop_type S
          - odi_physical_expression **1** [kb:odi-sample::odi_physical_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.OUTPUTSIGNATURE_ACCOUNTS.1]: pushed_by_hint 0
          - odi_physical_expression **2** [kb:odi-sample::odi_physical_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.OUTPUTSIGNATURE_ACCOUNTS.2]: pushed_by_hint 0
          - odi_physical_expression **3** [kb:odi-sample::odi_physical_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.OUTPUTSIGNATURE_ACCOUNTS.3]: pushed_by_hint 0
          - odi_physical_expression **4** [kb:odi-sample::odi_physical_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.OUTPUTSIGNATURE_ACCOUNTS.4]: pushed_by_hint 0
          - odi_physical_expression **5** [kb:odi-sample::odi_physical_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.OUTPUTSIGNATURE_ACCOUNTS.5]: pushed_by_hint 0
          - odi_physical_expression **6** [kb:odi-sample::odi_physical_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.OUTPUTSIGNATURE_ACCOUNTS.6]: pushed_by_hint 0
          - odi_physical_expression **7** [kb:odi-sample::odi_physical_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.OUTPUTSIGNATURE_ACCOUNTS.7]: pushed_by_hint 0
          - odi_physical_expression **8** [kb:odi-sample::odi_physical_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.OUTPUTSIGNATURE_ACCOUNTS.8]: pushed_by_hint 0
    - odi_exec_unit_group **TARGET_GROUP** [kb:odi-sample::odi_exec_unit_group::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP]
      - odi_exec_unit **EDW_UNIT** [kb:odi-sample::odi_exec_unit::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT]
        - odi_physical_node **ACCOUNT_D** [kb:odi-sample::odi_physical_node::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D]: ind_fixed_by_hint 0; ind_fixed_by_techno 0; is_fixed_eu 0; node_type B
          - odi_map_property **KM_PROCEDURE_OPTIONS** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.KM_PROCEDURE_OPTIONS]: is_hidden 1; prop_order -1; prop_type S
            - odi_map_property **CREATE_TARGET_TABLE** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.KM_PROCEDURE_OPTIONS.CREATE_TARGET_TABLE]: disp_name_key CREATE_TARGET_TABLE; is_hidden 1; prop_order -1; prop_type B; prop_value `true`
            - odi_map_property **TRUNCATE_TARGET_TABLE** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.KM_PROCEDURE_OPTIONS.TRUNCATE_TARGET_TABLE]: disp_name_key TRUNCATE_TARGET_TABLE; is_hidden 1; prop_order -1; prop_type B; prop_value `true`
          - odi_physical_expression **1** [kb:odi-sample::odi_physical_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.1]: pushed_by_hint 0
          - odi_physical_expression **2** [kb:odi-sample::odi_physical_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.2]: pushed_by_hint 0
          - odi_physical_expression **3** [kb:odi-sample::odi_physical_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.3]: pushed_by_hint 0
          - odi_physical_expression **4** [kb:odi-sample::odi_physical_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.4]: pushed_by_hint 0
          - odi_physical_expression **5** [kb:odi-sample::odi_physical_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.5]: pushed_by_hint 0
          - odi_physical_expression **6** [kb:odi-sample::odi_physical_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.6]: pushed_by_hint 0
          - odi_physical_expression **7** [kb:odi-sample::odi_physical_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.7]: pushed_by_hint 0
          - odi_physical_expression **8** [kb:odi-sample::odi_physical_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.8]: pushed_by_hint 0
          - odi_physical_expression **9** [kb:odi-sample::odi_physical_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.9]: pushed_by_hint 0
        - odi_physical_node **FILTER_AP** [kb:odi-sample::odi_physical_node::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.FILTER_AP]: ind_fixed_by_hint 0; ind_fixed_by_techno 0; is_fixed_eu 0; node_type A; stage_table_name `FILTER`
          - odi_map_property **IS_DEFAULT_TARGET_KM** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.FILTER_AP.IS_DEFAULT_TARGET_KM]: is_hidden 1; prop_order -1; prop_type B; prop_value `false`
          - odi_map_property **IS_DEFAULT_XKM** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.FILTER_AP.IS_DEFAULT_XKM]: is_hidden 1; prop_order -1; prop_type B; prop_value `false`
          - odi_map_property **KM_PROCEDURE_OPTIONS** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.FILTER_AP.KM_PROCEDURE_OPTIONS]: is_hidden 1; prop_order -1; prop_type S
            - odi_map_property **DELETE_TEMPORARY_OBJECTS** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.FILTER_AP.KM_PROCEDURE_OPTIONS.DELETE_TEMPORARY_OBJECTS]: disp_name_key DELETE_TEMPORARY_OBJECTS; is_hidden 1; prop_order -1; prop_type B; prop_value `false`
    - odi_map_property **BEGIN_MAPPING_CMD** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.BEGIN_MAPPING_CMD]: is_hidden 0; prop_order -1; prop_type E
      - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.BEGIN_MAPPING_CMD.1]: exec_on_hint N; is_parsed 0; text_hash `0`; text_only `0`
    - odi_map_property **END_MAPPING_CMD** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.END_MAPPING_CMD]: is_hidden 0; prop_order -1; prop_type E
      - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.Physical.END_MAPPING_CMD.1]: exec_on_hint N; is_parsed 0; text_hash `0`; text_only `0`
  - odi_map_property **TARGET_LOAD_ORDER** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.TARGET_LOAD_ORDER]: is_hidden 0; prop_order -1; prop_type E
    - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.TARGET_LOAD_ORDER.1]: exec_on_hint N; is_parsed 0; text_hash `0`; text_only `0`
  - odi_map_property **XMLDiagramSettings** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.XMLDiagramSettings]: is_hidden 1; prop_order -1; prop_type S
    - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.XMLDiagramSettings.1]: exec_on_hint N; is_parsed 0; text_hash `0`; text_only `1`; txt 

```
<?xml version='1.0' encoding='UTF-8' standalone='yes'?>
<xmi:XMI xmlns:xmi='http://www.omg.org/spec/XMI/20131001' xmlns:DI='http://xmlns.omg.org/DI/2.0'>
  <documentation exporter='Oracle IDE' exporterVersion='12.2.1'/>
  <DI:Diagram xmi:type='DI:Diagram' xmi:id='idcfcd30fd-9b75-4954-a670-56eeda5b1329' zoom='0.0'>
    <contained xmi:type='DI:GraphNode' xmi:id='idc4819818-0f9e-4dff-9a48-37a943a85c17'>
      <contained xmi:type='DI:GraphNode' xmi:id='id1b6d764c-7511-4299-b7a2-601dc503dac0'>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='COMPACT'/>
        <size xmi:type='DI:Dimension' height='100.0' width='100.0'/>
      </contained>
      <contained xmi:type='DI:GraphNode' xmi:id='idc5a67a76-7fd6-483c-a3db-ec2311daaa5e'>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='SYMBOLIC'/>
        <size xmi:type='DI:Dimension' height='180.0' width='210.0'/>
      </contained>
      <contained xmi:type='DI:GraphNode' xmi:id='id9f8203d3-f3e0-4e3e-98f4-71d2d61885cd'>
        <anchorage xmi:type='DI:GraphConnector' xmi:id='id60c1d477-798c-4f4b-a5f4-5b31c90ce4ef' graphEdge='idae501eae-f9e0-494f-8da8-00403633ff4d'/>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='Port-West'/>
      </contained>
      <position xmi:type='DI:Point' x='430.0' y='4.3690185546875'/>
      <property xmi:type='DI:Property' key='sortAttributesAlpha' value='true'/>
      <property xmi:type='DI:Property' key='lineColor' value='#a5a5a5'/>
      <property xmi:type='DI:Property' key='fillColor' value='#c6d6ff'/>
      <property xmi:type='DI:Property' key='showAttributes' value='true'/>
      <property xmi:type='DI:Property' key='font' value='SansSerif,plain,11'/>
      <property xmi:type='DI:Property' key='showAttributeStatic' value='true'/>
      <property xmi:type='DI:Property' key='fontColor' value='#0'/>
      <property xmi:type='DI:Property' key='showAttributeVisibility' value='true'/>
      <property xmi:type='DI:Property' key='showPackage' value='false'/>
      <property xmi:type='DI:Property' key='showAttributeType' value='true'/>
      <property xmi:type='DI:Property' key='showStereotype' value='false'/>
      <semanticModel xmi:type='DI:CoreSemanticModelBridge' element='LogicalInterfaceComponent:DATASTORE:LogicalAttributeDisplayerNode:b8d2906e-adab-4496-b76b-64688c1a0c72' presentation='SYMBOLIC'/>
      <size xmi:type='DI:Dimension' height='180.0' width='210.0'/>
    </contained>
    <contained xmi:type='DI:GraphNode' xmi:id='ida594f4a7-a8bd-453b-a7c1-3e35bb1a2c3e'>
      <contained xmi:type='DI:GraphNode' xmi:id='idf79836ff-2cb9-4a35-a973-78b79acf5991'>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='COMPACT'/>
        <size xmi:type='DI:Dimension' height='100.0' width='100.0'/>
      </contained>
      <contained xmi:type='DI:GraphNode' xmi:id='idcace7831-bb6c-4aa5-85b6-eeb43e9654b1'>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='SYMBOLIC'/>
        <size xmi:type='DI:Dimension' height='188.738037109375' width='260.0'/>
      </contained>
      <contained xmi:type='DI:GraphNode' xmi:id='idedd5414b-9339-4539-a88b-0634b52e5883'>
        <anchorage xmi:type='DI:GraphConnector' xmi:id='idd58a9390-004d-4051-9f17-5e9078de3134' graphEdge='idbb1f5f5f-1e0f-43bb-921b-5aa062840bd1'/>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='Port-East'/>
      </contained>
      <position xmi:type='DI:Point' x='40.0' y='0.0'/>
      <property xmi:type='DI:Property' key='fontColor' value='#0'/>
      <property xmi:type='DI:Property' key='showAttributeType' value='true'/>
      <property xmi:type='DI:Property' key='showAttributeVisibility' value='true'/>
      <property xmi:type='DI:Property' key='showStereotype' value='false'/>
      <property xmi:type='DI:Property' key='showPackage' value='false'/>
      <property xmi:type='DI:Property' key='showAttributeStatic' value='true'/>
      <property xmi:type='DI:Property' key='sortAttributesAlpha' value='true'/>
      <property xmi:type='DI:Property' key='font' value='SansSerif,plain,11'/>
      <property xmi:type='DI:Property' key='showAttributes' value='true'/>
      <property xmi:type='DI:Property' key='lineColor' value='#a5a5a5'/>
      <property xmi:type='DI:Property' key='fillColor' value='#c6d6ff'/>
      <semanticModel xmi:type='DI:CoreSemanticModelBridge' element='LogicalInterfaceComponent:REUSABLEMAPPING:LogicalReusableNode:3dc7b5d2-a731-4688-a57e-82e72e11c9de' presentation='SYMBOLIC'/>
      <size xmi:type='DI:Dimension' height='188.738037109375' width='260.0'/>
    </contained>
    <contained xmi:type='DI:GraphNode' xmi:id='id636a4887-4c72-41eb-b541-f104a8e92618'>
      <contained xmi:type='DI:GraphNode' xmi:id='id3f7aa574-56e2-49f5-a6f8-5a3bdc12d652'>
        <anchorage xmi:type='DI:GraphConnector' xmi:id='id27fb8d1b-9b1a-480b-88ca-02f87680c66f' graphEdge='idae501eae-f9e0-494f-8da8-00403633ff4d'/>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='Port-East'/>
      </contained>
      <contained xmi:type='DI:GraphNode' xmi:id='id9690e0ba-4275-435d-aee7-6fae6491e013'>
        <anchorage xmi:type='DI:GraphConnector' xmi:id='id0ca3cdcb-8ecc-4f1c-9525-fcbcbf207f67' graphEdge='idbb1f5f5f-1e0f-43bb-921b-5aa062840bd1'/>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='Port-West'/>
      </contained>
      <position xmi:type='DI:Point' x='340.0' y='78.3690185546875'/>
      <property xmi:type='DI:Property' key='showPackage' value='false'/>
      <property xmi:type='DI:Property' key='lineColor' value='#a5a5a5'/>
      <property xmi:type='DI:Property' key='isStacked' value='false'/>
      <property xmi:type='DI:Property' key='showStereotype' value='false'/>
      <semanticModel xmi:type='DI:CoreSemanticModelBridge' element='LogicalInterfaceComponent:FILTER:LogicalIconicNode:0dd38ffb-25c5-4a9c-9a58-7fc163b3281d'/>
      <size xmi:type='DI:Dimension' height='50.0' width='50.0'/>
    </contained>
    <contained xmi:type='DI:GraphEdge' xmi:id='idae501eae-f9e0-494f-8da8-00403633ff4d' anchor='id27fb8d1b-9b1a-480b-88ca-02f87680c66f id60c1d477-798c-4f4b-a5f4-5b31c90ce4ef'>
      <semanticModel xmi:type='DI:CoreSemanticModelBridge' element='LogicalInterfaceComponent:EDGE:LogicalSimpleEdge:0dd38ffb-25c5-4a9c-9a58-7fc163b3281d->b8d2906e-adab-4496-b76b-64688c1a0c72'/>
      <waypoint xmi:type='DI:Point' x='387.0' y='94.3690185546875'/>
      <waypoint xmi:type='DI:Point' x='431.0' y='94.3690185546875'/>
    </contained>
    <contained xmi:type='DI:GraphEdge' xmi:id='idbb1f5f5f-1e0f-43bb-921b-5aa062840bd1' anchor='idd58a9390-004d-4051-9f17-5e9078de3134 id0ca3cdcb-8ecc-4f1c-9525-fcbcbf207f67'>
      <semanticModel xmi:type='DI:CoreSemanticModelBridge' element='LogicalInterfaceComponent:EDGE:LogicalSimpleEdge:3dc7b5d2-a731-4688-a57e-82e72e11c9de->0dd38ffb-25c5-4a9c-9a58-7fc163b3281d'/>
      <waypoint xmi:type='DI:Point' x='299.0' y='94.3690185546875'/>
      <waypoint xmi:type='DI:Point' x='343.0' y='94.3690185546875'/>
    </contained>
    <property xmi:type='DI:Property' key='showGrid' value='false'/>
    <property xmi:type='DI:Property' key='EdgeCrossingType' value='0'/>
    <property xmi:type='DI:Property' key='snapToGrid' value='true'/>
    <property xmi:type='DI:Property' key='alignmentRulersColor' value='#99d9ea'/>
    <property xmi:type='DI:Property' key='maxEntriesInShape' value='10'/>
    <property xmi:type='DI:Property' key='PageOrientation' value='1'/>
    <property xmi:type='DI:Property' key='maxShapeWidth' value='200'/>
    <property xmi:type='DI:Property' key='DiagramLayoutStyle' value='2'/>
    <property xmi:type='DI:Property' key='gridSize' value='15'/>
    <property xmi:type='DI:Property' key='ContainerLayoutStyle' value='2'/>
    <property xmi:type='DI:Property' key='minLayoutDistance' value='40'/>
    <property xmi:type='DI:Property' key='showAlignmentRulers' value='false'/>
    <property xmi:type='DI:Property' key='PaperOrientation' value='Portrait'/>
    <property xmi:type='DI:Property' key='PrintAreaX' value='0.0'/>
    <property xmi:type='DI:Property' key='PrintAreaY' value='0.0'/>
    <property xmi:type='DI:Property' key='PrintAreaWidth' value='0.0'/>
    <property xmi:type='DI:Property' key='PrintAreaHeight' value='0.0'/>
    <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='etl_xinterface_logical'/>
  </DI:Diagram>
</xmi:XMI>
```

  - odi_map_reference **1** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.1]: adapter_intf_type IDataStore; adapter_name ODI; qualified_name TRADE_DATA.ACCOUNT; ref_count 5; ref_guid 67d7276e-1652-4312-8028-47bdbac717c0
  - odi_map_reference **10** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.10]: adapter_intf_type IKnowledgeModule; adapter_name ODI; qualified_name XKM Oracle Extract; ref_count 2; ref_guid f47b0ed2-fa83-4da8-8d89-04c9719fae4f
  - odi_map_reference **11** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.11]: adapter_intf_type IColumn; adapter_name ODI; fco_qualified_name IDataStore; qualified_name ACCOUNT_ID; ref_count 1; ref_guid c8b1038f-6477-4245-8322-f127e5af2741
  - odi_map_reference **12** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.12]: adapter_intf_type IMapAttribute; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACCOUNT_ID; ref_count 1; ref_guid 8e30347a-b5a7-4517-a4cc-0b02ce96fda1
  - odi_map_reference **13** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.13]: adapter_intf_type IMapComponent; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name OUTPUTSIGNATURE; ref_count 1; ref_guid 6188bae1-e0e0-4292-8102-1cc6b7febc6e
  - odi_map_reference **14** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.14]: adapter_intf_type IColumn; adapter_name ODI; fco_qualified_name IDataStore; qualified_name STATUS; ref_count 1; ref_guid 7ab33922-88c8-4997-9083-d7bf633482cd
  - odi_map_reference **15** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.15]: adapter_intf_type IMapAttribute; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.CURRENT_ACCOUNT_STATUS; ref_count 1; ref_guid 0dff18eb-a851-4a5d-93b3-369f6580e4bb
  - odi_map_reference **16** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.16]: adapter_intf_type IColumn; adapter_name ODI; fco_qualified_name IDataStore; qualified_name ACCOUNT_DESC; ref_count 1; ref_guid 9fee44e5-a928-4da6-87ef-bab9747ee230
  - odi_map_reference **17** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.17]: adapter_intf_type IMapAttribute; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACCOUNT_NAME; ref_count 1; ref_guid 06908926-103c-412d-905e-e1c8ca5fd44e
  - odi_map_reference **18** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.18]: adapter_intf_type IColumn; adapter_name ODI; fco_qualified_name IDataStore; qualified_name TAX_STATUS; ref_count 1; ref_guid f9ca50d0-6161-412f-966e-85463f249055
  - odi_map_reference **19** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.19]: adapter_intf_type IMapAttribute; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACCOUNT_TAX_STATUS; ref_count 1; ref_guid cff14ff6-a979-4178-924f-19fb9c03ddfd
  - odi_map_reference **2** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.2]: adapter_intf_type IDataStore; adapter_name ODI; qualified_name EDW.ACCOUNT_D; ref_count 10; ref_guid 59667982-8a6e-44e5-a790-c1ae4b718204
  - odi_map_reference **20** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.20]: adapter_intf_type IColumn; adapter_name ODI; fco_qualified_name IDataStore; qualified_name EFFECTIVE_DATE; ref_count 1; ref_guid 1ee04013-fe9c-4ea9-a315-e52bba9d5afe
  - odi_map_reference **21** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.21]: adapter_intf_type IMapAttribute; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACTION_TS; ref_count 1; ref_guid 2d70ed6f-e1b3-409c-ba26-e2a396d16cff
  - odi_map_reference **22** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.22]: adapter_intf_type IColumn; adapter_name ODI; fco_qualified_name IDataStore; qualified_name ACCOUNT_KEY; ref_count 1; ref_guid 5d3cb5b3-8315-4b2d-91ee-81884ccbc2f6
  - odi_map_reference **23** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.23]: adapter_intf_type ISequence; adapter_name ODI; qualified_name JUMP.ACCOUNT_KEY; ref_count 1; ref_guid e47d7335-3500-4b0a-9342-a3170f635ddb
  - odi_map_reference **24** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.24]: adapter_intf_type IColumn; adapter_name ODI; fco_qualified_name IDataStore; qualified_name IS_CURRENT; ref_count 1; ref_guid 8a0f9adf-9ead-4929-b204-79847dd94c0e
  - odi_map_reference **25** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.25]: adapter_intf_type IUserFunction; adapter_name ODI; qualified_name JUMP.SCD Placeholders.GET_CURRENT_IND; ref_count 1; ref_guid a3a56397-a851-472f-b921-6ec49bd3754c
  - odi_map_reference **26** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.26]: adapter_intf_type IColumn; adapter_name ODI; fco_qualified_name IDataStore; qualified_name EXPIRATION_DATE; ref_count 1; ref_guid 63e0bd5c-be53-4e61-b2af-ff8a8eea71b5
  - odi_map_reference **27** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.27]: adapter_intf_type IUserFunction; adapter_name ODI; qualified_name JUMP.SCD Placeholders.GET_EXPIRATION_DATE; ref_count 1; ref_guid ab8162a3-4b81-4441-b95a-e795dfaea0d4
  - odi_map_reference **28** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.28]: adapter_intf_type IColumn; adapter_name ODI; fco_qualified_name IDataStore; qualified_name BATCH_ID; ref_count 1; ref_guid 7f3ac0fc-49cd-4abc-8e96-f6716dd6974c
  - odi_map_reference **29** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.29]: adapter_intf_type IUserFunction; adapter_name ODI; qualified_name JUMP.Metadata.GET_BATCH_ID; ref_count 1; ref_guid adc9ec81-bf90-4e35-ad47-0810bbe8b38b
  - odi_map_reference **3** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.3]: adapter_intf_type IKnowledgeModule; adapter_name ODI; qualified_name LKM SQL to Oracle (Built-In); ref_count 2; ref_guid 0544766d-acbb-4d11-b527-5591b62c363e
  - odi_map_reference **30** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.30]: adapter_intf_type IMapAttribute; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACCOUNT_STATUS; ref_count 1; ref_guid 21c16e00-2e6e-48d9-98f6-e07f0052860c
  - odi_map_reference **31** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.31]: adapter_intf_type IDataType; adapter_name ODI; qualified_name ORACLE.NUMBER; ref_count 3; ref_guid f7eaeb1b-18e7-3e49-b3eb-9aeddd509428
  - odi_map_reference **32** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.32]: adapter_intf_type IKey; adapter_name ODI; qualified_name EDW.ACCOUNT_D.ACCOUNT_D_PK; ref_count 1; ref_guid 13475725-59f9-4299-8782-9e4d2061905d
  - odi_map_reference **33** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.33]: adapter_intf_type IDataType; adapter_name ODI; qualified_name ORACLE.VARCHAR2; ref_count 3; ref_guid 74b492d3-896b-3501-8964-73b42bae1d5b
  - odi_map_reference **34** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.34]: adapter_intf_type IDataType; adapter_name ODI; qualified_name ORACLE.DATE; ref_count 2; ref_guid c1de72a8-5caf-32af-a6bc-c222507c062a
  - odi_map_reference **35** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.35]: adapter_intf_type ILogicalSchema; adapter_name ODI; qualified_name EDW; ref_count 1; ref_guid c8c5fcc0-90d3-450e-885f-e44d1c28df0d
  - odi_map_reference **36** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.36]: adapter_intf_type ILogicalSchema; adapter_name ODI; qualified_name Trade_Data; ref_count 1; ref_guid 9383af33-cc94-4f82-a69b-ec2b67be52f3
  - odi_map_reference **37** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.37]: adapter_intf_type IDataStore; adapter_name ODI; qualified_name TRADE_DATA.CUSTOMER; ref_count 7; ref_guid 2ab4c362-4288-4c9a-a62c-9a88c3a2ccc1
  - odi_map_reference **38** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.38]: adapter_intf_type IDataType; adapter_name ODI; qualified_name GENERIC_SQL.VARCHAR; ref_count 3; ref_guid c4671d7c-520c-3f20-8f99-e3120b324199
  - odi_map_reference **39** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.39]: adapter_intf_type IDataType; adapter_name ODI; qualified_name GENERIC_SQL.DATE; ref_count 1; ref_guid 778c70a2-86f3-36a2-b966-bbb7439c9d42
  - odi_map_reference **4** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.4]: adapter_intf_type IContext; adapter_name ODI; qualified_name GLOBAL; ref_count 1; ref_guid af79390f-548b-3f6e-b5dc-b152c271c701
  - odi_map_reference **40** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.40]: adapter_intf_type IDataType; adapter_name ODI; qualified_name GENERIC_SQL.NUMERIC; ref_count 2; ref_guid edd5b382-152b-3d84-91fd-8b379be72da3
  - odi_map_reference **41** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.41]: adapter_intf_type IReusableMapping; adapter_name ODI; qualified_name JUMP.EDW Loads.Consolidate ACCOUNTS; ref_count 9; ref_guid 282eb61d-0eff-44b0-b176-ca8238455fa0
  - odi_map_reference **42** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.42]: adapter_intf_type IMapConnectorPoint; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name OUTPUTSIGNATURE.INPUT1; ref_count 1; ref_guid 38da850b-fbd1-428a-9456-6fbb6140ccda
  - odi_map_reference **43** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.43]: adapter_intf_type IMapExpression; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACCOUNT_STATUS.EXPRESSION0; ref_count 1; ref_guid 3dcdf2bd-ed8a-4226-9d5c-da4dcdf5c78d
  - odi_map_reference **44** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.44]: adapter_intf_type IMapExpression; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACTION_TS.EXPRESSION0; ref_count 1; ref_guid 0ec497ef-7d34-43c3-a282-8eac6b6d3b8c
  - odi_map_reference **45** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.45]: adapter_intf_type IMapExpression; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.CUSTOMER_ID.EXPRESSION0; ref_count 1; ref_guid 581f6f06-6131-457d-9e02-e8b4ef9b8270
  - odi_map_reference **46** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.46]: adapter_intf_type IMapExpression; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACCOUNT_NAME.EXPRESSION0; ref_count 1; ref_guid 7ee5fa00-8e31-40b7-b4ff-5b64cf17286a
  - odi_map_reference **47** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.47]: adapter_intf_type IMapExpression; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACCOUNT_ID.EXPRESSION0; ref_count 1; ref_guid 0d755e7d-2757-4356-a6ea-38cb209e0606
  - odi_map_reference **48** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.48]: adapter_intf_type IMapConnectorPoint; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name OUTPUTSIGNATURE.INPUT1; ref_count 1; ref_guid d89c18ec-0870-4ff0-9567-84108c2bdeb3
  - odi_map_reference **49** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.49]: adapter_intf_type IMapExpression; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACCOUNT_TAX_STATUS.EXPRESSION0; ref_count 1; ref_guid e11a5abb-f1c3-4586-9bf3-34be2a3b5c62
  - odi_map_reference **5** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.5]: adapter_intf_type IKnowledgeModule; adapter_name ODI; qualified_name IKM Oracle Insert; ref_count 1; ref_guid 5e11ef09-18c9-4b93-86bc-b00840cce949
  - odi_map_reference **50** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.50]: adapter_intf_type IMapExpression; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACTION_TYPE.EXPRESSION0; ref_count 1; ref_guid 1d80a242-30ef-4926-b3a4-013458c9f9bf
  - odi_map_reference **51** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.51]: adapter_intf_type IMapConnectorPoint; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name FILTER.OUTPUT1; ref_count 1; ref_guid 89e13da3-5635-4eed-9fd9-5e1634ea395b
  - odi_map_reference **52** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.52]: adapter_intf_type IMapComponent; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name EXTRACT_ACCOUNTS; ref_count 3; ref_guid 1eab4b63-9454-43a7-8b9e-bb77a951ec07
  - odi_map_reference **53** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.53]: adapter_intf_type IMapExpression; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACCOUNT_STATUS.EXPRESSION0; ref_count 1; ref_guid 2f64dc94-a8f5-441c-a980-f73532cc2ea5
  - odi_map_reference **54** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.54]: adapter_intf_type IMapExpression; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACTION_TS.EXPRESSION0; ref_count 1; ref_guid 32411b8e-3315-4f65-9eab-5835b4ca7ead
  - odi_map_reference **55** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.55]: adapter_intf_type IMapExpression; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.CUSTOMER_ID.EXPRESSION0; ref_count 1; ref_guid 70428654-36e2-4e44-bb14-155b602658b2
  - odi_map_reference **56** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.56]: adapter_intf_type IMapExpression; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACCOUNT_NAME.EXPRESSION0; ref_count 1; ref_guid 56815b1d-f53f-4021-a633-7ed80221d9a8
  - odi_map_reference **57** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.57]: adapter_intf_type IMapExpression; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACCOUNT_ID.EXPRESSION0; ref_count 1; ref_guid abcca848-6b14-454e-b26a-4557c0f4ce53
  - odi_map_reference **58** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.58]: adapter_intf_type IMapExpression; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACCOUNT_TAX_STATUS.EXPRESSION0; ref_count 1; ref_guid 599e61e7-0d77-42d3-bcfa-ddb3068804d8
  - odi_map_reference **59** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.59]: adapter_intf_type IMapExpression; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACTION_TYPE.EXPRESSION0; ref_count 1; ref_guid bd7dca21-52ee-447b-a091-76e92872daf2
  - odi_map_reference **6** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.6]: adapter_intf_type IKnowledgeModule; adapter_name ODI; qualified_name XKM SQL Filter; ref_count 3; ref_guid d16dfe47-8e6e-4b3c-a286-c8724b301418
  - odi_map_reference **60** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.60]: adapter_intf_type IMapConnectorPoint; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name GET_ACCOUNT_STATUS.OUTPUT1; ref_count 1; ref_guid dff5b2db-9a3d-4131-a9f2-ffab31c44fc6
  - odi_map_reference **61** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.61]: adapter_intf_type IMapExpression; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:GET_ACCOUNT_STATUS.connectorpoint:OUTPUT1.ACCOUNT_STATUS.EXPRESSION0; ref_count 1; ref_guid 88f11825-45cc-4955-b980-06f8ff9fa7f1
  - odi_map_reference **62** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.62]: adapter_intf_type IMapConnectorPoint; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name CUS.OUTPUT1; ref_count 1; ref_guid 37072603-865f-4e7b-a09c-c474e396a325
  - odi_map_reference **63** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.63]: adapter_intf_type IMapExpression; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACCOUNT_STATUS.EXPRESSION0; ref_count 1; ref_guid 862e4c58-bd76-45ed-a9e7-1b9a992e093f
  - odi_map_reference **64** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.64]: adapter_intf_type IMapExpression; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:OUTPUTSIGNATURE.connectorpoint:INPUT1.BROKER_ID.EXPRESSION0; ref_count 1; ref_guid 75adb983-e5de-4a58-8aae-a5dc1fa16d34
  - odi_map_reference **65** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.65]: adapter_intf_type IMapConnectorPoint; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name GET_ACCOUNT_STATUS.OUTPUT1; ref_count 1; ref_guid 2d6c7b24-df15-43bd-bf9c-8002eab449d5
  - odi_map_reference **66** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.66]: adapter_intf_type IMapExpression; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name component:GET_ACCOUNT_STATUS.connectorpoint:OUTPUT1.ACCOUNT_STATUS.EXPRESSION0; ref_count 1; ref_guid d14983e4-4652-4fee-8758-deaeeb511a3d
  - odi_map_reference **67** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.67]: adapter_intf_type IMapConnectorPoint; adapter_name ODI; fco_qualified_name IReusableMapping; qualified_name FILTER.OUTPUT1; ref_count 1; ref_guid a219366d-e87a-4a0e-ab6a-9f0ab75a9297
  - odi_map_reference **7** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.7]: adapter_intf_type IKnowledgeModule; adapter_name ODI; qualified_name XKM Oracle Output Signature; ref_count 3; ref_guid 527d5e70-15ab-416d-95f4-29e7a498de68
  - odi_map_reference **8** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.8]: adapter_intf_type IReusableMapping; adapter_name ODI; qualified_name JUMP.EDW Loads.Extract ACCOUNTS; ref_count 26; ref_guid e84a7aa7-11e6-4b7d-859f-62c64943042e
  - odi_map_reference **9** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.9]: adapter_intf_type IKnowledgeModule; adapter_name ODI; qualified_name XKM SQL Expression; ref_count 3; ref_guid 6aa25a37-b8b4-4fb3-9680-42de95ca7c65

### What it uses or runs

- Load ACCOUNT_D writes_datastore ACCOUNT_D [kb:odi-sample::odi_datastore::EDW.ACCOUNT_D]
  - odi_datastore **ACCOUNT_D** [kb:odi-sample::odi_datastore::EDW.ACCOUNT_D]: ind_jrn 0; ind_show 1; ind_ws 0; res_name ACCOUNT_D; table_alias ACCOUNT_D; table_name ACCOUNT_D; table_type T
    - odi_column **ACCOUNT_DESC** [kb:odi-sample::odi_column::EDW.ACCOUNT_D.ACCOUNT_DESC]: bytes 0; check_flow 1; check_stat 0; col_heading ACCOUNT_DESC; col_mandatory 0; col_name ACCOUNT_DESC; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 50; pos 4; source_dt VARCHAR2
    - odi_column **ACCOUNT_ID** [kb:odi-sample::odi_column::EDW.ACCOUNT_D.ACCOUNT_ID]: bytes 0; check_flow 1; check_stat 0; col_heading ACCOUNT_ID; col_mandatory 1; col_name ACCOUNT_ID; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; pos 2; source_dt NUMBER
    - odi_column **ACCOUNT_KEY** [kb:odi-sample::odi_column::EDW.ACCOUNT_D.ACCOUNT_KEY]: bytes 0; check_flow 1; check_stat 0; col_heading ACCOUNT_KEY; col_mandatory 1; col_name ACCOUNT_KEY; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; pos 1; source_dt NUMBER
    - odi_column **BATCH_ID** [kb:odi-sample::odi_column::EDW.ACCOUNT_D.BATCH_ID]: bytes 0; check_flow 1; check_stat 0; col_heading BATCH_ID; col_mandatory 0; col_name BATCH_ID; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; pos 9; source_dt NUMBER
    - odi_column **EFFECTIVE_DATE** [kb:odi-sample::odi_column::EDW.ACCOUNT_D.EFFECTIVE_DATE]: bytes 0; check_flow 1; check_stat 0; col_heading EFFECTIVE_DATE; col_mandatory 0; col_name EFFECTIVE_DATE; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; pos 7; source_dt DATE
    - odi_column **EXPIRATION_DATE** [kb:odi-sample::odi_column::EDW.ACCOUNT_D.EXPIRATION_DATE]: bytes 0; check_flow 1; check_stat 0; col_heading EXPIRATION_DATE; col_mandatory 0; col_name EXPIRATION_DATE; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; pos 8; source_dt DATE
    - odi_column **IS_CURRENT** [kb:odi-sample::odi_column::EDW.ACCOUNT_D.IS_CURRENT]: bytes 0; check_flow 1; check_stat 0; col_heading IS_CURRENT; col_mandatory 0; col_name IS_CURRENT; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 1; pos 6; source_dt VARCHAR2
    - odi_column **STATUS** [kb:odi-sample::odi_column::EDW.ACCOUNT_D.STATUS]: bytes 0; check_flow 1; check_stat 0; col_heading STATUS; col_mandatory 0; col_name STATUS; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 20; pos 3; source_dt VARCHAR2
    - odi_column **TAX_STATUS** [kb:odi-sample::odi_column::EDW.ACCOUNT_D.TAX_STATUS]: bytes 0; check_flow 1; check_stat 0; col_heading TAX_STATUS; col_mandatory 0; col_name TAX_STATUS; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; pos 5; source_dt NUMBER
    - odi_key **ACCOUNT_D_PK** [kb:odi-sample::odi_key::EDW.ACCOUNT_D.ACCOUNT_D_PK]: check_flow 1; check_stat 1; cons_type PK; ind_active 1; ind_db 1; key_name ACCOUNT_D_PK
      - odi_key_column **ACCOUNT_KEY** [kb:odi-sample::odi_key_column::EDW.ACCOUNT_D.ACCOUNT_D_PK.ACCOUNT_KEY]: pos 1
- Load ACCOUNT_D uses_mapping Extract ACCOUNTS [kb:odi-sample::odi_mapping::JUMP.EDW Loads.Extract ACCOUNTS]

### Where each target column comes from

- `ACCOUNT_DESC` [kb:odi-sample::tcol::EDW.ACCOUNT_D.ACCOUNT_DESC]: ACCOUNT_DESC [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_DESC#1] with `EXTRACT_ACCOUNTS.ACCOUNT_NAME` ← ACCOUNT_NAME [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_DESC#2] ← ACCOUNT_NAME [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_DESC#3] with `CUS.ACCOUNT_NAME`
- `ACCOUNT_ID` [kb:odi-sample::tcol::EDW.ACCOUNT_D.ACCOUNT_ID]: ACCOUNT_ID [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_ID#1] with `EXTRACT_ACCOUNTS.ACCOUNT_ID` ← ACCOUNT_ID [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_ID#2] ← ACCOUNT_ID [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_ID#3] with `CUS.ACCOUNT_ID`
- `ACCOUNT_KEY` [kb:odi-sample::tcol::EDW.ACCOUNT_D.ACCOUNT_KEY]: ACCOUNT_KEY [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_KEY#1] with `:JUMP.ACCOUNT_KEY_NEXTVAL` ← (value starts here) [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_KEY#2]
- `BATCH_ID` [kb:odi-sample::tcol::EDW.ACCOUNT_D.BATCH_ID]: BATCH_ID [kb:odi-sample::hop::EDW.ACCOUNT_D.BATCH_ID#1] with `GET_BATCH_ID()`
- `EFFECTIVE_DATE` [kb:odi-sample::tcol::EDW.ACCOUNT_D.EFFECTIVE_DATE]: EFFECTIVE_DATE [kb:odi-sample::hop::EDW.ACCOUNT_D.EFFECTIVE_DATE#1] with `EXTRACT_ACCOUNTS.ACTION_TS` ← ACTION_TS [kb:odi-sample::hop::EDW.ACCOUNT_D.EFFECTIVE_DATE#2] ← ACTION_TS [kb:odi-sample::hop::EDW.ACCOUNT_D.EFFECTIVE_DATE#3] with `CUS.ACTION_TS`
- `EXPIRATION_DATE` [kb:odi-sample::tcol::EDW.ACCOUNT_D.EXPIRATION_DATE]: EXPIRATION_DATE [kb:odi-sample::hop::EDW.ACCOUNT_D.EXPIRATION_DATE#1] with `GET_EXPIRATION_DATE()`
- `IS_CURRENT` [kb:odi-sample::tcol::EDW.ACCOUNT_D.IS_CURRENT]: IS_CURRENT [kb:odi-sample::hop::EDW.ACCOUNT_D.IS_CURRENT#1] with `GET_CURRENT_IND()`
- `STATUS` [kb:odi-sample::tcol::EDW.ACCOUNT_D.STATUS]: STATUS [kb:odi-sample::hop::EDW.ACCOUNT_D.STATUS#1] ← CURRENT_ACCOUNT_STATUS [kb:odi-sample::hop::EDW.ACCOUNT_D.STATUS#2] ← CURRENT_ACCOUNT_STATUS [kb:odi-sample::hop::EDW.ACCOUNT_D.STATUS#3] with `GET_CURRENT_ACCOUNT_STATUS.CURRENT_ACCOUNT_STATUS`
- `TAX_STATUS` [kb:odi-sample::tcol::EDW.ACCOUNT_D.TAX_STATUS]: TAX_STATUS [kb:odi-sample::hop::EDW.ACCOUNT_D.TAX_STATUS#1] with `EXTRACT_ACCOUNTS.ACCOUNT_TAX_STATUS` ← ACCOUNT_TAX_STATUS [kb:odi-sample::hop::EDW.ACCOUNT_D.TAX_STATUS#2] ← ACCOUNT_TAX_STATUS [kb:odi-sample::hop::EDW.ACCOUNT_D.TAX_STATUS#3] with `CUS.ACCOUNT_TAX_STATUS`
## odi_mapping Load ACCOUNT_D (part 2 of 2)

Described with the first part of this unit, above.
## odi_mapping Extract ACCOUNTS (dependency uses_mapping of odi-sample::odi_mapping::JUMP.EDW Loads.Load ACCOUNT_D)

**Summary.** `Extract ACCOUNTS` [kb:odi-sample::odi_mapping::JUMP.EDW Loads.Extract ACCOUNTS] reads `CUSTOMER` (its component `CUS` [kb:odi-sample::odi_component::JUMP.EDW Loads.Extract ACCOUNTS.CUS]), keeps the actions `CUS.ACTION_TYPE in ('NEW','ADDACCT','CLOSEACCT')` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.FILTER.FILTER_CONDITION.1], turns the action type into a status in `GET_ACCOUNT_STATUS` [kb:odi-sample::odi_component::JUMP.EDW Loads.Extract ACCOUNTS.GET_ACCOUNT_STATUS] (its expression [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.GET_ACCOUNT_STATUS.OUTPUT1.ACCOUNT_STATUS.1], quoted below), takes the last status of each account, its expression taking the last value per account ordered by action time (quoted in full below) [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.GET_CURRENT_ACCOUNT_STATUS.OUTPUT1.CURRENT_ACCOUNT_STATUS.1], in `GET_CURRENT_ACCOUNT_STATUS` [kb:odi-sample::odi_component::JUMP.EDW Loads.Extract ACCOUNTS.GET_CURRENT_ACCOUNT_STATUS], and hands its columns out through `OUTPUTSIGNATURE` [kb:odi-sample::odi_component::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE]. The expressions are quoted exactly below.

### Objects, attributes and logic

- odi_mapping **Extract ACCOUNTS** [kb:odi-sample::odi_mapping::JUMP.EDW Loads.Extract ACCOUNTS]: is_reusable Y
  - odi_component **CUS** [kb:odi-sample::odi_component::JUMP.EDW Loads.Extract ACCOUNTS.CUS]: is_cardinal 0; is_derived_name 1; is_hidden 0; sort_pos 1; type_name DATASTORE
    - odi_connector_point **INPUT1** [kb:odi-sample::odi_connector_point::JUMP.EDW Loads.Extract ACCOUNTS.CUS.INPUT1]: cardinality M; cp_order 1; direction I
    - odi_connector_point **OUTPUT1** [kb:odi-sample::odi_connector_point::JUMP.EDW Loads.Extract ACCOUNTS.CUS.OUTPUT1]: cardinality M; cp_order 1; direction O
      - odi_attribute **ACCOUNT_ID** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Extract ACCOUNTS.CUS.OUTPUT1.ACCOUNT_ID]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 0; length 11; sort_pos 26
        - odi_map_property **CHECK_NOT_NULL_INDICATOR** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Extract ACCOUNTS.CUS.OUTPUT1.ACCOUNT_ID.CHECK_NOT_NULL_INDICATOR]: is_hidden 1; prop_order -1; prop_type B
      - odi_attribute **ACCOUNT_NAME** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Extract ACCOUNTS.CUS.OUTPUT1.ACCOUNT_NAME]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 0; length 50; sort_pos 25
        - odi_map_property **CHECK_NOT_NULL_INDICATOR** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Extract ACCOUNTS.CUS.OUTPUT1.ACCOUNT_NAME.CHECK_NOT_NULL_INDICATOR]: is_hidden 1; prop_order -1; prop_type B
      - odi_attribute **ACCOUNT_TAX_STATUS** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Extract ACCOUNTS.CUS.OUTPUT1.ACCOUNT_TAX_STATUS]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 0; length 1; sort_pos 27
        - odi_map_property **CHECK_NOT_NULL_INDICATOR** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Extract ACCOUNTS.CUS.OUTPUT1.ACCOUNT_TAX_STATUS.CHECK_NOT_NULL_INDICATOR]: is_hidden 1; prop_order -1; prop_type B
      - odi_attribute **ACTION_TS** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Extract ACCOUNTS.CUS.OUTPUT1.ACTION_TS]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 0; sort_pos 2
        - odi_map_property **CHECK_NOT_NULL_INDICATOR** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Extract ACCOUNTS.CUS.OUTPUT1.ACTION_TS.CHECK_NOT_NULL_INDICATOR]: is_hidden 1; prop_order -1; prop_type B
      - odi_attribute **ACTION_TYPE** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Extract ACCOUNTS.CUS.OUTPUT1.ACTION_TYPE]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 0; length 9; sort_pos 1
        - odi_map_property **CHECK_NOT_NULL_INDICATOR** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Extract ACCOUNTS.CUS.OUTPUT1.ACTION_TYPE.CHECK_NOT_NULL_INDICATOR]: is_hidden 1; prop_order -1; prop_type B
      - odi_attribute **BROKER_ID** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Extract ACCOUNTS.CUS.OUTPUT1.BROKER_ID]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 0; length 11; sort_pos 24
        - odi_map_property **CHECK_NOT_NULL_INDICATOR** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Extract ACCOUNTS.CUS.OUTPUT1.BROKER_ID.CHECK_NOT_NULL_INDICATOR]: is_hidden 0; prop_order -1; prop_type B
      - odi_attribute **CUSTOMER_ID** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Extract ACCOUNTS.CUS.OUTPUT1.CUSTOMER_ID]: attr_type P; grp_func AUTO; is_derived_name 1; is_required 0; length 11; sort_pos 3
        - odi_map_property **CHECK_NOT_NULL_INDICATOR** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Extract ACCOUNTS.CUS.OUTPUT1.CUSTOMER_ID.CHECK_NOT_NULL_INDICATOR]: is_hidden 1; prop_order -1; prop_type B
  - odi_component **FILTER** [kb:odi-sample::odi_component::JUMP.EDW Loads.Extract ACCOUNTS.FILTER]: is_cardinal 0; is_derived_name 0; is_hidden 0; sort_pos 4; type_name FILTER
    - odi_connector_point **INPUT1** [kb:odi-sample::odi_connector_point::JUMP.EDW Loads.Extract ACCOUNTS.FILTER.INPUT1]: cardinality M; cp_order 1; direction I
    - odi_connector_point **OUTPUT1** [kb:odi-sample::odi_connector_point::JUMP.EDW Loads.Extract ACCOUNTS.FILTER.OUTPUT1]: cardinality M; cp_order 1; direction O
    - odi_map_property **FILTER_CONDITION** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Extract ACCOUNTS.FILTER.FILTER_CONDITION]: is_hidden 0; prop_order -1; prop_type E
      - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.FILTER.FILTER_CONDITION.1]: exec_on_hint N; is_parsed 1; parsed_txt `@{R0} in ('NEW','ADDACCT','CLOSEACCT')`; text_hash `922936397`; text_only `0`; txt `CUS.ACTION_TYPE in ('NEW','ADDACCT','CLOSEACCT')`
        - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Extract ACCOUNTS.FILTER.FILTER_CONDITION.1.R0]: is_valid 0; ref_key R0; ref_text `CUS.ACTION_TYPE`
  - odi_component **GET_ACCOUNT_STATUS** [kb:odi-sample::odi_component::JUMP.EDW Loads.Extract ACCOUNTS.GET_ACCOUNT_STATUS]: is_cardinal 0; is_derived_name 0; is_hidden 0; sort_pos 3; type_name EXPRESSION
    - odi_connector_point **INPUT1** [kb:odi-sample::odi_connector_point::JUMP.EDW Loads.Extract ACCOUNTS.GET_ACCOUNT_STATUS.INPUT1]: cardinality M; cp_order 1; direction I
    - odi_connector_point **OUTPUT1** [kb:odi-sample::odi_connector_point::JUMP.EDW Loads.Extract ACCOUNTS.GET_ACCOUNT_STATUS.OUTPUT1]: cardinality M; cp_order 1; direction O
      - odi_attribute **ACCOUNT_STATUS** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Extract ACCOUNTS.GET_ACCOUNT_STATUS.OUTPUT1.ACCOUNT_STATUS]: attr_type P; grp_func AUTO; is_derived_name 0; is_required 1; length 20; sort_pos 0
        - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.GET_ACCOUNT_STATUS.OUTPUT1.ACCOUNT_STATUS.1]: exec_on_hint N; is_parsed 1; parsed_txt 

```
CASE @{R0}
WHEN 'NEW' THEN 'New Customer'
WHEN 'ADDACCT' THEN 'New Account'
WHEN 'CLOSEACCT' THEN 'Close Account'
END


```
; text_hash `1141084545`; text_only `0`; txt 

```
CASE CUS.ACTION_TYPE
WHEN 'NEW' THEN 'New Customer'
WHEN 'ADDACCT' THEN 'New Account'
WHEN 'CLOSEACCT' THEN 'Close Account'
END


```

          - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Extract ACCOUNTS.GET_ACCOUNT_STATUS.OUTPUT1.ACCOUNT_STATUS.1.R0]: is_valid 0; ref_key R0; ref_text `CUS.ACTION_TYPE`
  - odi_component **GET_CURRENT_ACCOUNT_STATUS** [kb:odi-sample::odi_component::JUMP.EDW Loads.Extract ACCOUNTS.GET_CURRENT_ACCOUNT_STATUS]: is_cardinal 0; is_derived_name 0; is_hidden 0; sort_pos 2; type_name EXPRESSION
    - odi_connector_point **INPUT1** [kb:odi-sample::odi_connector_point::JUMP.EDW Loads.Extract ACCOUNTS.GET_CURRENT_ACCOUNT_STATUS.INPUT1]: cardinality M; cp_order 1; direction I
    - odi_connector_point **OUTPUT1** [kb:odi-sample::odi_connector_point::JUMP.EDW Loads.Extract ACCOUNTS.GET_CURRENT_ACCOUNT_STATUS.OUTPUT1]: cardinality M; cp_order 1; direction O
      - odi_attribute **CURRENT_ACCOUNT_STATUS** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Extract ACCOUNTS.GET_CURRENT_ACCOUNT_STATUS.OUTPUT1.CURRENT_ACCOUNT_STATUS]: attr_type P; grp_func AUTO; is_derived_name 0; is_required 1; length 20; sort_pos 0
        - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.GET_CURRENT_ACCOUNT_STATUS.OUTPUT1.CURRENT_ACCOUNT_STATUS.1]: exec_on_hint N; is_parsed 1; parsed_txt 

```
LAST_VALUE(@{R0}) over 
(PARTITION BY @{R1} ORDER BY @{R2} ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING)

```
; text_hash `-1243667740`; text_only `0`; txt 

```
LAST_VALUE(GET_ACCOUNT_STATUS.ACCOUNT_STATUS) over 
(PARTITION BY CUS.ACCOUNT_ID ORDER BY CUS.ACTION_TS ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING)

```

          - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Extract ACCOUNTS.GET_CURRENT_ACCOUNT_STATUS.OUTPUT1.CURRENT_ACCOUNT_STATUS.1.R0]: is_valid 0; ref_key R0; ref_text `GET_ACCOUNT_STATUS.ACCOUNT_STATUS`
          - odi_expression_ref **R1** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Extract ACCOUNTS.GET_CURRENT_ACCOUNT_STATUS.OUTPUT1.CURRENT_ACCOUNT_STATUS.1.R1]: is_valid 0; ref_key R1; ref_text `CUS.ACCOUNT_ID`
          - odi_expression_ref **R2** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Extract ACCOUNTS.GET_CURRENT_ACCOUNT_STATUS.OUTPUT1.CURRENT_ACCOUNT_STATUS.1.R2]: is_valid 0; ref_key R2; ref_text `CUS.ACTION_TS`
  - odi_component **OUTPUTSIGNATURE** [kb:odi-sample::odi_component::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE]: is_cardinal 0; is_derived_name 0; is_hidden 0; sort_pos 0; type_name OUTPUTSIGNATURE
    - odi_connector_point **INPUT1** [kb:odi-sample::odi_connector_point::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1]: cardinality M; cp_order 1; direction I
      - odi_attribute **ACCOUNT_ID** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.ACCOUNT_ID]: attr_type P; grp_func AUTO; is_derived_name 0; is_required 1; length 11; sort_pos 4
        - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.ACCOUNT_ID.1]: exec_on_hint N; is_parsed 1; parsed_txt `@{R0}`; text_hash `2068195962`; text_only `0`; txt `CUS.ACCOUNT_ID`
          - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.ACCOUNT_ID.1.R0]: is_valid 0; ref_key R0; ref_text `CUS.ACCOUNT_ID`
      - odi_attribute **ACCOUNT_NAME** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.ACCOUNT_NAME]: attr_type P; grp_func AUTO; is_derived_name 0; is_required 1; length 50; sort_pos 3
        - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.ACCOUNT_NAME.1]: exec_on_hint N; is_parsed 1; parsed_txt `@{R0}`; text_hash `-1033390038`; text_only `0`; txt `CUS.ACCOUNT_NAME`
          - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.ACCOUNT_NAME.1.R0]: is_valid 0; ref_key R0; ref_text `CUS.ACCOUNT_NAME`
      - odi_attribute **ACCOUNT_STATUS** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.ACCOUNT_STATUS]: attr_type P; grp_func AUTO; is_derived_name 0; is_required 1; length 20; sort_pos 6
        - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.ACCOUNT_STATUS.1]: exec_on_hint N; is_parsed 1; parsed_txt `@{R0}`; text_hash `-326548507`; text_only `0`; txt `GET_ACCOUNT_STATUS.ACCOUNT_STATUS`
          - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.ACCOUNT_STATUS.1.R0]: is_valid 0; ref_key R0; ref_text `GET_ACCOUNT_STATUS.ACCOUNT_STATUS`
      - odi_attribute **ACCOUNT_TAX_STATUS** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.ACCOUNT_TAX_STATUS]: attr_type P; grp_func AUTO; is_derived_name 0; is_required 1; length 1; sort_pos 5
        - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.ACCOUNT_TAX_STATUS.1]: exec_on_hint N; is_parsed 1; parsed_txt `@{R0}`; text_hash `1672203653`; text_only `0`; txt `CUS.ACCOUNT_TAX_STATUS`
          - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.ACCOUNT_TAX_STATUS.1.R0]: is_valid 0; ref_key R0; ref_text `CUS.ACCOUNT_TAX_STATUS`
      - odi_attribute **ACTION_TS** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.ACTION_TS]: attr_type P; grp_func AUTO; is_derived_name 0; is_required 1; sort_pos 1
        - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.ACTION_TS.1]: exec_on_hint N; is_parsed 1; parsed_txt `@{R0}`; text_hash `-678875749`; text_only `0`; txt `CUS.ACTION_TS`
          - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.ACTION_TS.1.R0]: is_valid 0; ref_key R0; ref_text `CUS.ACTION_TS`
      - odi_attribute **BROKER_ID** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.BROKER_ID]: attr_type P; grp_func AUTO; is_derived_name 0; is_required 1; length 11; sort_pos 7
        - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.BROKER_ID.1]: exec_on_hint N; is_parsed 1; parsed_txt 

```
FIRST_VALUE(@{R0} IGNORE NULLS) over 
(PARTITION BY @{R1} ORDER BY @{R2} ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING)
```
; text_hash `2138021775`; text_only `0`; txt 

```
FIRST_VALUE(CUS.BROKER_ID IGNORE NULLS) over 
(PARTITION BY CUS.ACCOUNT_ID ORDER BY CUS.ACTION_TS ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING)
```

          - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.BROKER_ID.1.R0]: is_valid 0; ref_key R0; ref_text `CUS.BROKER_ID`
          - odi_expression_ref **R1** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.BROKER_ID.1.R1]: is_valid 0; ref_key R1; ref_text `CUS.ACCOUNT_ID`
          - odi_expression_ref **R2** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.BROKER_ID.1.R2]: is_valid 0; ref_key R2; ref_text `CUS.ACTION_TS`
      - odi_attribute **CURRENT_ACCOUNT_STATUS** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.CURRENT_ACCOUNT_STATUS]: attr_type P; grp_func AUTO; is_derived_name 0; is_required 1; length 20; sort_pos 0
        - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.CURRENT_ACCOUNT_STATUS.1]: exec_on_hint N; is_parsed 1; parsed_txt `@{R0}`; text_hash `434983205`; text_only `0`; txt `GET_CURRENT_ACCOUNT_STATUS.CURRENT_ACCOUNT_STATUS`
          - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.CURRENT_ACCOUNT_STATUS.1.R0]: is_valid 0; ref_key R0; ref_text `GET_CURRENT_ACCOUNT_STATUS.CURRENT_ACCOUNT_STATUS`
      - odi_attribute **CUSTOMER_ID** [kb:odi-sample::odi_attribute::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.CUSTOMER_ID]: attr_type P; grp_func AUTO; is_derived_name 0; is_required 1; length 11; sort_pos 2
        - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.CUSTOMER_ID.1]: exec_on_hint N; is_parsed 1; parsed_txt `@{R0}`; text_hash `1345068239`; text_only `0`; txt `CUS.CUSTOMER_ID`
          - odi_expression_ref **R0** [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.CUSTOMER_ID.1.R0]: is_valid 0; ref_key R0; ref_text `CUS.CUSTOMER_ID`
  - odi_connection **CUS.OUTPUT1_TO_FILTER.INPUT1** [kb:odi-sample::odi_connection::JUMP.EDW Loads.Extract ACCOUNTS.CUS\\.OUTPUT1_TO_FILTER\\.INPUT1]: is_hidden 0
  - odi_connection **EXPRESSION.OUTPUT1_TO_GET_ACCOUNT_STATUS.INPUT1** [kb:odi-sample::odi_connection::JUMP.EDW Loads.Extract ACCOUNTS.EXPRESSION\\.OUTPUT1_TO_GET_ACCOUNT_STATUS\\.INPUT1]: is_hidden 0
  - odi_connection **FILTER.OUTPUT1_TO_GET_ACCOUNT_STATUS.INPUT1** [kb:odi-sample::odi_connection::JUMP.EDW Loads.Extract ACCOUNTS.FILTER\\.OUTPUT1_TO_GET_ACCOUNT_STATUS\\.INPUT1]: is_hidden 0
  - odi_connection **GET_ACCOUNT_STATUS.OUTPUT1_TO_OUTPUTSIGNATURE.INPUT1** [kb:odi-sample::odi_connection::JUMP.EDW Loads.Extract ACCOUNTS.GET_ACCOUNT_STATUS\\.OUTPUT1_TO_OUTPUTSIGNATURE\\.INPUT1]: is_hidden 0
  - odi_map_property **TARGET_LOAD_ORDER** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Extract ACCOUNTS.TARGET_LOAD_ORDER]: is_hidden 0; prop_order -1; prop_type E
    - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.TARGET_LOAD_ORDER.1]: exec_on_hint N; is_parsed 0; text_hash `0`; text_only `0`
  - odi_map_property **XMLDiagramSettings** [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Extract ACCOUNTS.XMLDiagramSettings]: is_hidden 1; prop_order -1; prop_type S
    - odi_expression **1** [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.XMLDiagramSettings.1]: exec_on_hint N; is_parsed 0; text_hash `0`; text_only `1`; txt 

```
<?xml version='1.0' encoding='UTF-8' standalone='yes'?>
<xmi:XMI xmlns:xmi='http://www.omg.org/spec/XMI/20131001' xmlns:DI='http://xmlns.omg.org/DI/2.0'>
  <documentation exporter='Oracle IDE' exporterVersion='12.2.1'/>
  <DI:Diagram xmi:type='DI:Diagram' xmi:id='id6fa8dc3f-ace8-405f-aa7e-43fd7a548efe' zoom='0.0'>
    <contained xmi:type='DI:GraphNode' xmi:id='idb0252398-ce9d-4a0d-9637-cab428333e4e'>
      <contained xmi:type='DI:GraphNode' xmi:id='ida80220e6-6138-49cc-8f99-891aa7bf9d25'>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='COMPACT'/>
        <size xmi:type='DI:Dimension' height='100.0' width='100.0'/>
      </contained>
      <contained xmi:type='DI:GraphNode' xmi:id='id7521581b-5a95-42db-83b2-f3bb5f241053'>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='SYMBOLIC'/>
        <size xmi:type='DI:Dimension' height='156.75' width='273.0'/>
      </contained>
      <contained xmi:type='DI:GraphNode' xmi:id='id80098e55-6a1a-424d-9c1f-02d349167d7c'>
        <anchorage xmi:type='DI:GraphConnector' xmi:id='id6756f971-c3b5-4194-b528-29ed840a18ed' graphEdge='idd1925261-2310-42ab-a5bb-9a30ef0c924d'/>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='Port-West'/>
      </contained>
      <position xmi:type='DI:Point' x='987.0' y='158.25'/>
      <property xmi:type='DI:Property' key='fillColor' value='#c6d6ff'/>
      <property xmi:type='DI:Property' key='showStereotype' value='false'/>
      <property xmi:type='DI:Property' key='showPackage' value='false'/>
      <property xmi:type='DI:Property' key='sortAttributesAlpha' value='true'/>
      <property xmi:type='DI:Property' key='font' value='SansSerif,plain,11'/>
      <property xmi:type='DI:Property' key='showAttributeType' value='true'/>
      <property xmi:type='DI:Property' key='fontColor' value='#0'/>
      <property xmi:type='DI:Property' key='lineColor' value='#a5a5a5'/>
      <property xmi:type='DI:Property' key='showAttributes' value='true'/>
      <property xmi:type='DI:Property' key='showAttributeVisibility' value='true'/>
      <property xmi:type='DI:Property' key='showAttributeStatic' value='true'/>
      <semanticModel xmi:type='DI:CoreSemanticModelBridge' element='ReusableMappingComponent:OUTPUTSIGNATURE:LogicalAttributeDisplayerNode:6188bae1-e0e0-4292-8102-1cc6b7febc6e' presentation='SYMBOLIC'/>
      <size xmi:type='DI:Dimension' height='156.75' width='273.0'/>
    </contained>
    <contained xmi:type='DI:GraphNode' xmi:id='idb49966c1-28e6-4692-9367-b1c56b3b3e8c'>
      <contained xmi:type='DI:GraphNode' xmi:id='id17505327-df43-4e83-8cba-c7b98aceed8f'>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='COMPACT'/>
        <size xmi:type='DI:Dimension' height='100.0' width='100.0'/>
      </contained>
      <contained xmi:type='DI:GraphNode' xmi:id='id36c90cf4-c3e8-4eb5-8aa0-b9e763163464'>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='SYMBOLIC'/>
        <size xmi:type='DI:Dimension' height='466.0' width='272.0'/>
      </contained>
      <contained xmi:type='DI:GraphNode' xmi:id='id7ad5d27e-f31b-4c6b-9844-b1704b2d0486'>
        <anchorage xmi:type='DI:GraphConnector' xmi:id='idbe10a127-b759-4c3f-a0d4-9c05b2130598' graphEdge='id66826677-f0ca-48a8-a47c-a1d848721fd6'/>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='Port-East'/>
      </contained>
      <position xmi:type='DI:Point' x='40.0' y='0.0'/>
      <property xmi:type='DI:Property' key='font' value='SansSerif,plain,11'/>
      <property xmi:type='DI:Property' key='showAttributeType' value='true'/>
      <property xmi:type='DI:Property' key='sortAttributesAlpha' value='true'/>
      <property xmi:type='DI:Property' key='showAttributes' value='true'/>
      <property xmi:type='DI:Property' key='showStereotype' value='false'/>
      <property xmi:type='DI:Property' key='lineColor' value='#a5a5a5'/>
      <property xmi:type='DI:Property' key='showAttributeStatic' value='true'/>
      <property xmi:type='DI:Property' key='showAttributeVisibility' value='true'/>
      <property xmi:type='DI:Property' key='fontColor' value='#0'/>
      <property xmi:type='DI:Property' key='showPackage' value='false'/>
      <property xmi:type='DI:Property' key='fillColor' value='#c6d6ff'/>
      <semanticModel xmi:type='DI:CoreSemanticModelBridge' element='ReusableMappingComponent:DATASTORE:LogicalAttributeDisplayerNode:7ef2dfb0-546d-406f-a94c-7e52d6d97cd0' presentation='SYMBOLIC'/>
      <size xmi:type='DI:Dimension' height='466.0' width='272.0'/>
    </contained>
    <contained xmi:type='DI:GraphNode' xmi:id='id7452eee1-9958-4eeb-a7ad-79bf60a7f059'>
      <contained xmi:type='DI:GraphNode' xmi:id='id9c767340-2435-4d43-9bcb-6add0602d00b'>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='COMPACT'/>
        <size xmi:type='DI:Dimension' height='100.0' width='100.0'/>
      </contained>
      <contained xmi:type='DI:GraphNode' xmi:id='id92413d1b-f14d-4dac-bcda-50940ef01b7d'>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='SYMBOLIC'/>
        <size xmi:type='DI:Dimension' height='45.0' width='255.0'/>
      </contained>
      <contained xmi:type='DI:GraphNode' xmi:id='id520a85d0-e8f9-490b-af5e-79f608c93e51'>
        <anchorage xmi:type='DI:GraphConnector' xmi:id='id90b76294-efe2-4e26-9dd4-55e902967e77' graphEdge='idd1925261-2310-42ab-a5bb-9a30ef0c924d'/>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='Port-East'/>
      </contained>
      <contained xmi:type='DI:GraphNode' xmi:id='idebeffa63-f206-4837-9d02-97813e0c515f'>
        <anchorage xmi:type='DI:GraphConnector' xmi:id='id25a2473e-0bd5-4ea7-ad9b-af7e36cff1b0' graphEdge='idceb25374-fef3-4a67-a1c1-8eca0db93ec7'/>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='Port-West'/>
      </contained>
      <position xmi:type='DI:Point' x='692.0' y='210.5'/>
      <property xmi:type='DI:Property' key='font' value='SansSerif,plain,11'/>
      <property xmi:type='DI:Property' key='showAttributeType' value='true'/>
      <property xmi:type='DI:Property' key='sortAttributesAlpha' value='true'/>
      <property xmi:type='DI:Property' key='showAttributes' value='true'/>
      <property xmi:type='DI:Property' key='showStereotype' value='false'/>
      <property xmi:type='DI:Property' key='lineColor' value='#a5a5a5'/>
      <property xmi:type='DI:Property' key='showAttributeStatic' value='true'/>
      <property xmi:type='DI:Property' key='showAttributeVisibility' value='true'/>
      <property xmi:type='DI:Property' key='fontColor' value='#0'/>
      <property xmi:type='DI:Property' key='showPackage' value='false'/>
      <property xmi:type='DI:Property' key='fillColor' value='#c6d6ff'/>
      <semanticModel xmi:type='DI:CoreSemanticModelBridge' element='ReusableMappingComponent:EXPRESSION:LogicalAttributeDisplayerNode:69cf53ea-2251-47d0-bd32-2621561bb3f9' presentation='SYMBOLIC'/>
      <size xmi:type='DI:Dimension' height='45.0' width='255.0'/>
    </contained>
    <contained xmi:type='DI:GraphNode' xmi:id='id6906b661-1732-4263-ac7d-f238f31344db'>
      <contained xmi:type='DI:GraphNode' xmi:id='idef7eb066-30ba-4635-9b20-dfdc490da5c2'>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='COMPACT'/>
        <size xmi:type='DI:Dimension' height='100.0' width='100.0'/>
      </contained>
      <contained xmi:type='DI:GraphNode' xmi:id='id336f91cb-fe24-4783-98fc-53d0c8618cd2'>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='SYMBOLIC'/>
        <size xmi:type='DI:Dimension' height='47.0' width='210.0'/>
      </contained>
      <contained xmi:type='DI:GraphNode' xmi:id='id7def48e3-ddc1-4dbe-97c7-a1ab9d927c4c'>
        <anchorage xmi:type='DI:GraphConnector' xmi:id='id88fb7cf5-4d1b-4cc6-834a-af58579cda12' graphEdge='idceb25374-fef3-4a67-a1c1-8eca0db93ec7'/>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='Port-East'/>
      </contained>
      <contained xmi:type='DI:GraphNode' xmi:id='idf583f980-ebb5-4041-9bb0-fd3e2e4d0c39'>
        <anchorage xmi:type='DI:GraphConnector' xmi:id='idc5b669b9-9934-42be-b7de-cbe42d4df1a8' graphEdge='id80621b8a-b8c1-4940-a6aa-12e5605ba7d9'/>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='Port-West'/>
      </contained>
      <position xmi:type='DI:Point' x='442.0' y='209.5'/>
      <property xmi:type='DI:Property' key='fillColor' value='#c6d6ff'/>
      <property xmi:type='DI:Property' key='fontColor' value='#0'/>
      <property xmi:type='DI:Property' key='showStereotype' value='false'/>
      <property xmi:type='DI:Property' key='font' value='SansSerif,plain,11'/>
      <property xmi:type='DI:Property' key='showPackage' value='false'/>
      <property xmi:type='DI:Property' key='sortAttributesAlpha' value='true'/>
      <property xmi:type='DI:Property' key='showAttributeStatic' value='true'/>
      <property xmi:type='DI:Property' key='showAttributeVisibility' value='true'/>
      <property xmi:type='DI:Property' key='lineColor' value='#a5a5a5'/>
      <property xmi:type='DI:Property' key='showAttributes' value='true'/>
      <property xmi:type='DI:Property' key='showAttributeType' value='true'/>
      <semanticModel xmi:type='DI:CoreSemanticModelBridge' element='ReusableMappingComponent:EXPRESSION:LogicalAttributeDisplayerNode:b60960ae-3159-45c4-8b23-de669431cba0' presentation='SYMBOLIC'/>
      <size xmi:type='DI:Dimension' height='47.0' width='210.0'/>
    </contained>
    <contained xmi:type='DI:GraphNode' xmi:id='id131af4c3-641d-4eca-a74d-13e4decb0589'>
      <contained xmi:type='DI:GraphNode' xmi:id='id9340f3f4-cd19-4e69-9dfb-11a4ad8447bc'>
        <anchorage xmi:type='DI:GraphConnector' xmi:id='idd34fa226-effd-4777-a950-7a8191e5a690' graphEdge='id80621b8a-b8c1-4940-a6aa-12e5605ba7d9'/>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='Port-East'/>
      </contained>
      <contained xmi:type='DI:GraphNode' xmi:id='ida996aba0-8ccf-47d6-9d45-f44e5e87eb2e'>
        <anchorage xmi:type='DI:GraphConnector' xmi:id='idc09caea5-44b4-48df-8c97-6c9547c77a1e' graphEdge='id66826677-f0ca-48a8-a47c-a1d848721fd6'/>
        <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='Port-West'/>
      </contained>
      <position xmi:type='DI:Point' x='352.0' y='217.0'/>
      <property xmi:type='DI:Property' key='isStacked' value='false'/>
      <property xmi:type='DI:Property' key='lineColor' value='#a5a5a5'/>
      <property xmi:type='DI:Property' key='showPackage' value='false'/>
      <property xmi:type='DI:Property' key='showStereotype' value='false'/>
      <semanticModel xmi:type='DI:CoreSemanticModelBridge' element='ReusableMappingComponent:FILTER:LogicalIconicNode:feb5995a-e4de-4c13-8651-1cf6c9e70b02'/>
      <size xmi:type='DI:Dimension' height='50.0' width='50.0'/>
    </contained>
    <contained xmi:type='DI:GraphEdge' xmi:id='id80621b8a-b8c1-4940-a6aa-12e5605ba7d9' anchor='idd34fa226-effd-4777-a950-7a8191e5a690 idc5b669b9-9934-42be-b7de-cbe42d4df1a8'>
      <semanticModel xmi:type='DI:CoreSemanticModelBridge' element='ReusableMappingComponent:EDGE:LogicalSimpleEdge:feb5995a-e4de-4c13-8651-1cf6c9e70b02->b60960ae-3159-45c4-8b23-de669431cba0'/>
      <waypoint xmi:type='DI:Point' x='399.0' y='233.0'/>
      <waypoint xmi:type='DI:Point' x='443.0' y='233.0'/>
    </contained>
    <contained xmi:type='DI:GraphEdge' xmi:id='idceb25374-fef3-4a67-a1c1-8eca0db93ec7' anchor='id88fb7cf5-4d1b-4cc6-834a-af58579cda12 id25a2473e-0bd5-4ea7-ad9b-af7e36cff1b0'>
      <semanticModel xmi:type='DI:CoreSemanticModelBridge' element='ReusableMappingComponent:EDGE:LogicalSimpleEdge:b60960ae-3159-45c4-8b23-de669431cba0->69cf53ea-2251-47d0-bd32-2621561bb3f9'/>
      <waypoint xmi:type='DI:Point' x='651.0' y='233.0'/>
      <waypoint xmi:type='DI:Point' x='693.0' y='233.0'/>
    </contained>
    <contained xmi:type='DI:GraphEdge' xmi:id='idd1925261-2310-42ab-a5bb-9a30ef0c924d' anchor='id90b76294-efe2-4e26-9dd4-55e902967e77 id6756f971-c3b5-4194-b528-29ed840a18ed'>
      <semanticModel xmi:type='DI:CoreSemanticModelBridge' element='ReusableMappingComponent:EDGE:LogicalSimpleEdge:69cf53ea-2251-47d0-bd32-2621561bb3f9->6188bae1-e0e0-4292-8102-1cc6b7febc6e'/>
      <waypoint xmi:type='DI:Point' x='946.0' y='233.0'/>
      <waypoint xmi:type='DI:Point' x='988.0' y='236.625'/>
    </contained>
    <contained xmi:type='DI:GraphEdge' xmi:id='id66826677-f0ca-48a8-a47c-a1d848721fd6' anchor='idbe10a127-b759-4c3f-a0d4-9c05b2130598 idc09caea5-44b4-48df-8c97-6c9547c77a1e'>
      <semanticModel xmi:type='DI:CoreSemanticModelBridge' element='ReusableMappingComponent:EDGE:LogicalSimpleEdge:7ef2dfb0-546d-406f-a94c-7e52d6d97cd0->feb5995a-e4de-4c13-8651-1cf6c9e70b02'/>
      <waypoint xmi:type='DI:Point' x='311.0' y='233.0'/>
      <waypoint xmi:type='DI:Point' x='355.0' y='233.0'/>
    </contained>
    <property xmi:type='DI:Property' key='maxShapeWidth' value='200'/>
    <property xmi:type='DI:Property' key='EdgeCrossingType' value='0'/>
    <property xmi:type='DI:Property' key='alignmentRulersColor' value='#99d9ea'/>
    <property xmi:type='DI:Property' key='PageOrientation' value='1'/>
    <property xmi:type='DI:Property' key='showAlignmentRulers' value='false'/>
    <property xmi:type='DI:Property' key='gridSize' value='15'/>
    <property xmi:type='DI:Property' key='minLayoutDistance' value='40'/>
    <property xmi:type='DI:Property' key='ContainerLayoutStyle' value='2'/>
    <property xmi:type='DI:Property' key='showGrid' value='false'/>
    <property xmi:type='DI:Property' key='maxEntriesInShape' value='10'/>
    <property xmi:type='DI:Property' key='DiagramLayoutStyle' value='2'/>
    <property xmi:type='DI:Property' key='snapToGrid' value='true'/>
    <property xmi:type='DI:Property' key='PaperOrientation' value='Portrait'/>
    <property xmi:type='DI:Property' key='PrintAreaX' value='0.0'/>
    <property xmi:type='DI:Property' key='PrintAreaY' value='0.0'/>
    <property xmi:type='DI:Property' key='PrintAreaWidth' value='0.0'/>
    <property xmi:type='DI:Property' key='PrintAreaHeight' value='0.0'/>
    <semanticModel xmi:type='DI:SimpleSemanticModelBridge' typeInfo='etl_reusablemap_logical'/>
  </DI:Diagram>
</xmi:XMI>
```

  - odi_map_reference **1** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Extract ACCOUNTS.1]: adapter_intf_type IDataStore; adapter_name ODI; qualified_name TRADE_DATA.ACCOUNT; ref_count 1; ref_guid 67d7276e-1652-4312-8028-47bdbac717c0
  - odi_map_reference **10** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Extract ACCOUNTS.10]: adapter_intf_type IColumn; adapter_name ODI; fco_qualified_name IDataStore; qualified_name ACCOUNT_NAME; ref_count 1; ref_guid e93f1e07-8c57-4c95-a4e1-df5a7abc1273
  - odi_map_reference **11** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Extract ACCOUNTS.11]: adapter_intf_type IColumn; adapter_name ODI; fco_qualified_name IDataStore; qualified_name ACCOUNT_TAX_STATUS; ref_count 1; ref_guid 60a493fb-a0d4-409b-848c-c49d21a8132c
  - odi_map_reference **12** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Extract ACCOUNTS.12]: adapter_intf_type IDataType; adapter_name ODI; qualified_name GENERIC_SQL.VARCHAR; ref_count 4; ref_guid c4671d7c-520c-3f20-8f99-e3120b324199
  - odi_map_reference **13** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Extract ACCOUNTS.13]: adapter_intf_type IDataType; adapter_name ODI; qualified_name GENERIC_SQL.DATE; ref_count 1; ref_guid 778c70a2-86f3-36a2-b966-bbb7439c9d42
  - odi_map_reference **14** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Extract ACCOUNTS.14]: adapter_intf_type IDataType; adapter_name ODI; qualified_name ORACLE.VARCHAR2; ref_count 2; ref_guid 74b492d3-896b-3501-8964-73b42bae1d5b
  - odi_map_reference **15** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Extract ACCOUNTS.15]: adapter_intf_type IDataType; adapter_name ODI; qualified_name ORACLE.DATE; ref_count 1; ref_guid c1de72a8-5caf-32af-a6bc-c222507c062a
  - odi_map_reference **16** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Extract ACCOUNTS.16]: adapter_intf_type IDataType; adapter_name ODI; qualified_name GENERIC_SQL.NUMERIC; ref_count 4; ref_guid edd5b382-152b-3d84-91fd-8b379be72da3
  - odi_map_reference **17** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Extract ACCOUNTS.17]: adapter_intf_type IDataType; adapter_name ODI; qualified_name ORACLE.NUMBER; ref_count 4; ref_guid f7eaeb1b-18e7-3e49-b3eb-9aeddd509428
  - odi_map_reference **2** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Extract ACCOUNTS.2]: adapter_intf_type IDataStore; adapter_name ODI; qualified_name TRADE_DATA.SEC; ref_count 1; ref_guid 35fe8f34-9498-41a9-96ac-7f8e5e7b7ee9
  - odi_map_reference **3** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Extract ACCOUNTS.3]: adapter_intf_type IDataStore; adapter_name ODI; qualified_name TRADE_DATA.ACCOUNT; ref_count 1; ref_guid 1b1e169a-133d-49e9-8247-fc1c9d9d1567
  - odi_map_reference **4** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Extract ACCOUNTS.4]: adapter_intf_type IDataStore; adapter_name ODI; qualified_name TRADE_DATA.CUSTOMER; ref_count 8; ref_guid 2ab4c362-4288-4c9a-a62c-9a88c3a2ccc1
  - odi_map_reference **5** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Extract ACCOUNTS.5]: adapter_intf_type IColumn; adapter_name ODI; fco_qualified_name IDataStore; qualified_name ACTION_TYPE; ref_count 1; ref_guid 470ff9ad-fe2b-4aa6-9b41-776b50de3146
  - odi_map_reference **6** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Extract ACCOUNTS.6]: adapter_intf_type IColumn; adapter_name ODI; fco_qualified_name IDataStore; qualified_name ACCOUNT_ID; ref_count 1; ref_guid d7ddfdfe-dbc3-47f6-92e4-3ad96f8b82c1
  - odi_map_reference **7** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Extract ACCOUNTS.7]: adapter_intf_type IColumn; adapter_name ODI; fco_qualified_name IDataStore; qualified_name ACTION_TS; ref_count 1; ref_guid 3df5e375-5cbc-4c92-9de5-a6de7bdfca05
  - odi_map_reference **8** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Extract ACCOUNTS.8]: adapter_intf_type IColumn; adapter_name ODI; fco_qualified_name IDataStore; qualified_name BROKER_ID; ref_count 1; ref_guid 00e7fc82-296d-4b07-a446-c94f4ac904fb
  - odi_map_reference **9** [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Extract ACCOUNTS.9]: adapter_intf_type IColumn; adapter_name ODI; fco_qualified_name IDataStore; qualified_name CUSTOMER_ID; ref_count 1; ref_guid c4e22515-3439-40f1-8cf1-3e5f30eb2006

### What it uses or runs

- Extract ACCOUNTS reads_datastore CUSTOMER [kb:odi-sample::odi_datastore::TRADE_DATA.CUSTOMER]
  - odi_datastore **CUSTOMER** [kb:odi-sample::odi_datastore::TRADE_DATA.CUSTOMER]: file_first_row 1; file_format D; file_sep_field \u007c; file_sep_row \u000A; ind_file_pos_auto 1; ind_jrn 0; ind_show 1; ind_ws 0; res_name CUSTOMER; table_alias CUS; table_name CUSTOMER; table_type T; ws_entity_name Customer; ws_name WSCustomer
    - odi_column **ACCOUNT_ID** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.ACCOUNT_ID]: bytes 11; check_flow 0; check_stat 0; col_mandatory 0; col_name ACCOUNT_ID; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 11; pos 26; source_dt NUMBER
    - odi_column **ACCOUNT_NAME** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.ACCOUNT_NAME]: bytes 50; check_flow 0; check_stat 0; col_heading CA_NAME; col_mandatory 0; col_name ACCOUNT_NAME; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 50; pos 25; source_dt VARCHAR2
    - odi_column **ACCOUNT_TAX_STATUS** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.ACCOUNT_TAX_STATUS]: check_flow 0; check_stat 0; col_mandatory 0; col_name ACCOUNT_TAX_STATUS; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 1; pos 27; source_dt NUMBER
    - odi_column **ACTION_TS** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.ACTION_TS]: bytes 50; check_flow 0; check_stat 0; col_heading ActionTS; col_mandatory 0; col_name ACTION_TS; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; pos 2; source_dt DATE
    - odi_column **ACTION_TYPE** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.ACTION_TYPE]: bytes 9; check_flow 0; check_stat 0; col_heading ActionType; col_mandatory 0; col_name ACTION_TYPE; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 9; pos 1; source_dt VARCHAR2
    - odi_column **ADLINE1** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.ADLINE1]: bytes 80; check_flow 0; check_stat 0; col_heading ADLINE1; col_mandatory 0; col_name ADLINE1; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 80; pos 11; source_dt VARCHAR2
    - odi_column **ADLINE2** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.ADLINE2]: bytes 80; check_flow 0; check_stat 0; col_heading ADLINE2; col_mandatory 0; col_name ADLINE2; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 80; pos 12; source_dt VARCHAR2
    - odi_column **BROKER_ID** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.BROKER_ID]: bytes 11; check_flow 0; check_stat 0; col_heading CA_B_ID; col_mandatory 0; col_name BROKER_ID; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 11; pos 24; source_dt NUMBER
    - odi_column **CITY** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.CITY]: bytes 25; check_flow 0; check_stat 0; col_heading CITY; col_mandatory 0; col_name CITY; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 50; pos 14; source_dt VARCHAR2
    - odi_column **COUNTRY** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.COUNTRY]: bytes 24; check_flow 0; check_stat 0; col_heading COUNTRY; col_mandatory 0; col_name COUNTRY; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 50; pos 16; source_dt VARCHAR2
    - odi_column **CUSTOMER_ID** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.CUSTOMER_ID]: bytes 11; check_flow 0; check_stat 0; col_heading ID; col_mandatory 0; col_name CUSTOMER_ID; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 11; pos 3; source_dt NUMBER
    - odi_column **CUST_TAX_ID** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.CUST_TAX_ID]: bytes 20; check_flow 0; check_stat 0; col_heading TAX_ID; col_mandatory 0; col_name CUST_TAX_ID; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 20; pos 4; source_dt VARCHAR2
    - odi_column **DOB** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.DOB]: bytes 50; check_flow 0; check_stat 0; col_heading DOB; col_mandatory 0; col_name DOB; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; pos 7; source_dt DATE
    - odi_column **EMAIL1** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.EMAIL1]: bytes 50; check_flow 0; check_stat 0; col_heading PRIM_EMAIL; col_mandatory 0; col_name EMAIL1; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 50; pos 17; source_dt VARCHAR2
    - odi_column **EMAIL2** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.EMAIL2]: bytes 50; check_flow 0; check_stat 0; col_heading ALT_EMAIL; col_mandatory 0; col_name EMAIL2; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 50; pos 18; source_dt VARCHAR2
    - odi_column **FIRST_NAME** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.FIRST_NAME]: bytes 25; check_flow 0; check_stat 0; col_heading C_F_NAME; col_mandatory 0; col_name FIRST_NAME; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 50; pos 8; source_dt VARCHAR2
    - odi_column **GENDER** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.GENDER]: bytes 1; check_flow 0; check_stat 0; col_heading GNDR; col_mandatory 0; col_name GENDER; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 1; pos 5; source_dt VARCHAR2
    - odi_column **LAST_NAME** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.LAST_NAME]: bytes 20; check_flow 0; check_stat 0; col_heading C_L_NAME; col_mandatory 0; col_name LAST_NAME; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 50; pos 10; source_dt VARCHAR2
    - odi_column **LOCAL_TAX_RATE** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.LOCAL_TAX_RATE]: bytes 4; check_flow 0; check_stat 0; col_heading LCL_TAX_ID; col_mandatory 0; col_name LOCAL_TAX_RATE; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 4; pos 22; source_dt VARCHAR2
    - odi_column **MIDDLE_NAME** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.MIDDLE_NAME]: bytes 1; check_flow 0; check_stat 0; col_heading C_M_NAME; col_mandatory 0; col_name MIDDLE_NAME; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 50; pos 9; source_dt VARCHAR2
    - odi_column **NATIONAL_TAX_RATE** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.NATIONAL_TAX_RATE]: bytes 4; check_flow 0; check_stat 0; col_heading NAT_TAX_ID; col_mandatory 0; col_name NATIONAL_TAX_RATE; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 4; pos 23; source_dt VARCHAR2
    - odi_column **PHONE1** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.PHONE1]: bytes 50; check_flow 0; check_stat 0; col_heading PHONE1; col_mandatory 0; col_name PHONE1; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 50; pos 19; source_dt VARCHAR2
    - odi_column **PHONE2** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.PHONE2]: bytes 50; check_flow 0; check_stat 0; col_heading PHONE2; col_mandatory 0; col_name PHONE2; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 50; pos 20; source_dt VARCHAR2
    - odi_column **PHONE3** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.PHONE3]: bytes 50; check_flow 0; check_stat 0; col_heading PHONE3; col_mandatory 0; col_name PHONE3; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 50; pos 21; source_dt VARCHAR2
    - odi_column **STATE** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.STATE]: bytes 20; check_flow 0; check_stat 0; col_heading STATE; col_mandatory 0; col_name STATE; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 50; pos 15; source_dt VARCHAR2
    - odi_column **TIER** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.TIER]: bytes 1; check_flow 0; check_stat 0; col_heading TIER; col_mandatory 0; col_name TIER; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 1; pos 6; source_dt NUMBER
    - odi_column **ZIPCODE** [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.ZIPCODE]: bytes 12; check_flow 0; check_stat 0; col_heading ZIPCODE; col_mandatory 0; col_name ZIPCODE; col_null_if_err 0; ind_write 1; ind_ws_insert 1; ind_ws_select 1; ind_ws_update 1; longc 50; pos 13; source_dt VARCHAR2

### Where each target column comes from

- `ACCOUNT_DESC` [kb:odi-sample::tcol::EDW.ACCOUNT_D.ACCOUNT_DESC]: ACCOUNT_NAME [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_DESC#3] with `CUS.ACCOUNT_NAME` ← ACCOUNT_NAME [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_DESC#4] ← ACCOUNT_NAME [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_DESC#5]
- `ACCOUNT_ID` [kb:odi-sample::tcol::EDW.ACCOUNT_D.ACCOUNT_ID]: ACCOUNT_ID [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_ID#3] with `CUS.ACCOUNT_ID` ← ACCOUNT_ID [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_ID#4] ← ACCOUNT_ID [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_ID#5]
- `EFFECTIVE_DATE` [kb:odi-sample::tcol::EDW.ACCOUNT_D.EFFECTIVE_DATE]: ACTION_TS [kb:odi-sample::hop::EDW.ACCOUNT_D.EFFECTIVE_DATE#3] with `CUS.ACTION_TS` ← ACTION_TS [kb:odi-sample::hop::EDW.ACCOUNT_D.EFFECTIVE_DATE#4] ← ACTION_TS [kb:odi-sample::hop::EDW.ACCOUNT_D.EFFECTIVE_DATE#5]
- `STATUS` [kb:odi-sample::tcol::EDW.ACCOUNT_D.STATUS]: CURRENT_ACCOUNT_STATUS [kb:odi-sample::hop::EDW.ACCOUNT_D.STATUS#3] with `GET_CURRENT_ACCOUNT_STATUS.CURRENT_ACCOUNT_STATUS` ← CURRENT_ACCOUNT_STATUS [kb:odi-sample::hop::EDW.ACCOUNT_D.STATUS#4] ← ACCOUNT_ID [kb:odi-sample::hop::EDW.ACCOUNT_D.STATUS#5] ← ACTION_TS [kb:odi-sample::hop::EDW.ACCOUNT_D.STATUS#7] ← ACCOUNT_STATUS [kb:odi-sample::hop::EDW.ACCOUNT_D.STATUS#9] ← ACTION_TYPE [kb:odi-sample::hop::EDW.ACCOUNT_D.STATUS#10] ← ACCOUNT_ID [kb:odi-sample::hop::EDW.ACCOUNT_D.STATUS#6] ← ACTION_TS [kb:odi-sample::hop::EDW.ACCOUNT_D.STATUS#8] ← ACTION_TYPE [kb:odi-sample::hop::EDW.ACCOUNT_D.STATUS#11]
- `TAX_STATUS` [kb:odi-sample::tcol::EDW.ACCOUNT_D.TAX_STATUS]: ACCOUNT_TAX_STATUS [kb:odi-sample::hop::EDW.ACCOUNT_D.TAX_STATUS#3] with `CUS.ACCOUNT_TAX_STATUS` ← ACCOUNT_TAX_STATUS [kb:odi-sample::hop::EDW.ACCOUNT_D.TAX_STATUS#4] ← ACCOUNT_TAX_STATUS [kb:odi-sample::hop::EDW.ACCOUNT_D.TAX_STATUS#5]
## Open questions

### Q1. What do the user functions GET_BATCH_ID(), GET_EXPIRATION_DATE() and GET_CURRENT_IND() return?
Why it matters: they fill BATCH_ID, EXPIRATION_DATE and IS_CURRENT of ACCOUNT_D [kb:odi-sample::odi_mapping::JUMP.EDW Loads.Load ACCOUNT_D], and the export holds no user function.
How to get the answer: export the user functions of the project JUMP into supplied/, or the ODI team describes them.
Answer:

