## Open questions

### Q1. The session s_m_FACT_INVOICE runs the mapping m_FACT_INVOICE, which the export does not hold: will it be supplied, or is it left out of this group?
Why it matters: the workflow runs it [kb:infa-sample::session::SALES_DW.s_m_FACT_INVOICE], so the group's orchestration cannot be migrated whole without it, and its target cannot be described.
How to get the answer: the PowerCenter team exports `m_FACT_INVOICE` into the estate, or the Operator decides to leave it out of the phase-1 group.
Answer:

### Q2. Is m_ORPHAN_EXPORT, which also loads DIM_CUSTOMER, part of this group?
Why it matters: it writes DIM_CUSTOMER [kb:infa-sample::mapping::SALES_DW.m_ORPHAN_EXPORT] but no workflow of the export runs it, so leaving it out may drop a load, and taking it in may migrate dead code.
How to get the answer: the owner of the SALES_DW workflows says whether and how it runs.
Answer:
