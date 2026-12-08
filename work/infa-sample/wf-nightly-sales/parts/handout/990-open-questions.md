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
