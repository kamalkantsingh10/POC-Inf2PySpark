## Open questions

### Q1. What should happen when s_m_FACT_ORDER_DAILY runs twice for the same $$LOAD_FROM?
Why it matters: every row is flagged DD_INSERT [kb:infa-sample::transformation_attribute::SALES_DW.m_FACT_ORDER_DAILY.UPD_INSERT.Update Strategy Expression], so a second run inserts the day's rows again; the design must know whether that is expected.
How to get the answer: the owner of wf_NIGHTLY_SALES.
Answer:

### Q2. Is the disabled session s_m_LEGACY_ADDRESS_NORMALIZE to be migrated?
Why it matters: its task instance is disabled [kb:infa-sample::task_instance::SALES_DW.wf_NIGHTLY_SALES.s_m_LEGACY_ADDRESS_NORMALIZE], so today it never writes DIM_CUSTOMER.
How to get the answer: the owner of wf_NIGHTLY_SALES.
Answer:
