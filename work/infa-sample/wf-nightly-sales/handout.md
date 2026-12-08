Status: draft, not reviewed

# Source-to-target handout: group wf-nightly-sales

*Written by the build standing in for Mary (`migration-handout`), test run on the public sample (Story 3.8). For the owner of the workflows to check: for each target column, where its value comes from and the logic that fills it. The lines are also in `handout.csv`, by line id.*

The workflow `wf_NIGHTLY_SALES` [kb:infa-sample::workflow::SALES_DW.wf_NIGHTLY_SALES] also runs `s_m_FACT_INVOICE` [kb:infa-sample::session::SALES_DW.s_m_FACT_INVOICE]; its mapping is not in the export and is left out of this group [answer:groups#Q1].
## Mapping m_DIM_CUSTOMER [kb:infa-sample::mapping::SALES_DW.m_DIM_CUSTOMER]

### Overview

| Mapping | Reads | Writes | Run by |
|---|---|---|---|
| `m_DIM_CUSTOMER` [kb:infa-sample::mapping::SALES_DW.m_DIM_CUSTOMER] | `CUSTOMERS`, database `CRM_ORA` [kb:infa-sample::source::SALES_DW.CRM_ORA.CUSTOMERS] | `DIM_CUSTOMER` [kb:infa-sample::target::SALES_DW.DIM_CUSTOMER] | session `s_m_DIM_CUSTOMER` [kb:infa-sample::session::SALES_DW.s_m_DIM_CUSTOMER], workflow `wf_NIGHTLY_SALES` [kb:infa-sample::workflow::SALES_DW.wf_NIGHTLY_SALES] |

### Targets

| Target | Keys | Load strategy | Runs |
|---|---|---|---|
| `DIM_CUSTOMER` [kb:infa-sample::target::SALES_DW.DIM_CUSTOMER] | `CUSTOMER_KEY` [kb:infa-sample::target_field::SALES_DW.DIM_CUSTOMER.CUSTOMER_KEY] | truncated, then every row inserted: truncate target table `YES` [kb:infa-sample::attribute::SALES_DW.s_m_DIM_CUSTOMER.DIM_CUSTOMER.Truncate target table option], treat source rows as `Insert` [kb:infa-sample::attribute::SALES_DW.s_m_DIM_CUSTOMER.Treat source rows as] | on demand [kb:infa-sample::schedule::SALES_DW.wf_NIGHTLY_SALES.Scheduler], first after `Start` [kb:infa-sample::workflow_link::SALES_DW.wf_NIGHTLY_SALES.Start.s_m_DIM_CUSTOMER] |

### Source columns

| Source column | Type | Key | Used for |
|---|---|---|---|
| `CUSTOMERS.COUNTRY_CODE` [kb:infa-sample::scol::SALES_DW.CRM_ORA.CUSTOMERS.COUNTRY_CODE] | `varchar2(2)` [kb:infa-sample::source_field::SALES_DW.CRM_ORA.CUSTOMERS.COUNTRY_CODE] | | lookup key of `LKP_COUNTRIES` [kb:infa-sample::connector::SALES_DW.m_DIM_CUSTOMER.FIL_HAS_EMAIL.COUNTRY_CODE.LKP_COUNTRIES.IN_COUNTRY_CODE]: L0005, L0006 |
| `CUSTOMERS.CREATED_DT` [kb:infa-sample::scol::SALES_DW.CRM_ORA.CUSTOMERS.CREATED_DT] | `varchar2(10)` [kb:infa-sample::source_field::SALES_DW.CRM_ORA.CUSTOMERS.CREATED_DT] | | L0008 |
| `CUSTOMERS.CUSTOMER_ID` [kb:infa-sample::scol::SALES_DW.CRM_ORA.CUSTOMERS.CUSTOMER_ID] | `number(10,0)` [kb:infa-sample::source_field::SALES_DW.CRM_ORA.CUSTOMERS.CUSTOMER_ID] | primary | L0002; sort key of `SRT_BY_ID` [kb:infa-sample::port_attribute::SALES_DW.m_DIM_CUSTOMER.SRT_BY_ID.CUSTOMER_ID.Sort Key] |
| `CUSTOMERS.EMAIL` [kb:infa-sample::scol::SALES_DW.CRM_ORA.CUSTOMERS.EMAIL] | `varchar2(100)` [kb:infa-sample::source_field::SALES_DW.CRM_ORA.CUSTOMERS.EMAIL] | | L0004; filter `FIL_HAS_EMAIL` [kb:infa-sample::transformation_attribute::SALES_DW.m_DIM_CUSTOMER.FIL_HAS_EMAIL.Filter Condition] |
| `CUSTOMERS.FIRST_NAME` [kb:infa-sample::scol::SALES_DW.CRM_ORA.CUSTOMERS.FIRST_NAME] | `varchar2(50)` [kb:infa-sample::source_field::SALES_DW.CRM_ORA.CUSTOMERS.FIRST_NAME] | | L0003 |
| `CUSTOMERS.LAST_NAME` [kb:infa-sample::scol::SALES_DW.CRM_ORA.CUSTOMERS.LAST_NAME] | `varchar2(50)` [kb:infa-sample::source_field::SALES_DW.CRM_ORA.CUSTOMERS.LAST_NAME] | | L0003 |
| `CUSTOMERS.STATUS` [kb:infa-sample::scol::SALES_DW.CRM_ORA.CUSTOMERS.STATUS] | `varchar2(1)` [kb:infa-sample::source_field::SALES_DW.CRM_ORA.CUSTOMERS.STATUS] | | L0007; source filter of `SQ_CUSTOMERS` [kb:infa-sample::transformation_attribute::SALES_DW.m_DIM_CUSTOMER.SQ_CUSTOMERS.Source Filter] |

### How the sources are read

| Source qualifier | Reads | SQL override | Source filter | Join | Distinct | Sorted ports |
|---|---|---|---|---|---|---|
| `SQ_CUSTOMERS` [kb:infa-sample::transformation::SALES_DW.m_DIM_CUSTOMER.SQ_CUSTOMERS] | `CUSTOMERS` | none: the generated query | `CUSTOMERS.STATUS IN ('A','I','P')` [kb:infa-sample::transformation_attribute::SALES_DW.m_DIM_CUSTOMER.SQ_CUSTOMERS.Source Filter] | none | `NO` [kb:infa-sample::transformation_attribute::SALES_DW.m_DIM_CUSTOMER.SQ_CUSTOMERS.Select Distinct] | `0` [kb:infa-sample::transformation_attribute::SALES_DW.m_DIM_CUSTOMER.SQ_CUSTOMERS.Number Of Sorted Ports] |

### Lookups

| Lookup | Table (connection) | Condition | Returns | On multiple match | Lookup SQL override | Cache | Feeds lines |
|---|---|---|---|---|---|---|---|---|
| `LKP_COUNTRIES` [kb:infa-sample::transformation::SALES_DW.m_DIM_CUSTOMER.LKP_COUNTRIES], connected, input `IN_COUNTRY_CODE` from `COUNTRY_CODE` [kb:infa-sample::connector::SALES_DW.m_DIM_CUSTOMER.FIL_HAS_EMAIL.COUNTRY_CODE.LKP_COUNTRIES.IN_COUNTRY_CODE] | `COUNTRIES` [kb:infa-sample::transformation_attribute::SALES_DW.m_DIM_CUSTOMER.LKP_COUNTRIES.Lookup table name] (`REF_ORA` [kb:infa-sample::transformation_attribute::SALES_DW.m_DIM_CUSTOMER.LKP_COUNTRIES.Connection Information]), source type `Database` [kb:infa-sample::transformation_attribute::SALES_DW.m_DIM_CUSTOMER.LKP_COUNTRIES.Source Type] | `COUNTRY_CODE = IN_COUNTRY_CODE` [kb:infa-sample::transformation_attribute::SALES_DW.m_DIM_CUSTOMER.LKP_COUNTRIES.Lookup condition] | `COUNTRY_NAME` [kb:infa-sample::port::SALES_DW.m_DIM_CUSTOMER.LKP_COUNTRIES.COUNTRY_NAME], `REGION` [kb:infa-sample::port::SALES_DW.m_DIM_CUSTOMER.LKP_COUNTRIES.REGION] | `Use First Value` [kb:infa-sample::transformation_attribute::SALES_DW.m_DIM_CUSTOMER.LKP_COUNTRIES.Lookup policy on multiple match] | none | enabled `YES` [kb:infa-sample::transformation_attribute::SALES_DW.m_DIM_CUSTOMER.LKP_COUNTRIES.Lookup caching enabled], dynamic `NO` [kb:infa-sample::transformation_attribute::SALES_DW.m_DIM_CUSTOMER.LKP_COUNTRIES.Dynamic Lookup Cache] | L0005, L0006 |

### Row logic, in flow order

| # | Transformation | Type | Rule |
|---|---|---|---|
| 1 | `SQ_CUSTOMERS` [kb:infa-sample::transformation::SALES_DW.m_DIM_CUSTOMER.SQ_CUSTOMERS] | Source Qualifier | the source filter above |
| 2 | `FIL_HAS_EMAIL` [kb:infa-sample::transformation::SALES_DW.m_DIM_CUSTOMER.FIL_HAS_EMAIL] | Filter | `NOT ISNULL(EMAIL) AND LENGTH(EMAIL) > 3` [kb:infa-sample::transformation_attribute::SALES_DW.m_DIM_CUSTOMER.FIL_HAS_EMAIL.Filter Condition] |
| 3 | `SRT_BY_ID` [kb:infa-sample::transformation::SALES_DW.m_DIM_CUSTOMER.SRT_BY_ID] | Sorter | `CUSTOMER_ID` [kb:infa-sample::port_attribute::SALES_DW.m_DIM_CUSTOMER.SRT_BY_ID.CUSTOMER_ID.Sort Key], `Ascending` [kb:infa-sample::port_attribute::SALES_DW.m_DIM_CUSTOMER.SRT_BY_ID.CUSTOMER_ID.Sort Direction]; distinct `NO` [kb:infa-sample::transformation_attribute::SALES_DW.m_DIM_CUSTOMER.SRT_BY_ID.Distinct] |
| — | update strategy | — | None: the mapping has no update strategy transformation [kb:infa-sample::mapping::SALES_DW.m_DIM_CUSTOMER]; what the session does with rows that already exist is described in the as-is (step 5) |

### Target columns

| Line | Target column | Kind | Source columns | Through | Rule | Description | Nulls and defaults | Also depends on |
|---|---|---|---|---|---|---|---|---|
| L0001 | `CUSTOMER_KEY` [kb:infa-sample::tcol::SALES_DW.DIM_CUSTOMER.CUSTOMER_KEY] | sequence | — | `SEQ_CUSTOMER_KEY` [kb:infa-sample::port::SALES_DW.m_DIM_CUSTOMER.SEQ_CUSTOMER_KEY.NEXTVAL] | next value; Start Value `1` [kb:infa-sample::transformation_attribute::SALES_DW.m_DIM_CUSTOMER.SEQ_CUSTOMER_KEY.Start Value], Increment By `1` [kb:infa-sample::transformation_attribute::SALES_DW.m_DIM_CUSTOMER.SEQ_CUSTOMER_KEY.Increment By], Cycle `NO` [kb:infa-sample::transformation_attribute::SALES_DW.m_DIM_CUSTOMER.SEQ_CUSTOMER_KEY.Cycle] | A new number for each row written, counting up from 1. | sequence: SEQ_CUSTOMER_KEY \| source filter: CUSTOMERS.STATUS IN ('A','I','P') (SQ_CUSTOMERS) \| filter: CUSTOMERS.EMAIL not null and longer than 3 (FIL_HAS_EMAIL) \| sort: CUSTOMERS.CUSTOMER_ID (SRT_BY_ID) |
| L0002 | `CUSTOMER_ID` [kb:infa-sample::tcol::SALES_DW.DIM_CUSTOMER.CUSTOMER_ID] | direct | `CUSTOMERS.CUSTOMER_ID` | | as is [kb:infa-sample::port::SALES_DW.m_DIM_CUSTOMER.EXP_CLEAN.CUSTOMER_ID] | The customer's id, copied unchanged. | source filter: CUSTOMERS.STATUS IN ('A','I','P') (SQ_CUSTOMERS) \| filter: CUSTOMERS.EMAIL not null and longer than 3 (FIL_HAS_EMAIL) \| sort: CUSTOMERS.CUSTOMER_ID (SRT_BY_ID) |
| L0003 | `FULL_NAME` [kb:infa-sample::tcol::SALES_DW.DIM_CUSTOMER.FULL_NAME] | expression | `CUSTOMERS.FIRST_NAME`, `CUSTOMERS.LAST_NAME` | `EXP_CLEAN` | `IIF(ISNULL(v_FIRST), v_LAST, v_FIRST || ' ' || v_LAST)` [kb:infa-sample::port::SALES_DW.m_DIM_CUSTOMER.EXP_CLEAN.FULL_NAME] | The first and last name, each without surrounding spaces, joined by one space; the last name alone when there is no first name. | source filter: CUSTOMERS.STATUS IN ('A','I','P') (SQ_CUSTOMERS) \| filter: CUSTOMERS.EMAIL not null and longer than 3 (FIL_HAS_EMAIL) \| sort: CUSTOMERS.CUSTOMER_ID (SRT_BY_ID) |
| L0004 | `EMAIL` [kb:infa-sample::tcol::SALES_DW.DIM_CUSTOMER.EMAIL] | expression | `CUSTOMERS.EMAIL` | `EXP_CLEAN` | `LOWER(LTRIM(RTRIM(EMAIL_IN)))` [kb:infa-sample::port::SALES_DW.m_DIM_CUSTOMER.EXP_CLEAN.EMAIL] | The e-mail address without surrounding spaces, in lower case. | source filter: CUSTOMERS.STATUS IN ('A','I','P') (SQ_CUSTOMERS) \| filter: CUSTOMERS.EMAIL not null and longer than 3 (FIL_HAS_EMAIL) \| sort: CUSTOMERS.CUSTOMER_ID (SRT_BY_ID) |
| L0005 | `COUNTRY_NAME` [kb:infa-sample::tcol::SALES_DW.DIM_CUSTOMER.COUNTRY_NAME] | lookup | `CUSTOMERS.COUNTRY_CODE` | `LKP_COUNTRIES` | lookup `LKP_COUNTRIES`, returns `COUNTRY_NAME` [kb:infa-sample::port::SALES_DW.m_DIM_CUSTOMER.LKP_COUNTRIES.COUNTRY_NAME] | The name of the customer's country, looked up in COUNTRIES by the country code; when several rows match, the first one. | lookup: COUNTRIES.COUNTRY_NAME (LKP_COUNTRIES) \| lookup key: CUSTOMERS.COUNTRY_CODE = COUNTRIES.COUNTRY_CODE \| source filter: CUSTOMERS.STATUS IN ('A','I','P') (SQ_CUSTOMERS) \| filter: CUSTOMERS.EMAIL not null and longer than 3 (FIL_HAS_EMAIL) \| sort: CUSTOMERS.CUSTOMER_ID (SRT_BY_ID) |
| L0006 | `REGION` [kb:infa-sample::tcol::SALES_DW.DIM_CUSTOMER.REGION] | lookup | `CUSTOMERS.COUNTRY_CODE` | `LKP_COUNTRIES` | lookup `LKP_COUNTRIES`, returns `REGION` [kb:infa-sample::port::SALES_DW.m_DIM_CUSTOMER.LKP_COUNTRIES.REGION] | The region of the customer's country, looked up in COUNTRIES by the country code; when several rows match, the first one. | lookup: COUNTRIES.REGION (LKP_COUNTRIES) \| lookup key: CUSTOMERS.COUNTRY_CODE = COUNTRIES.COUNTRY_CODE \| source filter: CUSTOMERS.STATUS IN ('A','I','P') (SQ_CUSTOMERS) \| filter: CUSTOMERS.EMAIL not null and longer than 3 (FIL_HAS_EMAIL) \| sort: CUSTOMERS.CUSTOMER_ID (SRT_BY_ID) |
| L0007 | `STATUS_DESC` [kb:infa-sample::tcol::SALES_DW.DIM_CUSTOMER.STATUS_DESC] | expression | `CUSTOMERS.STATUS` | `exp_STATUS_DESC` (reusable) [kb:infa-sample::transformation::SALES_DW.exp_STATUS_DESC] | `DECODE(STATUS_IN, 'A', 'Active', 'I', 'Inactive', 'P', 'Pending', 'Unknown')` [kb:infa-sample::port::SALES_DW.exp_STATUS_DESC.STATUS_DESC] | The status spelled out: A becomes Active, I Inactive, P Pending, anything else Unknown. | source filter: CUSTOMERS.STATUS IN ('A','I','P') (SQ_CUSTOMERS) \| filter: CUSTOMERS.EMAIL not null and longer than 3 (FIL_HAS_EMAIL) \| sort: CUSTOMERS.CUSTOMER_ID (SRT_BY_ID) |
| L0008 | `CREATED_DATE` [kb:infa-sample::tcol::SALES_DW.DIM_CUSTOMER.CREATED_DATE] | expression | `CUSTOMERS.CREATED_DT` | `EXP_CLEAN` | `TO_DATE(CREATED_DT, 'YYYY-MM-DD')` [kb:infa-sample::port::SALES_DW.m_DIM_CUSTOMER.EXP_CLEAN.CREATED_DATE] | The creation date, turned from text written YYYY-MM-DD into a date. | source filter: CUSTOMERS.STATUS IN ('A','I','P') (SQ_CUSTOMERS) \| filter: CUSTOMERS.EMAIL not null and longer than 3 (FIL_HAS_EMAIL) \| sort: CUSTOMERS.CUSTOMER_ID (SRT_BY_ID) |

### Variables

| Variable | In | Expression |
|---|---|---|
| `v_FIRST` | `EXP_CLEAN` | `LTRIM(RTRIM(FIRST_NAME))` [kb:infa-sample::port::SALES_DW.m_DIM_CUSTOMER.EXP_CLEAN.v_FIRST] |
| `v_LAST` | `EXP_CLEAN` | `LTRIM(RTRIM(LAST_NAME))` [kb:infa-sample::port::SALES_DW.m_DIM_CUSTOMER.EXP_CLEAN.v_LAST] |

### Parameters

| Parameter | Default | Value at run | Used by |
|---|---|---|---|
| `$$DEFAULT_COUNTRY` [kb:infa-sample::mapping_variable::SALES_DW.m_DIM_CUSTOMER.$$DEFAULT_COUNTRY] | `AU` | not used | no expression of the mapping uses it |
## Mapping m_FACT_ORDER_DAILY [kb:infa-sample::mapping::SALES_DW.m_FACT_ORDER_DAILY]

### Overview

| Mapping | Reads | Writes | Run by |
|---|---|---|---|
| `m_FACT_ORDER_DAILY` [kb:infa-sample::mapping::SALES_DW.m_FACT_ORDER_DAILY] | `ORDERS` [kb:infa-sample::source::SALES_DW.ERP_ORA.ORDERS] and `ORDER_LINES` [kb:infa-sample::source::SALES_DW.ERP_ORA.ORDER_LINES], database `ERP_ORA`; `CUSTOMERS`, database `CRM_ORA` [kb:infa-sample::source::SALES_DW.CRM_ORA.CUSTOMERS] | `FACT_ORDER_DAILY` [kb:infa-sample::target::SALES_DW.FACT_ORDER_DAILY], `FACT_ORDER_DAILY_CANCELLED` [kb:infa-sample::target::SALES_DW.FACT_ORDER_DAILY_CANCELLED] | session `s_m_FACT_ORDER_DAILY` [kb:infa-sample::session::SALES_DW.s_m_FACT_ORDER_DAILY], workflow `wf_NIGHTLY_SALES` [kb:infa-sample::workflow::SALES_DW.wf_NIGHTLY_SALES] |

### Targets

| Target | Keys | Load strategy | Runs |
|---|---|---|---|
| `FACT_ORDER_DAILY` [kb:infa-sample::target::SALES_DW.FACT_ORDER_DAILY] | `CUSTOMER_ID`, `ORDER_DATE` [kb:infa-sample::target_field::SALES_DW.FACT_ORDER_DAILY.CUSTOMER_ID] [kb:infa-sample::target_field::SALES_DW.FACT_ORDER_DAILY.ORDER_DATE] | treat source rows as `Data driven` [kb:infa-sample::attribute::SALES_DW.s_m_FACT_ORDER_DAILY.Treat source rows as]: every row flagged `DD_INSERT` by `UPD_INSERT` [kb:infa-sample::transformation_attribute::SALES_DW.m_FACT_ORDER_DAILY.UPD_INSERT.Update Strategy Expression]; no truncate | on demand [kb:infa-sample::schedule::SALES_DW.wf_NIGHTLY_SALES.Scheduler], after `s_m_DIM_CUSTOMER` succeeds [kb:infa-sample::workflow_link::SALES_DW.wf_NIGHTLY_SALES.s_m_DIM_CUSTOMER.s_m_FACT_ORDER_DAILY] |
| `FACT_ORDER_DAILY_CANCELLED` [kb:infa-sample::target::SALES_DW.FACT_ORDER_DAILY_CANCELLED] | `CUSTOMER_ID`, `ORDER_DATE` [kb:infa-sample::target_field::SALES_DW.FACT_ORDER_DAILY_CANCELLED.CUSTOMER_ID] [kb:infa-sample::target_field::SALES_DW.FACT_ORDER_DAILY_CANCELLED.ORDER_DATE] | treat source rows as `Data driven` [kb:infa-sample::attribute::SALES_DW.s_m_FACT_ORDER_DAILY.Treat source rows as], with no update strategy on this path [kb:infa-sample::transformation_group::SALES_DW.m_FACT_ORDER_DAILY.RTR_STATUS.CANCELLED]; no truncate | as `FACT_ORDER_DAILY` |

### Source columns

| Source column | Type | Key | Used for |
|---|---|---|---|
| `ORDERS.CURRENCY` [kb:infa-sample::scol::SALES_DW.ERP_ORA.ORDERS.CURRENCY] | `varchar2(3)` [kb:infa-sample::source_field::SALES_DW.ERP_ORA.ORDERS.CURRENCY] | | L0013, L0018 |
| `ORDERS.CUSTOMER_ID` [kb:infa-sample::scol::SALES_DW.ERP_ORA.ORDERS.CUSTOMER_ID] | `number(10,0)` [kb:infa-sample::source_field::SALES_DW.ERP_ORA.ORDERS.CUSTOMER_ID] | foreign | L0012, L0017; join `JNR_ORDER_CUSTOMER` [kb:infa-sample::transformation_attribute::SALES_DW.m_FACT_ORDER_DAILY.JNR_ORDER_CUSTOMER.Join Condition]; group by `AGG_DAILY` [kb:infa-sample::port::SALES_DW.m_FACT_ORDER_DAILY.AGG_DAILY.CUSTOMER_ID] |
| `ORDERS.ORDER_DATE` [kb:infa-sample::scol::SALES_DW.ERP_ORA.ORDERS.ORDER_DATE] | `date` [kb:infa-sample::source_field::SALES_DW.ERP_ORA.ORDERS.ORDER_DATE] | | L0011, L0016; source filter of `SQ_ORDERS` [kb:infa-sample::transformation_attribute::SALES_DW.m_FACT_ORDER_DAILY.SQ_ORDERS.Source Filter]; group by `AGG_DAILY` [kb:infa-sample::port::SALES_DW.m_FACT_ORDER_DAILY.AGG_DAILY.ORDER_DATE] |
| `ORDERS.ORDER_ID` [kb:infa-sample::scol::SALES_DW.ERP_ORA.ORDERS.ORDER_ID] | `number(12,0)` [kb:infa-sample::source_field::SALES_DW.ERP_ORA.ORDERS.ORDER_ID] | primary | L0014, L0019; join of `SQ_ORDERS` [kb:infa-sample::transformation_attribute::SALES_DW.m_FACT_ORDER_DAILY.SQ_ORDERS.User Defined Join] |
| `ORDERS.STATUS` [kb:infa-sample::scol::SALES_DW.ERP_ORA.ORDERS.STATUS] | `varchar2(10)` [kb:infa-sample::source_field::SALES_DW.ERP_ORA.ORDERS.STATUS] | | router `RTR_STATUS` [kb:infa-sample::transformation_group::SALES_DW.m_FACT_ORDER_DAILY.RTR_STATUS.CANCELLED] |
| `ORDER_LINES.LINE_ID` [kb:infa-sample::scol::SALES_DW.ERP_ORA.ORDER_LINES.LINE_ID] | `number(12,0)` [kb:infa-sample::source_field::SALES_DW.ERP_ORA.ORDER_LINES.LINE_ID] | primary | read, not used: it stops at `SQ_ORDERS` [kb:infa-sample::connector::SALES_DW.m_FACT_ORDER_DAILY.ORDER_LINES.LINE_ID.SQ_ORDERS.LINE_ID] |
| `ORDER_LINES.ORDER_ID` [kb:infa-sample::scol::SALES_DW.ERP_ORA.ORDER_LINES.ORDER_ID] | `number(12,0)` [kb:infa-sample::source_field::SALES_DW.ERP_ORA.ORDER_LINES.ORDER_ID] | foreign | join of `SQ_ORDERS` [kb:infa-sample::transformation_attribute::SALES_DW.m_FACT_ORDER_DAILY.SQ_ORDERS.User Defined Join] |
| `ORDER_LINES.QTY` [kb:infa-sample::scol::SALES_DW.ERP_ORA.ORDER_LINES.QTY] | `number(8,0)` [kb:infa-sample::source_field::SALES_DW.ERP_ORA.ORDER_LINES.QTY] | | L0015, L0020 |
| `ORDER_LINES.UNIT_PRICE` [kb:infa-sample::scol::SALES_DW.ERP_ORA.ORDER_LINES.UNIT_PRICE] | `number(12,2)` [kb:infa-sample::source_field::SALES_DW.ERP_ORA.ORDER_LINES.UNIT_PRICE] | | L0015, L0020 |
| `CUSTOMERS.CUSTOMER_ID` [kb:infa-sample::scol::SALES_DW.CRM_ORA.CUSTOMERS.CUSTOMER_ID] | `number(10,0)` [kb:infa-sample::source_field::SALES_DW.CRM_ORA.CUSTOMERS.CUSTOMER_ID] | primary | join `JNR_ORDER_CUSTOMER`, as `CUSTOMER_ID1` [kb:infa-sample::connector::SALES_DW.m_FACT_ORDER_DAILY.SQ_CUSTOMERS.CUSTOMER_ID.JNR_ORDER_CUSTOMER.CUSTOMER_ID1] |
| `CUSTOMERS.COUNTRY_CODE` [kb:infa-sample::scol::SALES_DW.CRM_ORA.CUSTOMERS.COUNTRY_CODE] | `varchar2(2)` [kb:infa-sample::source_field::SALES_DW.CRM_ORA.CUSTOMERS.COUNTRY_CODE] | | read, not used: it stops at `JNR_ORDER_CUSTOMER` [kb:infa-sample::connector::SALES_DW.m_FACT_ORDER_DAILY.SQ_CUSTOMERS.COUNTRY_CODE.JNR_ORDER_CUSTOMER.COUNTRY_CODE] |

### How the sources are read

| Source qualifier | Reads | SQL override | Source filter | Join | Distinct | Sorted ports |
|---|---|---|---|---|---|---|
| `SQ_ORDERS` [kb:infa-sample::transformation::SALES_DW.m_FACT_ORDER_DAILY.SQ_ORDERS] | `ORDERS`, `ORDER_LINES` | none: the generated query | `ORDERS.ORDER_DATE >= TO_DATE('$$LOAD_FROM','YYYY-MM-DD')` [kb:infa-sample::transformation_attribute::SALES_DW.m_FACT_ORDER_DAILY.SQ_ORDERS.Source Filter] | `ORDERS.ORDER_ID = ORDER_LINES.ORDER_ID` [kb:infa-sample::transformation_attribute::SALES_DW.m_FACT_ORDER_DAILY.SQ_ORDERS.User Defined Join] | `NO` [kb:infa-sample::transformation_attribute::SALES_DW.m_FACT_ORDER_DAILY.SQ_ORDERS.Select Distinct] | `0` [kb:infa-sample::transformation_attribute::SALES_DW.m_FACT_ORDER_DAILY.SQ_ORDERS.Number Of Sorted Ports] |
| `SQ_CUSTOMERS` [kb:infa-sample::transformation::SALES_DW.m_FACT_ORDER_DAILY.SQ_CUSTOMERS] | `CUSTOMERS` | none: the generated query | none | none | | |

### Lookups

None.

### Row logic, in flow order

| # | Transformation | Type | Rule |
|---|---|---|---|
| 1 | `SQ_ORDERS` [kb:infa-sample::transformation::SALES_DW.m_FACT_ORDER_DAILY.SQ_ORDERS] | Source Qualifier | the source filter and join above |
| 2 | `JNR_ORDER_CUSTOMER` [kb:infa-sample::transformation::SALES_DW.m_FACT_ORDER_DAILY.JNR_ORDER_CUSTOMER] | Joiner | `CUSTOMER_ID1 = CUSTOMER_ID` [kb:infa-sample::transformation_attribute::SALES_DW.m_FACT_ORDER_DAILY.JNR_ORDER_CUSTOMER.Join Condition], join type `Detail Outer Join` [kb:infa-sample::transformation_attribute::SALES_DW.m_FACT_ORDER_DAILY.JNR_ORDER_CUSTOMER.Join Type]; master: `CUSTOMERS` (`CUSTOMER_ID1` [kb:infa-sample::port_attribute::SALES_DW.m_FACT_ORDER_DAILY.JNR_ORDER_CUSTOMER.CUSTOMER_ID1.Master]) |
| 3 | `AGG_DAILY` [kb:infa-sample::transformation::SALES_DW.m_FACT_ORDER_DAILY.AGG_DAILY] | Aggregator | group by `CUSTOMER_ID` [kb:infa-sample::port::SALES_DW.m_FACT_ORDER_DAILY.AGG_DAILY.CUSTOMER_ID], `ORDER_DATE` [kb:infa-sample::port::SALES_DW.m_FACT_ORDER_DAILY.AGG_DAILY.ORDER_DATE]; sorted input `NO` [kb:infa-sample::transformation_attribute::SALES_DW.m_FACT_ORDER_DAILY.AGG_DAILY.Sorted Input] |
| 4 | `RTR_STATUS` [kb:infa-sample::transformation::SALES_DW.m_FACT_ORDER_DAILY.RTR_STATUS] | Router | group `CANCELLED`: `STATUS = 'CANCELLED'` [kb:infa-sample::transformation_group::SALES_DW.m_FACT_ORDER_DAILY.RTR_STATUS.CANCELLED], to `FACT_ORDER_DAILY_CANCELLED` |
| 5 | `RTR_STATUS` | Router | group `DEFAULT1` [kb:infa-sample::transformation_group::SALES_DW.m_FACT_ORDER_DAILY.RTR_STATUS.DEFAULT1]: every other row, to `FACT_ORDER_DAILY` through `UPD_INSERT` |
| 6 | `UPD_INSERT` [kb:infa-sample::transformation::SALES_DW.m_FACT_ORDER_DAILY.UPD_INSERT] | Update Strategy | `DD_INSERT` [kb:infa-sample::transformation_attribute::SALES_DW.m_FACT_ORDER_DAILY.UPD_INSERT.Update Strategy Expression], forward rejected rows `YES` [kb:infa-sample::transformation_attribute::SALES_DW.m_FACT_ORDER_DAILY.UPD_INSERT.Forward Rejected Rows]; only on the `FACT_ORDER_DAILY` path |

**Seen in the deep pass:** `STATUS` reaches the router through `AGG_DAILY` [kb:infa-sample::connector::SALES_DW.m_FACT_ORDER_DAILY.JNR_ORDER_CUSTOMER.STATUS.AGG_DAILY.STATUS] [kb:infa-sample::connector::SALES_DW.m_FACT_ORDER_DAILY.AGG_DAILY.STATUS.RTR_STATUS.STATUS], where it is neither a group-by port nor an aggregate [kb:infa-sample::port::SALES_DW.m_FACT_ORDER_DAILY.AGG_DAILY.STATUS]. So each customer and day is routed whole, on the `STATUS` of one of its rows: a day with cancelled and other orders is counted in one target only. See finding F1.

### Target columns

Both targets get the same five columns from `AGG_DAILY`, the first line id for `FACT_ORDER_DAILY`, the second for `FACT_ORDER_DAILY_CANCELLED`.

| Line | Target column | Kind | Source columns | Through | Rule | Description | Nulls and defaults | Also depends on |
|---|---|---|---|---|---|---|---|---|
| L0011, L0016 | `ORDER_DATE` [kb:infa-sample::tcol::SALES_DW.FACT_ORDER_DAILY.ORDER_DATE] [kb:infa-sample::tcol::SALES_DW.FACT_ORDER_DAILY_CANCELLED.ORDER_DATE] | direct | `ORDERS.ORDER_DATE` | `AGG_DAILY` | as is, a group-by port [kb:infa-sample::port::SALES_DW.m_FACT_ORDER_DAILY.AGG_DAILY.ORDER_DATE] | L0011: For days whose orders are not counted as cancelled: the order date; one row per customer and order date. L0016: For days whose orders are counted as cancelled: the order date; one row per customer and order date. | source filter: ORDERS.ORDER_DATE >= $$LOAD_FROM (SQ_ORDERS) \| join: ORDERS.ORDER_ID = ORDER_LINES.ORDER_ID (SQ_ORDERS) \| join: ORDERS.CUSTOMER_ID = CUSTOMERS.CUSTOMER_ID, detail outer (JNR_ORDER_CUSTOMER) \| group by: ORDERS.CUSTOMER_ID, ORDERS.ORDER_DATE (AGG_DAILY) \| parameter: $$LOAD_FROM \| L0011: router: ORDERS.STATUS of one row of the group not 'CANCELLED', see F1 (RTR_STATUS, DEFAULT1) \| update strategy: DD_INSERT (UPD_INSERT) \| L0016: router: ORDERS.STATUS of one row of the group = 'CANCELLED', see F1 (RTR_STATUS, CANCELLED) |
| L0012, L0017 | `CUSTOMER_ID` [kb:infa-sample::tcol::SALES_DW.FACT_ORDER_DAILY.CUSTOMER_ID] [kb:infa-sample::tcol::SALES_DW.FACT_ORDER_DAILY_CANCELLED.CUSTOMER_ID] | direct | `ORDERS.CUSTOMER_ID` | `AGG_DAILY` | as is, a group-by port [kb:infa-sample::port::SALES_DW.m_FACT_ORDER_DAILY.AGG_DAILY.CUSTOMER_ID] | L0012: For days whose orders are not counted as cancelled: the customer; one row per customer and order date. L0017: For days whose orders are counted as cancelled: the customer; one row per customer and order date. | source filter: ORDERS.ORDER_DATE >= $$LOAD_FROM (SQ_ORDERS) \| join: ORDERS.ORDER_ID = ORDER_LINES.ORDER_ID (SQ_ORDERS) \| join: ORDERS.CUSTOMER_ID = CUSTOMERS.CUSTOMER_ID, detail outer (JNR_ORDER_CUSTOMER) \| group by: ORDERS.CUSTOMER_ID, ORDERS.ORDER_DATE (AGG_DAILY) \| parameter: $$LOAD_FROM \| L0012: router: ORDERS.STATUS of one row of the group not 'CANCELLED', see F1 (RTR_STATUS, DEFAULT1) \| update strategy: DD_INSERT (UPD_INSERT) \| L0017: router: ORDERS.STATUS of one row of the group = 'CANCELLED', see F1 (RTR_STATUS, CANCELLED) |
| L0013, L0018 | `CURRENCY` [kb:infa-sample::tcol::SALES_DW.FACT_ORDER_DAILY.CURRENCY] [kb:infa-sample::tcol::SALES_DW.FACT_ORDER_DAILY_CANCELLED.CURRENCY] | aggregate | `ORDERS.CURRENCY` | `AGG_DAILY` | neither a group-by port nor an aggregate [kb:infa-sample::port::SALES_DW.m_FACT_ORDER_DAILY.AGG_DAILY.CURRENCY]: every row of a group carries the same `CURRENCY` [answer:handout#Q4] | L0013: For days whose orders are not counted as cancelled: the currency of the customer's orders that day (one currency per customer and day, answer to Q4). L0018: For days whose orders are counted as cancelled: the currency of the customer's orders that day (one currency per customer and day, answer to Q4). | source filter: ORDERS.ORDER_DATE >= $$LOAD_FROM (SQ_ORDERS) \| join: ORDERS.ORDER_ID = ORDER_LINES.ORDER_ID (SQ_ORDERS) \| join: ORDERS.CUSTOMER_ID = CUSTOMERS.CUSTOMER_ID, detail outer (JNR_ORDER_CUSTOMER) \| group by: ORDERS.CUSTOMER_ID, ORDERS.ORDER_DATE (AGG_DAILY) \| parameter: $$LOAD_FROM \| L0013: router: ORDERS.STATUS of one row of the group not 'CANCELLED', see F1 (RTR_STATUS, DEFAULT1) \| update strategy: DD_INSERT (UPD_INSERT) \| L0018: router: ORDERS.STATUS of one row of the group = 'CANCELLED', see F1 (RTR_STATUS, CANCELLED) |
| L0014, L0019 | `ORDER_COUNT` [kb:infa-sample::tcol::SALES_DW.FACT_ORDER_DAILY.ORDER_COUNT] [kb:infa-sample::tcol::SALES_DW.FACT_ORDER_DAILY_CANCELLED.ORDER_COUNT] | aggregate | `ORDERS.ORDER_ID` | `AGG_DAILY` | `COUNT(DISTINCT ORDER_ID)` [kb:infa-sample::port::SALES_DW.m_FACT_ORDER_DAILY.AGG_DAILY.ORDER_COUNT] | L0014: For days whose orders are not counted as cancelled: how many different orders the customer placed that day. L0019: For days whose orders are counted as cancelled: how many different orders the customer placed that day. | source filter: ORDERS.ORDER_DATE >= $$LOAD_FROM (SQ_ORDERS) \| join: ORDERS.ORDER_ID = ORDER_LINES.ORDER_ID (SQ_ORDERS) \| join: ORDERS.CUSTOMER_ID = CUSTOMERS.CUSTOMER_ID, detail outer (JNR_ORDER_CUSTOMER) \| group by: ORDERS.CUSTOMER_ID, ORDERS.ORDER_DATE (AGG_DAILY) \| parameter: $$LOAD_FROM \| L0014: router: ORDERS.STATUS of one row of the group not 'CANCELLED', see F1 (RTR_STATUS, DEFAULT1) \| update strategy: DD_INSERT (UPD_INSERT) \| L0019: router: ORDERS.STATUS of one row of the group = 'CANCELLED', see F1 (RTR_STATUS, CANCELLED) |
| L0015, L0020 | `GROSS_AMOUNT` [kb:infa-sample::tcol::SALES_DW.FACT_ORDER_DAILY.GROSS_AMOUNT] [kb:infa-sample::tcol::SALES_DW.FACT_ORDER_DAILY_CANCELLED.GROSS_AMOUNT] | aggregate | `ORDER_LINES.QTY`, `ORDER_LINES.UNIT_PRICE` | `AGG_DAILY` | `SUM(QTY * UNIT_PRICE)` [kb:infa-sample::port::SALES_DW.m_FACT_ORDER_DAILY.AGG_DAILY.GROSS_AMOUNT] | L0015: For days whose orders are not counted as cancelled: the sum of quantity times unit price over every order line of the customer's orders that day. L0020: For days whose orders are counted as cancelled: the sum of quantity times unit price over every order line of the customer's orders that day. | source filter: ORDERS.ORDER_DATE >= $$LOAD_FROM (SQ_ORDERS) \| join: ORDERS.ORDER_ID = ORDER_LINES.ORDER_ID (SQ_ORDERS) \| join: ORDERS.CUSTOMER_ID = CUSTOMERS.CUSTOMER_ID, detail outer (JNR_ORDER_CUSTOMER) \| group by: ORDERS.CUSTOMER_ID, ORDERS.ORDER_DATE (AGG_DAILY) \| parameter: $$LOAD_FROM \| L0015: router: ORDERS.STATUS of one row of the group not 'CANCELLED', see F1 (RTR_STATUS, DEFAULT1) \| update strategy: DD_INSERT (UPD_INSERT) \| L0020: router: ORDERS.STATUS of one row of the group = 'CANCELLED', see F1 (RTR_STATUS, CANCELLED) |

### Variables

None.

### Parameters

| Parameter | Default | Value at run | Used by |
|---|---|---|---|
| `$$LOAD_FROM` [kb:infa-sample::mapping_variable::SALES_DW.m_FACT_ORDER_DAILY.$$LOAD_FROM] | `2020-01-01` | the day before the run date, set in the session's parameter file [answer:handout#Q1] | the source filter of `SQ_ORDERS` [kb:infa-sample::transformation_attribute::SALES_DW.m_FACT_ORDER_DAILY.SQ_ORDERS.Source Filter] |
## Mapping m_LEGACY_ADDRESS_NORMALIZE [kb:infa-sample::mapping::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE]

### Overview

| Mapping | Reads | Writes | Run by |
|---|---|---|---|
| `m_LEGACY_ADDRESS_NORMALIZE` [kb:infa-sample::mapping::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE] | `CUSTOMERS`, database `CRM_ORA` [kb:infa-sample::source::SALES_DW.CRM_ORA.CUSTOMERS], through SQL-1 | `DIM_CUSTOMER` [kb:infa-sample::target::SALES_DW.DIM_CUSTOMER], two of its columns | session `s_m_LEGACY_ADDRESS_NORMALIZE` [kb:infa-sample::session::SALES_DW.s_m_LEGACY_ADDRESS_NORMALIZE], workflow `wf_NIGHTLY_SALES` [kb:infa-sample::workflow::SALES_DW.wf_NIGHTLY_SALES] |

Both this mapping and `m_DIM_CUSTOMER` write `DIM_CUSTOMER.EMAIL` and `DIM_CUSTOMER.CUSTOMER_ID`; their order in the workflow is described in the as-is (step 5).

### Targets

| Target | Keys | Load strategy | Runs |
|---|---|---|---|
| `DIM_CUSTOMER` [kb:infa-sample::target::SALES_DW.DIM_CUSTOMER] | `CUSTOMER_KEY` [kb:infa-sample::target_field::SALES_DW.DIM_CUSTOMER.CUSTOMER_KEY], which this mapping does not fill: see finding F2 | treat source rows as `Insert` [kb:infa-sample::attribute::SALES_DW.s_m_LEGACY_ADDRESS_NORMALIZE.Treat source rows as]; no truncate | on demand [kb:infa-sample::schedule::SALES_DW.wf_NIGHTLY_SALES.Scheduler], after `s_m_DIM_CUSTOMER` [kb:infa-sample::workflow_link::SALES_DW.wf_NIGHTLY_SALES.s_m_DIM_CUSTOMER.s_m_LEGACY_ADDRESS_NORMALIZE], which has truncated and loaded the table |

### Source columns

| Source column | Type | Key | Used for |
|---|---|---|---|
| `CUSTOMERS.CUSTOMER_ID` [kb:infa-sample::scol::SALES_DW.CRM_ORA.CUSTOMERS.CUSTOMER_ID] | `number(10,0)` [kb:infa-sample::source_field::SALES_DW.CRM_ORA.CUSTOMERS.CUSTOMER_ID] | primary | L0010 [kb:infa-sample::connector::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.CUSTOMERS.CUSTOMER_ID.SQ_CUSTOMERS.CUSTOMER_ID] |
| `CUSTOMERS.EMAIL` [kb:infa-sample::scol::SALES_DW.CRM_ORA.CUSTOMERS.EMAIL] | `varchar2(100)` [kb:infa-sample::source_field::SALES_DW.CRM_ORA.CUSTOMERS.EMAIL] | | L0009 [kb:infa-sample::connector::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.CUSTOMERS.EMAIL.SQ_CUSTOMERS.EMAIL] |
| `CUSTOMERS.STATUS` [kb:infa-sample::scol::SALES_DW.CRM_ORA.CUSTOMERS.STATUS] | `varchar2(1)` [kb:infa-sample::source_field::SALES_DW.CRM_ORA.CUSTOMERS.STATUS] | | in SQL-1 only, its `WHERE` |

### How the sources are read

| Source qualifier | Reads | SQL override | Source filter | Join | Distinct | Sorted ports |
|---|---|---|---|---|---|---|
| `SQ_CUSTOMERS` [kb:infa-sample::transformation::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.SQ_CUSTOMERS] | `CUSTOMERS` | SQL-1 (below): it replaces the generated query, so no source filter or join applies | — | — | | |

**SQL-1**, `Sql Query` of `SQ_CUSTOMERS` [kb:infa-sample::transformation_attribute::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.SQ_CUSTOMERS.Sql Query]:

```sql
SELECT C.CUSTOMER_ID, C.EMAIL FROM CRM.CUSTOMERS C WHERE C.STATUS = 'A'
```

### Lookups

None.

### Row logic, in flow order

| # | Transformation | Type | Rule |
|---|---|---|---|
| 1 | `SQ_CUSTOMERS` [kb:infa-sample::transformation::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.SQ_CUSTOMERS] | Source Qualifier | SQL-1 |
| 2 | `NRM_ADDRESS` [kb:infa-sample::transformation::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.NRM_ADDRESS] | Normalizer | input `EMAIL`, occurs 3 [kb:infa-sample::port::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.NRM_ADDRESS.EMAIL]: one row per occurrence [answer:handout#Q2] |
| 3 | `SP_AUDIT` [kb:infa-sample::transformation::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.SP_AUDIT] | Stored Procedure | calls `PKG_AUDIT.LOG_ROW` [kb:infa-sample::transformation_attribute::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.SP_AUDIT.Stored Procedure Name], type `Normal` [kb:infa-sample::transformation_attribute::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.SP_AUDIT.Stored Procedure Type], for each row: writes an audit row [answer:handout#Q3] [supplied:pkg_audit_log_row.sql] |
| — | update strategy | — | None: the mapping has no update strategy transformation [kb:infa-sample::mapping::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE] |

### Target columns

| Line | Target column | Kind | Source columns | Through | Rule | Description | Nulls and defaults | Also depends on |
|---|---|---|---|---|---|---|---|---|
| L0009 | `EMAIL` [kb:infa-sample::tcol::SALES_DW.DIM_CUSTOMER.EMAIL] | normalizer | `CUSTOMERS.EMAIL` | `NRM_ADDRESS` | out as `EMAIL_OUT` [kb:infa-sample::port::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.NRM_ADDRESS.EMAIL_OUT]: one row per occurrence of `EMAIL`, `EMAIL_OUT` being that occurrence [answer:handout#Q2] | The e-mail address of active customers from the legacy query, one row for each of the three e-mail occurrences the normalizer reads. | sql: CUSTOMERS.STATUS = 'A' (WHERE of SQL-1, SQ_CUSTOMERS) \| normalizer: NRM_ADDRESS |
| L0010 | `CUSTOMER_ID` [kb:infa-sample::tcol::SALES_DW.DIM_CUSTOMER.CUSTOMER_ID] | stored procedure | `CUSTOMERS.CUSTOMER_ID` | `NRM_ADDRESS` > `SP_AUDIT` | returned by `PKG_AUDIT.LOG_ROW` unchanged [kb:infa-sample::port::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.SP_AUDIT.CUSTOMER_ID] [answer:handout#Q3] [supplied:pkg_audit_log_row.sql] | The customer's id of active customers, unchanged, after the audit procedure has logged the row. | sql: CUSTOMERS.STATUS = 'A' (WHERE of SQL-1, SQ_CUSTOMERS) \| normalizer: NRM_ADDRESS \| procedure: PKG_AUDIT.LOG_ROW (SP_AUDIT) |

### Variables

None.

### Parameters

None.
## Findings for the owner

Behaviour the export shows completely, which needs your decision before it is rebuilt (keep it, change it, or decide in the design). The first draft of the handout asked this as Q5.

### F1. A customer's day is routed whole on the status of one of its rows
Kind: nondeterministic, likely-defect
Lines: L0011 to L0020 (both fact targets)
What happens: `AGG_DAILY` groups by `CUSTOMER_ID` and `ORDER_DATE`; `STATUS` passes through it as neither a group-by port nor an aggregate [kb:infa-sample::port::SALES_DW.m_FACT_ORDER_DAILY.AGG_DAILY.STATUS] [kb:infa-sample::connector::SALES_DW.m_FACT_ORDER_DAILY.JNR_ORDER_CUSTOMER.STATUS.AGG_DAILY.STATUS], so each customer and day carries the status of one of its rows; `RTR_STATUS` then sends it whole to `FACT_ORDER_DAILY_CANCELLED` when that status is `'CANCELLED'` [kb:infa-sample::transformation_group::SALES_DW.m_FACT_ORDER_DAILY.RTR_STATUS.CANCELLED], and to `FACT_ORDER_DAILY` otherwise [kb:infa-sample::transformation_group::SALES_DW.m_FACT_ORDER_DAILY.RTR_STATUS.DEFAULT1].
Why it matters: a day with both cancelled and other orders is counted whole in one table, cancelled amounts included, and which table can change from run to run. The new code cannot copy an unspecified row order: it must fix a rule, or split the orders by status before counting.
Verdict: (recorded in step 3, from your response)

### F2. The legacy mapping inserts customer rows without the table's key
Kind: conflict, likely-defect
Lines: L0009, L0010
What happens: `m_LEGACY_ADDRESS_NORMALIZE` runs after `s_m_DIM_CUSTOMER` [kb:infa-sample::workflow_link::SALES_DW.wf_NIGHTLY_SALES.s_m_DIM_CUSTOMER.s_m_LEGACY_ADDRESS_NORMALIZE] and inserts rows [kb:infa-sample::attribute::SALES_DW.s_m_LEGACY_ADDRESS_NORMALIZE.Treat source rows as] into `DIM_CUSTOMER` filling only `EMAIL` and `CUSTOMER_ID` [kb:infa-sample::connector::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.SP_AUDIT.CUSTOMER_ID.DIM_CUSTOMER.CUSTOMER_ID]; `CUSTOMER_KEY`, the primary key, is NOT NULL [kb:infa-sample::target_field::SALES_DW.DIM_CUSTOMER.CUSTOMER_KEY] and is not filled.
Why it matters: each such row breaks the key, so the database rejects it or the session fails, depending on settings the export does not show. The new code must not copy a load that cannot succeed as written: the rows should update the customers already loaded, get a key, or be dropped.
Verdict: (recorded in step 3, from your response)
## Open questions

### Q1. What value does $$LOAD_FROM take when wf_NIGHTLY_SALES runs?
Why it matters: it decides which orders are loaded [kb:infa-sample::transformation_attribute::SALES_DW.m_FACT_ORDER_DAILY.SQ_ORDERS.Source Filter], and the export has no parameter file giving it [kb:infa-sample::mapping_variable::SALES_DW.m_FACT_ORDER_DAILY.$$LOAD_FROM].
How to get the answer: supply the session's parameter file (`.prm`) into supplied/, or the owner of the workflow says how the value is set.
Answer:

### Q2. How does the normalizer NRM_ADDRESS turn the three occurrences of EMAIL into EMAIL_OUT?
Why it matters: it fills DIM_CUSTOMER.EMAIL in this mapping [kb:infa-sample::port::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.NRM_ADDRESS.EMAIL_OUT], and the extractor does not follow lineage through a normalizer, whose logic is not in its ports.
How to get the answer: the owner of the mapping describes the normalizer's settings, or a screenshot of its Normalizer tab is saved in supplied/.
Answer:

### Q3. What does the stored procedure PKG_AUDIT.LOG_ROW do with CUSTOMER_ID?
Why it matters: CUSTOMER_ID passes through it on its way to DIM_CUSTOMER [kb:infa-sample::port::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.SP_AUDIT.CUSTOMER_ID], and its code is not in the export.
How to get the answer: supply the code of PKG_AUDIT.LOG_ROW into supplied/.
Answer:

### Q4. Which row's CURRENCY does AGG_DAILY keep for each CUSTOMER_ID and ORDER_DATE?
Why it matters: CURRENCY is neither grouped nor aggregated [kb:infa-sample::port::SALES_DW.m_FACT_ORDER_DAILY.AGG_DAILY.CURRENCY], so the value written depends on the aggregator's behaviour and on the order of the rows it receives.
How to get the answer: the owner of the mapping confirms what is expected (for example, one currency per customer and day).
Answer:
