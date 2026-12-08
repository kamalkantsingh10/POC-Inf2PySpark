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
