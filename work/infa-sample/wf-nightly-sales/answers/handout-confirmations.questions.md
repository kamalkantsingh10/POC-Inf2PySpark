## Open questions

### Q1. Line L0009 (DIM_CUSTOMER.EMAIL from m_LEGACY_ADDRESS_NORMALIZE): how many occurrences of EMAIL does the normalizer load?
Why it matters: later steps build the code for this column from the handout line [kb:infa-sample::tcol::SALES_DW.DIM_CUSTOMER.EMAIL], which says one row per occurrence [answer:handout#Q2].
How to get the answer: the group owner (their response in supplied/handout-response.md).
Answer:

### Q2. Line L0010 (DIM_CUSTOMER.CUSTOMER_ID from m_LEGACY_ADDRESS_NORMALIZE): is it right that PKG_AUDIT.LOG_ROW returns CUSTOMER_ID unchanged?
Why it matters: the value passes through the procedure [kb:infa-sample::port::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.SP_AUDIT.CUSTOMER_ID]; the group owner was not sure and named the DBA team.
How to get the answer: the DBA team, who own PKG_AUDIT.
Answer:
