## Open questions

### Q1. Should m_ORPHAN_EXPORT be migrated with DIM_CUSTOMER?
Why it matters: it loads DIM_CUSTOMER [kb:infa-sample::mapping::SALES_DW.m_ORPHAN_EXPORT] but no workflow of the export runs it [kb:infa-sample::entity::SALES_DW.DIM_CUSTOMER], so it may be dead code or run from elsewhere.
How to get the answer: the owner of the SALES_DW workflows says whether and how it runs.
Answer:
