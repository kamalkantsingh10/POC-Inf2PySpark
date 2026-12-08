Status: draft, not reviewed

# Groups proposed for infa-sample

*Written by the build standing in for Mary (step 1 of `migration-pick-group`), from `slice/1` of the inventory. Test run on the public sample.*

The estate loads four entities.

| Entity | Mappings | Workflows | Transformations | Lookups | Expressions | SQL overrides | Parameters |
|---|---|---|---|---|---|---|---|
| `FACT_GL_TOP_ACCOUNTS` [kb:infa-sample::entity::FINANCE_DW.FACT_GL_TOP_ACCOUNTS] | `m_GL_TOP_ACCOUNTS` [kb:infa-sample::mapping::FINANCE_DW.m_GL_TOP_ACCOUNTS] | `wf_FINANCE_MONTHLY` [kb:infa-sample::workflow::FINANCE_DW.wf_FINANCE_MONTHLY] | 8 | 1 | 4 | 2 | 1 |
| `DIM_CUSTOMER` [kb:infa-sample::entity::SALES_DW.DIM_CUSTOMER] | `m_DIM_CUSTOMER` [kb:infa-sample::mapping::SALES_DW.m_DIM_CUSTOMER], `m_LEGACY_ADDRESS_NORMALIZE` [kb:infa-sample::mapping::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE], `m_ORPHAN_EXPORT` [kb:infa-sample::mapping::SALES_DW.m_ORPHAN_EXPORT] | `wf_NIGHTLY_SALES` [kb:infa-sample::workflow::SALES_DW.wf_NIGHTLY_SALES] | 11 | 1 | 6 | 2 | 1 |
| `FACT_ORDER_DAILY` [kb:infa-sample::entity::SALES_DW.FACT_ORDER_DAILY] | `m_FACT_ORDER_DAILY` [kb:infa-sample::mapping::SALES_DW.m_FACT_ORDER_DAILY] | `wf_NIGHTLY_SALES` [kb:infa-sample::workflow::SALES_DW.wf_NIGHTLY_SALES] | 6 | 0 | 2 | 2 | 1 |
| `FACT_ORDER_DAILY_CANCELLED` [kb:infa-sample::entity::SALES_DW.FACT_ORDER_DAILY_CANCELLED] | `m_FACT_ORDER_DAILY` [kb:infa-sample::mapping::SALES_DW.m_FACT_ORDER_DAILY] | `wf_NIGHTLY_SALES` [kb:infa-sample::workflow::SALES_DW.wf_NIGHTLY_SALES] | 6 | 0 | 2 | 2 | 1 |

`DIM_CUSTOMER` is named like a dimension; the other three are named like facts. The names are a hint, not proof.
## Groups proposed

1. **`wf_NIGHTLY_SALES`**: the mappings the workflow `wf_NIGHTLY_SALES` [kb:infa-sample::workflow::SALES_DW.wf_NIGHTLY_SALES] runs that the export holds: `m_DIM_CUSTOMER` [kb:infa-sample::mapping::SALES_DW.m_DIM_CUSTOMER], `m_LEGACY_ADDRESS_NORMALIZE` [kb:infa-sample::mapping::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE] and `m_FACT_ORDER_DAILY` [kb:infa-sample::mapping::SALES_DW.m_FACT_ORDER_DAILY]. It loads `DIM_CUSTOMER`, `FACT_ORDER_DAILY` and `FACT_ORDER_DAILY_CANCELLED`. This is the phase-1 group agreed in the plan.
2. **`dim-customer`**: the mappings that load `DIM_CUSTOMER` [kb:infa-sample::entity::SALES_DW.DIM_CUSTOMER] alone: `m_DIM_CUSTOMER` and `m_LEGACY_ADDRESS_NORMALIZE` (run by `wf_NIGHTLY_SALES`), and possibly `m_ORPHAN_EXPORT` (Q1).
3. **`fact-order-daily`**: `m_FACT_ORDER_DAILY` [kb:infa-sample::mapping::SALES_DW.m_FACT_ORDER_DAILY], which loads both `FACT_ORDER_DAILY` and `FACT_ORDER_DAILY_CANCELLED`.
4. **`fact-gl-top-accounts`**: `m_GL_TOP_ACCOUNTS` [kb:infa-sample::mapping::FINANCE_DW.m_GL_TOP_ACCOUNTS], run by `wf_FINANCE_MONTHLY` [kb:infa-sample::workflow::FINANCE_DW.wf_FINANCE_MONTHLY].
## Order suggested

1. `dim-customer`, or `wf_NIGHTLY_SALES` as a whole: a dimension first, because the facts carry keys to it; it has a lookup (1) and two SQL overrides [kb:infa-sample::entity::SALES_DW.DIM_CUSTOMER], so it proves the chain early.
2. `fact-order-daily`: the smallest counts (6 transformations, no lookup) [kb:infa-sample::entity::SALES_DW.FACT_ORDER_DAILY].
3. `fact-gl-top-accounts`: a separate folder and workflow [kb:infa-sample::entity::FINANCE_DW.FACT_GL_TOP_ACCOUNTS].

Taking `wf_NIGHTLY_SALES` as one group covers orders 1 and 2 in one pass, at the cost of a larger first group.
## Open questions

### Q1. Should m_ORPHAN_EXPORT be migrated with DIM_CUSTOMER?
Why it matters: it loads DIM_CUSTOMER [kb:infa-sample::mapping::SALES_DW.m_ORPHAN_EXPORT] but no workflow of the export runs it [kb:infa-sample::entity::SALES_DW.DIM_CUSTOMER], so it may be dead code or run from elsewhere.
How to get the answer: the owner of the SALES_DW workflows says whether and how it runs.
Answer:
