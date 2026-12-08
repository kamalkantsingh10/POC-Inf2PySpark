Status: draft, not reviewed

## Mapping Load ACCOUNT_D [kb:odi-sample::odi_mapping::JUMP.EDW Loads.Load ACCOUNT_D]

*TEST RUN on the public ODI sample (Story 5.5), rewritten in the table layout of decision D115.*

### Overview

| Mapping | Reads | Writes | Run by |
|---|---|---|---|
| `Load ACCOUNT_D` [kb:odi-sample::odi_mapping::JUMP.EDW Loads.Load ACCOUNT_D] | `CUSTOMER`, model `TRADE_DATA` [kb:odi-sample::odi_datastore::TRADE_DATA.CUSTOMER], through the reusable mapping `Extract ACCOUNTS` [kb:odi-sample::odi_mapping::JUMP.EDW Loads.Extract ACCOUNTS] (component `EXTRACT_ACCOUNTS` [kb:odi-sample::odi_component::JUMP.EDW Loads.Load ACCOUNT_D.EXTRACT_ACCOUNTS]) | `ACCOUNT_D`, model `EDW` [kb:odi-sample::odi_datastore::EDW.ACCOUNT_D] | no package or load plan of the export runs it [kb:odi-sample::entity::EDW.ACCOUNT_D] |

### Targets

| Target | Keys | Load strategy | Runs |
|---|---|---|---|
| `ACCOUNT_D` [kb:odi-sample::odi_datastore::EDW.ACCOUNT_D] | `ACCOUNT_KEY` [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_KEY.KEY_INDICATOR] | `IKM Oracle Insert` [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.5] with `TRUNCATE_TARGET_TABLE` `true` [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.KM_PROCEDURE_OPTIONS.TRUNCATE_TARGET_TABLE] and `CREATE_TARGET_TABLE` `true` [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.KM_PROCEDURE_OPTIONS.CREATE_TARGET_TABLE]: the table is created when it does not exist, emptied, and every row inserted. The options the export does not list keep the module's defaults, which the export does not hold. | no package or load plan of the export runs it [kb:odi-sample::entity::EDW.ACCOUNT_D] |

### Source columns

All are read by the datastore component `CUS` [kb:odi-sample::odi_component::JUMP.EDW Loads.Extract ACCOUNTS.CUS] of `Extract ACCOUNTS`.

| Source column | Type | Key | Used for |
|---|---|---|---|
| `CUSTOMER.ACCOUNT_ID` [kb:odi-sample::scol::TRADE_DATA.CUSTOMER.ACCOUNT_ID] | `NUMBER(11)` [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.ACCOUNT_ID] | | L0002; partition key of `GET_CURRENT_ACCOUNT_STATUS` (EXPR-2), so L0008 |
| `CUSTOMER.ACCOUNT_NAME` [kb:odi-sample::scol::TRADE_DATA.CUSTOMER.ACCOUNT_NAME] | `VARCHAR2(50)` [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.ACCOUNT_NAME] | | L0001 |
| `CUSTOMER.ACCOUNT_TAX_STATUS` [kb:odi-sample::scol::TRADE_DATA.CUSTOMER.ACCOUNT_TAX_STATUS] | `NUMBER(1)` [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.ACCOUNT_TAX_STATUS] | | L0009 |
| `CUSTOMER.ACTION_TS` [kb:odi-sample::scol::TRADE_DATA.CUSTOMER.ACTION_TS] | `DATE` [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.ACTION_TS] | | L0005; order key of `GET_CURRENT_ACCOUNT_STATUS` (EXPR-2), so L0008 |
| `CUSTOMER.ACTION_TYPE` [kb:odi-sample::scol::TRADE_DATA.CUSTOMER.ACTION_TYPE] | `VARCHAR2(9)` [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.ACTION_TYPE] | | filter `FILTER` of `Extract ACCOUNTS` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.FILTER.FILTER_CONDITION.1]; L0008 through `GET_ACCOUNT_STATUS` (EXPR-1); filter `FILTER` of `Load ACCOUNT_D`, through `ACCOUNT_STATUS` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.FILTER.FILTER_CONDITION.1] |
| `CUSTOMER.BROKER_ID` [kb:odi-sample::scol::TRADE_DATA.CUSTOMER.BROKER_ID] | `NUMBER(11)` [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.BROKER_ID] | | read, not used: it reaches the output signature of `Extract ACCOUNTS` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.BROKER_ID.1], which `Load ACCOUNT_D` does not take further |
| `CUSTOMER.CUSTOMER_ID` [kb:odi-sample::scol::TRADE_DATA.CUSTOMER.CUSTOMER_ID] | `NUMBER(11)` [kb:odi-sample::odi_column::TRADE_DATA.CUSTOMER.CUSTOMER_ID] | | read, not used: as `BROKER_ID` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE.INPUT1.CUSTOMER_ID.1] |

### How the sources are read

| Source | Filter | Join | Join type | Knowledge module |
|---|---|---|---|---|
| `CUS` [kb:odi-sample::odi_component::JUMP.EDW Loads.Extract ACCOUNTS.CUS]: `TRADE_DATA.CUSTOMER` | `CUS.ACTION_TYPE in ('NEW','ADDACCT','CLOSEACCT')` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.FILTER.FILTER_CONDITION.1] | none | — | `XKM Oracle Extract` [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.10] on [kb:odi-sample::odi_physical_node::JUMP.EDW Loads.Load ACCOUNT_D.Physical.SOURCE_GROUP.Trade_Data_UNIT.CUS_ACCOUNTS] |

No SQL override: ODI generates the query from the components.

### Lookups

None.

### Row logic, in flow order

| # | Component | Type | Rule |
|---|---|---|---|
| 1 | `CUS` [kb:odi-sample::odi_component::JUMP.EDW Loads.Extract ACCOUNTS.CUS] | Datastore (in `Extract ACCOUNTS`) | reads `TRADE_DATA.CUSTOMER` |
| 2 | `FILTER` [kb:odi-sample::odi_component::JUMP.EDW Loads.Extract ACCOUNTS.FILTER] | Filter (in `Extract ACCOUNTS`) | `CUS.ACTION_TYPE in ('NEW','ADDACCT','CLOSEACCT')` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.FILTER.FILTER_CONDITION.1] |
| 3 | `GET_ACCOUNT_STATUS` [kb:odi-sample::odi_component::JUMP.EDW Loads.Extract ACCOUNTS.GET_ACCOUNT_STATUS] | Expression (in `Extract ACCOUNTS`) | `ACCOUNT_STATUS` = EXPR-1 |
| 4 | `GET_CURRENT_ACCOUNT_STATUS` [kb:odi-sample::odi_component::JUMP.EDW Loads.Extract ACCOUNTS.GET_CURRENT_ACCOUNT_STATUS] | Expression (in `Extract ACCOUNTS`) | `CURRENT_ACCOUNT_STATUS` = EXPR-2: one value per `ACCOUNT_ID`, the last by `ACTION_TS` |
| 5 | `OUTPUTSIGNATURE` [kb:odi-sample::odi_component::JUMP.EDW Loads.Extract ACCOUNTS.OUTPUTSIGNATURE] | Output signature | what `Extract ACCOUNTS` hands to `Load ACCOUNT_D` |
| 6 | `FILTER` [kb:odi-sample::odi_component::JUMP.EDW Loads.Load ACCOUNT_D.FILTER] | Filter (in `Load ACCOUNT_D`) | `EXTRACT_ACCOUNTS.ACCOUNT_STATUS in ('New Customer','New Account')` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.FILTER.FILTER_CONDITION.1] |
| 7 | loading | Knowledge module | `LKM SQL to Oracle (Built-In)` [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.3] on [kb:odi-sample::odi_physical_node::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.FILTER_AP] |
| 8 | `ACCOUNT_D` [kb:odi-sample::odi_component::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D] | Target, integration | `IKM Oracle Insert` [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.5] on [kb:odi-sample::odi_physical_node::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D] |

The filters and expressions run with the component knowledge modules `XKM SQL Filter` [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.6], `XKM SQL Expression` [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.9] and `XKM Oracle Output Signature` [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.7].

**EXPR-1**, `ACCOUNT_STATUS` of `GET_ACCOUNT_STATUS` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.GET_ACCOUNT_STATUS.OUTPUT1.ACCOUNT_STATUS.1]:

```sql
CASE CUS.ACTION_TYPE
WHEN 'NEW' THEN 'New Customer'
WHEN 'ADDACCT' THEN 'New Account'
WHEN 'CLOSEACCT' THEN 'Close Account'
END

```

**EXPR-2**, `CURRENT_ACCOUNT_STATUS` of `GET_CURRENT_ACCOUNT_STATUS` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Extract ACCOUNTS.GET_CURRENT_ACCOUNT_STATUS.OUTPUT1.CURRENT_ACCOUNT_STATUS.1]:

```sql
LAST_VALUE(GET_ACCOUNT_STATUS.ACCOUNT_STATUS) over 
(PARTITION BY CUS.ACCOUNT_ID ORDER BY CUS.ACTION_TS ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING)
```

### Target columns

| Line | Target column | Kind | Source columns | Through | Rule | Description | Nulls and defaults | Also depends on |
|---|---|---|---|---|---|---|---|---|
| L0001 | `ACCOUNT_DESC` [kb:odi-sample::tcol::EDW.ACCOUNT_D.ACCOUNT_DESC] | direct | `CUSTOMER.ACCOUNT_NAME` | | `EXTRACT_ACCOUNTS.ACCOUNT_NAME` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_DESC.1] |
| L0002 | `ACCOUNT_ID` [kb:odi-sample::tcol::EDW.ACCOUNT_D.ACCOUNT_ID] | direct | `CUSTOMER.ACCOUNT_ID` | | `EXTRACT_ACCOUNTS.ACCOUNT_ID` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_ID.1] |
| L0003 | `ACCOUNT_KEY` [kb:odi-sample::tcol::EDW.ACCOUNT_D.ACCOUNT_KEY] | sequence | — | sequence `:JUMP.ACCOUNT_KEY` [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.23] | `:JUMP.ACCOUNT_KEY_NEXTVAL` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_KEY.1] [answer:groups#Q1] | A new number for each row written, from the sequence :JUMP.ACCOUNT_KEY; see F1. | never empty: a new sequence number for every row | sequence: :JUMP.ACCOUNT_KEY \| filter: CUSTOMER.ACTION_TYPE in NEW, ADDACCT, CLOSEACCT (FILTER of Extract ACCOUNTS) \| filter: ACCOUNT_STATUS in New Customer, New Account (FILTER of Load ACCOUNT_D) |
| L0004 | `BATCH_ID` [kb:odi-sample::tcol::EDW.ACCOUNT_D.BATCH_ID] | expression | — | user function `GET_BATCH_ID` [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.29] | `GET_BATCH_ID()` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.BATCH_ID.1]: see groups Q2 [answer:groups#Q2] | The id of the current run, from the user function GET_BATCH_ID (answer to Q2 of groups.md). | never empty: the id of the current run (groups Q2) | function: GET_BATCH_ID \| filter: CUSTOMER.ACTION_TYPE in NEW, ADDACCT, CLOSEACCT (FILTER of Extract ACCOUNTS) \| filter: ACCOUNT_STATUS in New Customer, New Account (FILTER of Load ACCOUNT_D) |
| L0005 | `EFFECTIVE_DATE` [kb:odi-sample::tcol::EDW.ACCOUNT_D.EFFECTIVE_DATE] | direct | `CUSTOMER.ACTION_TS` | | `EXTRACT_ACCOUNTS.ACTION_TS` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.EFFECTIVE_DATE.1] |
| L0006 | `EXPIRATION_DATE` [kb:odi-sample::tcol::EDW.ACCOUNT_D.EXPIRATION_DATE] | expression | — | user function `GET_EXPIRATION_DATE` [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.27] | `GET_EXPIRATION_DATE()` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.EXPIRATION_DATE.1]: see groups Q2 [answer:groups#Q2] | Always 9999-12-31, from the user function GET_EXPIRATION_DATE (answer to Q2 of groups.md); see F2. | never empty: always 9999-12-31 (groups Q2) | function: GET_EXPIRATION_DATE \| filter: CUSTOMER.ACTION_TYPE in NEW, ADDACCT, CLOSEACCT (FILTER of Extract ACCOUNTS) \| filter: ACCOUNT_STATUS in New Customer, New Account (FILTER of Load ACCOUNT_D) |
| L0007 | `IS_CURRENT` [kb:odi-sample::tcol::EDW.ACCOUNT_D.IS_CURRENT] | expression | — | user function `GET_CURRENT_IND` [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.25] | `GET_CURRENT_IND()` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.IS_CURRENT.1]: see groups Q2 [answer:groups#Q2] | Always Y, from the user function GET_CURRENT_IND (answer to Q2 of groups.md); see F2. | never empty: always 'Y' (groups Q2) | function: GET_CURRENT_IND \| filter: CUSTOMER.ACTION_TYPE in NEW, ADDACCT, CLOSEACCT (FILTER of Extract ACCOUNTS) \| filter: ACCOUNT_STATUS in New Customer, New Account (FILTER of Load ACCOUNT_D) |
| L0008 | `STATUS` [kb:odi-sample::tcol::EDW.ACCOUNT_D.STATUS] | expression | `CUSTOMER.ACTION_TYPE`, `CUSTOMER.ACCOUNT_ID`, `CUSTOMER.ACTION_TS` | `GET_ACCOUNT_STATUS` > `GET_CURRENT_ACCOUNT_STATUS` > `ACCOUNT_D` | EXPR-3 on `CURRENT_ACCOUNT_STATUS` (EXPR-2), which is built from `ACCOUNT_STATUS` (EXPR-1) | Active when the account's latest action, by time, was a new customer or a new account; otherwise Inactive. | never empty: the CASE gives 'Inactive' for any other value, an empty one included | other: the last ACCOUNT_STATUS by CUSTOMER.ACTION_TS for each CUSTOMER.ACCOUNT_ID (GET_CURRENT_ACCOUNT_STATUS) \| filter: CUSTOMER.ACTION_TYPE in NEW, ADDACCT, CLOSEACCT (FILTER of Extract ACCOUNTS) \| filter: ACCOUNT_STATUS in New Customer, New Account (FILTER of Load ACCOUNT_D) |
| L0009 | `TAX_STATUS` [kb:odi-sample::tcol::EDW.ACCOUNT_D.TAX_STATUS] | direct | `CUSTOMER.ACCOUNT_TAX_STATUS` | | `EXTRACT_ACCOUNTS.ACCOUNT_TAX_STATUS` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.TAX_STATUS.1] |

**EXPR-3**, `STATUS` of `ACCOUNT_D` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.STATUS.1]:

```sql
CASE
WHEN EXTRACT_ACCOUNTS.CURRENT_ACCOUNT_STATUS like 'New%'
THEN 'Active'
ELSE 'Inactive'
END
```

### Variables

None.

### Parameters

None: no ODI variable is used.
## Findings for the owner

Behaviour the export shows completely, which needs your decision before it is rebuilt (keep it, change it, or decide in the design).

### F1. Every run gives each account a new key
Kind: rerun-unsafe, likely-defect
Lines: L0003
What happens: `ACCOUNT_D` is loaded by `IKM Oracle Insert` [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.5] with `TRUNCATE_TARGET_TABLE` `true` [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.KM_PROCEDURE_OPTIONS.TRUNCATE_TARGET_TABLE]: it is emptied on every run, and every row then gets a new `ACCOUNT_KEY` [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_KEY.KEY_INDICATOR] from the sequence `:JUMP.ACCOUNT_KEY` [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.23].
Why it matters: the same account gets a different key on each run, so any table that stores `ACCOUNT_KEY` (a fact's foreign key) no longer matches after the next run. The new code must not copy this as it is: either keys are kept per `ACCOUNT_ID` across runs, or it is confirmed that nothing stores them.
Verdict: (recorded in step 3, from your response)

### F2. The history columns keep no history
Kind: conflict
Lines: L0005, L0006, L0007
What happens: `ACCOUNT_D` has the columns of a history-keeping dimension, `EFFECTIVE_DATE` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.EFFECTIVE_DATE.1], `EXPIRATION_DATE` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.EXPIRATION_DATE.1] and `IS_CURRENT` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.IS_CURRENT.1], but it is emptied and reloaded on every run [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.KM_PROCEDURE_OPTIONS.TRUNCATE_TARGET_TABLE], and the user functions behind the last two return `9999-12-31` and `'Y'` [answer:groups#Q2].
Why it matters: after each run every row is current and never expires, whatever happened to the account before. The new code must either do the same, a plain reload, or keep history, which the mapping does not do today.
Verdict: (recorded in step 3, from your response)
## Open questions

The sequence `:JUMP.ACCOUNT_KEY` and the user functions `GET_BATCH_ID()`, `GET_EXPIRATION_DATE()` and `GET_CURRENT_IND()` are dependencies the export lacks: they are asked about in groups.md (Q1 and Q2).
