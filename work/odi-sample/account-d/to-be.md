Status: draft, not reviewed

# To-be: group account-d

*TEST RUN (Story 5.5): drafted by the build from the confirmed handout and the confirmed HCM mapping, standing in for Winston. In phase 1 the code reads the Fusion tables and columns of the landing layout (`new-sources/hcm/odi-sample/landing-layout.csv`); nothing of the HCM extract is designed.*

| Target column | Rule | Reads (landing layout) | Replaces | Citations |
|---|---|---|---|---|
| `EDW.ACCOUNT_D.ACCOUNT_DESC` | from CUSTOMER.ACCOUNT_NAME: EXTRACT_ACCOUNTS.ACCOUNT_NAME then CUS.ACCOUNT_NAME | CUSTOMER.ACCOUNT_NAME | EXTRACT_ACCOUNTS.ACCOUNT_NAME then CUS.ACCOUNT_NAME | [kb:odi-sample::tcol::EDW.ACCOUNT_D.ACCOUNT_DESC] [map:odi-sample::map::account-d.odi-sample\\:\\:scol\\:\\:TRADE_DATA\\.CUSTOMER\\.ACCOUNT_NAME.1] [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_DESC#1] [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_DESC#2] [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_DESC#3] [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_DESC#4] |
| `EDW.ACCOUNT_D.ACCOUNT_ID` | from CUSTOMER.ACCOUNT_ID: EXTRACT_ACCOUNTS.ACCOUNT_ID then CUS.ACCOUNT_ID | CUSTOMER.ACCOUNT_ID | EXTRACT_ACCOUNTS.ACCOUNT_ID then CUS.ACCOUNT_ID | [kb:odi-sample::tcol::EDW.ACCOUNT_D.ACCOUNT_ID] [map:odi-sample::map::account-d.odi-sample\\:\\:scol\\:\\:TRADE_DATA\\.CUSTOMER\\.ACCOUNT_ID.1] [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_ID#1] [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_ID#2] [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_ID#3] [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_ID#4] |
| `EDW.ACCOUNT_D.ACCOUNT_KEY` | :JUMP.ACCOUNT_KEY_NEXTVAL (the sequence :JUMP.ACCOUNT_KEY, see [answer:groups#Q1]) |  | :JUMP.ACCOUNT_KEY_NEXTVAL (the sequence :JUMP.ACCOUNT_KEY, see [answer:groups#Q1]) | [kb:odi-sample::tcol::EDW.ACCOUNT_D.ACCOUNT_KEY] [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_KEY#1] [kb:odi-sample::hop::EDW.ACCOUNT_D.ACCOUNT_KEY#2] |
| `EDW.ACCOUNT_D.BATCH_ID` | GET_BATCH_ID() |  | GET_BATCH_ID() | [kb:odi-sample::tcol::EDW.ACCOUNT_D.BATCH_ID] [kb:odi-sample::hop::EDW.ACCOUNT_D.BATCH_ID#1] |
| `EDW.ACCOUNT_D.EFFECTIVE_DATE` | from CUSTOMER.ACTION_TS: EXTRACT_ACCOUNTS.ACTION_TS then CUS.ACTION_TS | CUSTOMER.ACTION_TS | EXTRACT_ACCOUNTS.ACTION_TS then CUS.ACTION_TS | [kb:odi-sample::tcol::EDW.ACCOUNT_D.EFFECTIVE_DATE] [map:odi-sample::map::account-d.odi-sample\\:\\:scol\\:\\:TRADE_DATA\\.CUSTOMER\\.ACTION_TS.1] [kb:odi-sample::hop::EDW.ACCOUNT_D.EFFECTIVE_DATE#1] [kb:odi-sample::hop::EDW.ACCOUNT_D.EFFECTIVE_DATE#2] [kb:odi-sample::hop::EDW.ACCOUNT_D.EFFECTIVE_DATE#3] [kb:odi-sample::hop::EDW.ACCOUNT_D.EFFECTIVE_DATE#4] |
| `EDW.ACCOUNT_D.EXPIRATION_DATE` | GET_EXPIRATION_DATE() |  | GET_EXPIRATION_DATE() | [kb:odi-sample::tcol::EDW.ACCOUNT_D.EXPIRATION_DATE] [kb:odi-sample::hop::EDW.ACCOUNT_D.EXPIRATION_DATE#1] |
| `EDW.ACCOUNT_D.IS_CURRENT` | GET_CURRENT_IND() |  | GET_CURRENT_IND() | [kb:odi-sample::tcol::EDW.ACCOUNT_D.IS_CURRENT] [kb:odi-sample::hop::EDW.ACCOUNT_D.IS_CURRENT#1] |
| `EDW.ACCOUNT_D.STATUS` | from CUSTOMER.ACCOUNT_ID, CUSTOMER.ACTION_TS, CUSTOMER.ACTION_TYPE: CASE
WHEN EXTRACT_ACCOUNTS.CURRENT_ACCOUNT_STATUS like 'New%'
THEN 'Active'
ELSE 'Inactive'
END then GET_CURRENT_ACCOUNT_STATUS.CURRENT_ACCOUNT_STATUS then LAST_VALUE(GET_ACCOUNT_STATUS.ACCOUNT_STATUS) over 
(PARTITION BY CUS.ACCOUNT_ID ORDER BY CUS.ACTION_TS ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING)
 then CASE CUS.ACTION_TYPE
WHEN 'NEW' THEN 'New Customer'
WHEN 'ADDACCT' THEN 'New Account'
WHEN 'CLOSEACCT' THEN 'Close Account'
END

 | CUSTOMER.ACCOUNT_ID, CUSTOMER.ACTION_TS, CUSTOMER.ACTION_TYPE | CASE
WHEN EXTRACT_ACCOUNTS.CURRENT_ACCOUNT_STATUS like 'New%'
THEN 'Active'
ELSE 'Inactive'
END then GET_CURRENT_ACCOUNT_STATUS.CURRENT_ACCOUNT_STATUS then LAST_VALUE(GET_ACCOUNT_STATUS.ACCOUNT_STATUS) over 
(PARTITION BY CUS.ACCOUNT_ID ORDER BY CUS.ACTION_TS ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING)
 then CASE CUS.ACTION_TYPE
WHEN 'NEW' THEN 'New Customer'
WHEN 'ADDACCT' THEN 'New Account'
WHEN 'CLOSEACCT' THEN 'Close Account'
END

 | [kb:odi-sample::tcol::EDW.ACCOUNT_D.STATUS] [map:odi-sample::map::account-d.odi-sample\\:\\:scol\\:\\:TRADE_DATA\\.CUSTOMER\\.ACCOUNT_ID.1] [map:odi-sample::map::account-d.odi-sample\\:\\:scol\\:\\:TRADE_DATA\\.CUSTOMER\\.ACTION_TS.1] [map:odi-sample::map::account-d.odi-sample\\:\\:scol\\:\\:TRADE_DATA\\.CUSTOMER\\.ACTION_TYPE.1] [kb:odi-sample::hop::EDW.ACCOUNT_D.STATUS#1] [kb:odi-sample::hop::EDW.ACCOUNT_D.STATUS#2] [kb:odi-sample::hop::EDW.ACCOUNT_D.STATUS#3] [kb:odi-sample::hop::EDW.ACCOUNT_D.STATUS#4] |
| `EDW.ACCOUNT_D.TAX_STATUS` | from CUSTOMER.ACCOUNT_TAX_STATUS: EXTRACT_ACCOUNTS.ACCOUNT_TAX_STATUS then CUS.ACCOUNT_TAX_STATUS | CUSTOMER.ACCOUNT_TAX_STATUS | EXTRACT_ACCOUNTS.ACCOUNT_TAX_STATUS then CUS.ACCOUNT_TAX_STATUS | [kb:odi-sample::tcol::EDW.ACCOUNT_D.TAX_STATUS] [map:odi-sample::map::account-d.odi-sample\\:\\:scol\\:\\:TRADE_DATA\\.CUSTOMER\\.ACCOUNT_TAX_STATUS.1] [kb:odi-sample::hop::EDW.ACCOUNT_D.TAX_STATUS#1] [kb:odi-sample::hop::EDW.ACCOUNT_D.TAX_STATUS#2] [kb:odi-sample::hop::EDW.ACCOUNT_D.TAX_STATUS#3] [kb:odi-sample::hop::EDW.ACCOUNT_D.TAX_STATUS#4] |
## Open questions

None. History: each target keeps the history its mapping keeps today (like for like); no date-effective Fusion table of the landing layout has a later start of history than the targets need.
