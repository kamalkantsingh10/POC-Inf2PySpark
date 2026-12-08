## Open questions

### Q1. What is the sequence :JUMP.ACCOUNT_KEY, which fills ACCOUNT_KEY?
Why it matters: the expression uses it [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_KEY.1.R0], and the export does not hold its definition (start, increment, type).
How to get the answer: export the sequence from the ODI project JUMP, or the ODI team describes it.
Answer:

### Q2. What do the user functions GET_BATCH_ID(), GET_EXPIRATION_DATE() and GET_CURRENT_IND() return?
Why it matters: they fill BATCH_ID, EXPIRATION_DATE and IS_CURRENT [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.BATCH_ID.1.R0] [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.EXPIRATION_DATE.1.R0] [kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.IS_CURRENT.1.R0], and the export names them but does not hold their code.
How to get the answer: supply the user functions' code (folders `Metadata` and `SCD Placeholders` of project `JUMP`) into supplied/, or the owner of the mapping says what each returns.
Answer:

No change: Q1, Q2
