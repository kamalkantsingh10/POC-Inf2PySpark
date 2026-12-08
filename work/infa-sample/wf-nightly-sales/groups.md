Status: draft, not reviewed

# Group wf-nightly-sales

*Written by the build standing in for Mary (`migration-pick-group`); the Operator's choice was made for the test run on the public sample (Story 3.7), and is marked as such.*

The group loads three entities: `DIM_CUSTOMER` [kb:infa-sample::entity::SALES_DW.DIM_CUSTOMER], `FACT_ORDER_DAILY` [kb:infa-sample::entity::SALES_DW.FACT_ORDER_DAILY] and `FACT_ORDER_DAILY_CANCELLED` [kb:infa-sample::entity::SALES_DW.FACT_ORDER_DAILY_CANCELLED].

Mappings chosen (test choice, 27 November 2026):

| Mapping | Run by session | Loads |
|---|---|---|
| `m_DIM_CUSTOMER` [kb:infa-sample::mapping::SALES_DW.m_DIM_CUSTOMER] | `s_m_DIM_CUSTOMER` [kb:infa-sample::session::SALES_DW.s_m_DIM_CUSTOMER] | `DIM_CUSTOMER` [kb:infa-sample::target::SALES_DW.DIM_CUSTOMER] |
| `m_LEGACY_ADDRESS_NORMALIZE` [kb:infa-sample::mapping::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE] | `s_m_LEGACY_ADDRESS_NORMALIZE` [kb:infa-sample::session::SALES_DW.s_m_LEGACY_ADDRESS_NORMALIZE] | `DIM_CUSTOMER` [kb:infa-sample::target::SALES_DW.DIM_CUSTOMER] |
| `m_FACT_ORDER_DAILY` [kb:infa-sample::mapping::SALES_DW.m_FACT_ORDER_DAILY] | `s_m_FACT_ORDER_DAILY` [kb:infa-sample::session::SALES_DW.s_m_FACT_ORDER_DAILY] | `FACT_ORDER_DAILY` [kb:infa-sample::target::SALES_DW.FACT_ORDER_DAILY], `FACT_ORDER_DAILY_CANCELLED` [kb:infa-sample::target::SALES_DW.FACT_ORDER_DAILY_CANCELLED] |

The three sessions are run by the workflow `wf_NIGHTLY_SALES` [kb:infa-sample::workflow::SALES_DW.wf_NIGHTLY_SALES], which also runs the command task `cmd_ARCHIVE_FILES` [kb:infa-sample::task::SALES_DW.cmd_ARCHIVE_FILES] and the decision `dec_ORDERS_LOADED` [kb:infa-sample::task::SALES_DW.wf_NIGHTLY_SALES.dec_ORDERS_LOADED].
## Not in the group

- The workflow also runs the session `s_m_FACT_INVOICE` [kb:infa-sample::session::SALES_DW.s_m_FACT_INVOICE], whose mapping `m_FACT_INVOICE` the export does not hold. It is left out of this group [answer:groups#Q1].
- `m_ORPHAN_EXPORT` [kb:infa-sample::mapping::SALES_DW.m_ORPHAN_EXPORT] also loads `DIM_CUSTOMER` [kb:infa-sample::entity::SALES_DW.DIM_CUSTOMER]; no workflow of the export runs it. It is left out of this group [answer:groups#Q2].
## Open questions

### Q1. The session s_m_FACT_INVOICE runs the mapping m_FACT_INVOICE, which the export does not hold: will it be supplied, or is it left out of this group?
Why it matters: the workflow runs it [kb:infa-sample::session::SALES_DW.s_m_FACT_INVOICE], so the group's orchestration cannot be migrated whole without it, and its target cannot be described.
How to get the answer: the PowerCenter team exports `m_FACT_INVOICE` into the estate, or the Operator decides to leave it out of the phase-1 group.
Answer:

### Q2. Is m_ORPHAN_EXPORT, which also loads DIM_CUSTOMER, part of this group?
Why it matters: it writes DIM_CUSTOMER [kb:infa-sample::mapping::SALES_DW.m_ORPHAN_EXPORT] but no workflow of the export runs it, so leaving it out may drop a load, and taking it in may migrate dead code.
How to get the answer: the owner of the SALES_DW workflows says whether and how it runs.
Answer:
