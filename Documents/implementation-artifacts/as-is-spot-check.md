# As-is spot check (SM-4)

*27 November 2026. Done by the build, as part of Story 5.5, on the test run of both phase-1 groups. The as-is documents are themselves drafts of the test run (written by the build standing in for Winston; see the build report, Story 5.5).*

**Method.** From the written summaries of the two as-is documents (`work/infa-sample/wf-nightly-sales/as-is.md`, `work/odi-sample/account-d/as-is.md`), 60 cited statements were listed and every third was taken, 20 in all, spread over the four Informatica units and the two ODI mappings. Each statement was read against the row its citation names, through the step-5 slice. The lists of objects below the summaries were not sampled: they are the rows themselves, quoted.

**First result: 15 of 20 supported by the row they cite.** The other 5 were true, but rested on another row than the one cited: each characterised an object (what it does) and cited the object, while the evidence was in its ports or expressions.

| # | Group, part | Statement (short) | Cited row | Verdict |
|---|---|---|---|---|
| 1 | wf, 010 | `m_DIM_CUSTOMER` is the mapping described | mapping `m_DIM_CUSTOMER` | supported |
| 2 | wf, 010 | it "cleans names, e-mail and dates" in `EXP_CLEAN` | transformation `EXP_CLEAN` (type Expression) | **partial**: the evidence is the ports' expressions |
| 3 | wf, 010 | it "decodes the status" in the reusable `exp_STATUS_DESC` | transformation `exp_STATUS_DESC` | **partial**: the evidence is the `DECODE` port |
| 4 | wf, 010 | a new key from `SEQ_CUSTOMER_KEY` | transformation, type Sequence | supported |
| 5 | wf, 020 | `m_FACT_ORDER_DAILY` is the mapping described | mapping | supported |
| 6 | wf, 020 | joined to `CUSTOMERS` | source `CUSTOMERS` | supported (after review R002) |
| 7 | wf, 020 | cancelled orders routed | group `CANCELLED`, `STATUS = 'CANCELLED'` | supported |
| 8 | wf, 020 | the rest to `FACT_ORDER_DAILY` | target `FACT_ORDER_DAILY` | supported |
| 9 | wf, 020 | "the load is incremental by `$$LOAD_FROM`" | mapping variable `$$LOAD_FROM` | **partial**: the evidence is the source filter that uses it |
| 10 | wf, 030 | "the three occurrences of `EMAIL`" in `NRM_ADDRESS` | transformation, type Normalizer | **partial**: the evidence is port `EMAIL`, occurs 3 |
| 11 | wf, 030 | its session's instance is disabled | task instance, `isenabled` `NO` | supported |
| 12 | wf, 040 | `Start` → `s_m_DIM_CUSTOMER` | workflow link Start → s_m_DIM_CUSTOMER | supported |
| 13 | wf, 040 | after `s_m_FACT_ORDER_DAILY`, `dec_ORDERS_LOADED` | the link between them | supported |
| 14 | wf, 040 | the command `mv $PMTargetFileDir/*.csv $PMTargetFileDir/archive/` | value pair `archive`, the same text | supported |
| 15 | wf, 040 | `DIM_CUSTOMER` is truncated and reloaded | attribute Truncate target table option `YES` | supported |
| 16 | wf, 040 | `cmd_ARCHIVE_FILES` fails the task if a command fails | attribute `YES` | supported |
| 17 | ODI, 010 | the filter `EXTRACT_ACCOUNTS.ACCOUNT_STATUS in ('New Customer','New Account')` | expression, the same text | supported |
| 18 | ODI, 010 | the knowledge module `LKM SQL to Oracle (Built-In)` | map reference, the same name | supported |
| 19 | ODI, 030 | the filter `CUS.ACTION_TYPE in ('NEW','ADDACCT','CLOSEACCT')` | expression, the same text | supported |
| 20 | ODI, 030 | "takes the last status of each account" in `GET_CURRENT_ACCOUNT_STATUS` | component, type EXPRESSION | **partial**: the evidence is its `LAST_VALUE` expression |

**Correction.** The five statements now also cite the row holding their evidence:
- 2: the three port expressions;
- 3: the `DECODE` port;
- 9: the source filter;
- 10: port `EMAIL`, occurs `3`;
- 20: the `LAST_VALUE` expression.

The documents were joined and gated again; gate 5 passed for both.

**Second result: 20 of 20 supported by a row they cite.**

**What it teaches.** The gates count citations and the review compares quoted values. Neither checks that a sentence's claim is in the very row it cites. A statement that says what an object does must cite the row showing it (a port, an expression, an attribute), not only the object. This is now a rule in `migration-as-is` (step 4 there). It is also what the first half of SM-3, a person who knows the source tool reading one as-is, should check first.

**Not done here.** SM-3 needs a person who knows PowerCenter and ODI. The build cannot stand in for them (open point O24).
