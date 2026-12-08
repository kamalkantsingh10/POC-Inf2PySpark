## Findings for the owner

Behaviour the export shows completely, which needs your decision before it is rebuilt (keep it, change it, or decide in the design).

### F1. Every run gives each account a new key
Kind: rerun-unsafe, likely-defect
Lines: L0003
What happens: `ACCOUNT_D` is loaded by `IKM Oracle Insert` [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.5] with `TRUNCATE_TARGET_TABLE` `true` [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.KM_PROCEDURE_OPTIONS.TRUNCATE_TARGET_TABLE]: it is emptied on every run, and every row then gets a new `ACCOUNT_KEY` [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_KEY.KEY_INDICATOR] from the sequence `:JUMP.ACCOUNT_KEY` [kb:odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.23].
Why it matters: the same account gets a different key on each run, so any table that stores `ACCOUNT_KEY` (a fact's foreign key) no longer matches after the next run. The new code must not copy this as it is: either keys are kept per `ACCOUNT_ID` across runs, or it is confirmed that nothing stores them.
Verdict: (recorded in step 3, from your response)

### F2. The history columns keep no history
Kind: conflict
Lines: L0005, L0006, L0007
What happens: `ACCOUNT_D` has the columns of a history-keeping dimension, `EFFECTIVE_DATE` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.EFFECTIVE_DATE.1], `EXPIRATION_DATE` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.EXPIRATION_DATE.1] and `IS_CURRENT` [kb:odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.IS_CURRENT.1], but it is emptied and reloaded on every run [kb:odi-sample::odi_map_property::JUMP.EDW Loads.Load ACCOUNT_D.Physical.TARGET_GROUP.EDW_UNIT.ACCOUNT_D.KM_PROCEDURE_OPTIONS.TRUNCATE_TARGET_TABLE], and the user functions behind the last two return `9999-12-31` and `'Y'` [answer:groups#Q2].
Why it matters: after each run every row is current and never expires, whatever happened to the account before. The new code must either do the same, a plain reload, or keep history, which the mapping does not do today.
Verdict: (recorded in step 3, from your response)
