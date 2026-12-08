Status: draft, not reviewed

# Extract request: group account-d

*TEST RUN: written by the build standing in for the AI analyst, from the group's mapping. The tables of this public sample are not HR tables, so this shows the shape of an extract request, not a real one. Open the group `job-d` for one that looks real.*

## What this document is

It is for the HCM team member who builds the HCM Extract. It lists **exactly what the group `account-d` needs delivered from Fusion**: which Fusion tables, which columns of each, which rows, and how the tables link. It is worked out from the group's mapping ([mapping.md](../../../../hcm/account-d/mapping.md)), so nothing here is new: it is the same mapping, turned round to face Fusion.

The HCM team then fills in how each column will be delivered (database item, extract, block, file, column name in the file) in the sheet [extract-request.csv](../../../../hcm/account-d/extract-request.csv). Filled in, it tells the data engineering team what will arrive and what each file column is.

## In short

- **1 Fusion tables, 5 columns**: 5 hold data the old code reads, 0 are needed only to join the tables or to pick the right rows. The second kind is easy to leave out of an extract, and the data cannot be put together without it.
- **Suggested shape:** one block per Fusion table, linked as shown in each section.
- **Neither the list of database items nor the existing extract definitions was available**, so no database item is suggested here and nothing says whether a column is already delivered by an extract. With those two lists this request could suggest the item for each column. **The database item for each column is the HCM team's to fill in.**

## What is not known yet

These cannot be worked out from the mapping. Each needs an answer before the extract is built; the "Agreed" column is empty until it has one.

| Question | Who knows | What the mapping says | Agreed |
|---|---|---|---|
| One extract for this group, or columns added to an extract that exists? | HCM team | Nothing: no list of existing extracts was available | |
| Every run a full file, or only what changed? | Data engineering team, with the HCM team | Nothing: the request to the HCM team does not say how the old code loads | |
| How often, and by when? | Data engineering team | Nothing | |
| File format: delimiter, date format, encoding, header row | HCM team, with the data engineering team | Nothing | |
## Block: `CUSTOMER`

- **Replaces:** `CUSTOMER`
- **Rows needed:** all rows
- **Links to the first block of its group by:** nothing: it is the first block

| Fusion column | Type | Needed | Serves | What happens to the value | Note | Database item | Column in the file |
|---|---|---|---|---|---|---|---|
| CUSTOMER.ACCOUNT_ID | NUMBER | holds data | CUSTOMER.ACCOUNT_ID | Use as it is |  | | |
| CUSTOMER.ACCOUNT_NAME | VARCHAR2 | holds data | CUSTOMER.ACCOUNT_NAME | Use as it is |  | | |
| CUSTOMER.ACCOUNT_TAX_STATUS | NUMBER | holds data | CUSTOMER.ACCOUNT_TAX_STATUS | Use as it is |  | | |
| CUSTOMER.ACTION_TS | DATE | holds data | CUSTOMER.ACTION_TS | Use as it is |  | | |
| CUSTOMER.ACTION_TYPE | VARCHAR2 | holds data | CUSTOMER.ACTION_TYPE | Use as it is |  | | |
## What the data engineering team will receive

Not filled in yet. When the HCM team has completed the last columns of the sheet (database item, extract, block, file, column in the file, format), this section lists each file with its columns, and for each column the Fusion column it is and the old column it replaces.
## Open questions

None for the analyst. What the teams must agree is in "What is not known yet".
