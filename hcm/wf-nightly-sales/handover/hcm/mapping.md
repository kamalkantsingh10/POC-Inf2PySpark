Status: draft, not reviewed

# HCM mapping: group wf-nightly-sales

*TEST RUN: written by the build standing in for the AI analyst. The source tables of this public sample are not Oracle R12 HR tables, so there is nothing real to map: each column is mapped to itself, and no decision is recorded. Open the group `job-d` for a mapping that looks like a real one.*

## What this document is

The Informatica group `wf-nightly-sales` reads 15 columns from 3 source tables (`CUSTOMERS`, `ORDERS`, `ORDER_LINES`). In Oracle Fusion HCM those tables are replaced by others, some columns are renamed, and some are not held at all. This document says, for each column, where the same data is held in Fusion, what to do with the value, how sure we are, and what the HCM team decided once they have. A reader needs nothing else; every file it rests on is linked.

## In short

| Outcome | Rows | What it means |
|---|---|---|
| Direct | 15 | The value is held in one Fusion column and is used as it is |
| Direct with filter | 0 | The value is held in one Fusion column, but only some rows count (one language, one date) |
| Split or merge | 0 | One old column is held in two Fusion columns |
| No equivalent | 0 | Fusion does not hold this data; the to-be must say what the target column gets instead |
| Out of scope | 0 | The column is not migrated |

How sure the proposal was before the HCM team looked: **sure** 15, **likely** 0, **unsure** 0. **The HCM team has not decided any row yet**: the decision columns of the sheet are empty.

## How to read it

- **How sure** is the analyst's own judgement of the proposal. *Sure*: a source says it outright. *Likely*: a source says it, but part of it is the analyst's reading. *Unsure*: the sources do not settle it; the reason says what is missing.
- **Why** gives the reason in words and quotes the source. The quote is copied word for word and was checked against the file by the tool.
- **HCM team** is their decision: *ok*, or *change* with the correct column. Their decision is final; where they changed a proposal, the Fusion column shown is theirs.
- A Fusion table or column named here exists in the Fusion column list of the release in use; the tool checked every name.
- "Nothing in Fusion" (no equivalent) cannot be proven by a tool. The reason says where the analyst looked, so that the HCM team can check it.

## Sources scanned

Every source that was available for this group, whether or not it had anything to say, and the ones that were not available. A source that is missing means more rows marked likely or unsure.

| Source | What it is | Scanned? | What it gave |
|---|---|---|---|
| [R12 column list](../../../../knowledge/estates/hcm/r12/columns.csv) | Every R12 column with its meaning | Yes | The meaning of each column the group reads |
| [Fusion column export](../../../../knowledge/estates/hcm/fusion/columns-export.csv) | Every Fusion table and column of the release in use | Yes | Every Fusion name in this document; searched for each column with no equivalent |
| The HCM team's notes, flexfields, lookups, Oracle documents | | Not relevant | These tables are not HR tables: no source says anything about them |
| Earlier decisions of the HCM team | [decisions.csv](../../../../hcm/master/decisions.csv) | Yes | Nothing: no decision is recorded yet |

The mapping as a sheet, to filter and to record decisions in: [mapping.csv](../../../../hcm/wf-nightly-sales/mapping.csv). The passages quoted: none.
## What needed the HCM team's judgement

Nothing: every proposal was sure and none was a split or a column with no equivalent.
## `CUSTOMERS`

**Where its rows are in Fusion.** One Fusion table holds them.

| Old table | # | Fusion table | Joined to the first table by | Which rows count |
|---|---|---|---|---|
| CUSTOMERS | 1 | CUSTOMERS | (the first table) | all rows |

**No join is needed:** one Fusion table holds the rows.

```sql
FROM   CUSTOMERS
```

**Its columns.**

| Old column | What it holds | Held in Fusion as | Outcome | Which rows count | What to do with the value | How sure | HCM team |
|---|---|---|---|---|---|---|---|
| CUSTOMERS.COUNTRY_CODE |  | CUSTOMERS.COUNTRY_CODE | Direct | as the table | Use as it is | sure | not decided yet |
| CUSTOMERS.CREATED_DT |  | CUSTOMERS.CREATED_DT | Direct | as the table | Use as it is | sure | not decided yet |
| CUSTOMERS.CUSTOMER_ID |  | CUSTOMERS.CUSTOMER_ID | Direct | as the table | Use as it is | sure | not decided yet |
| CUSTOMERS.EMAIL |  | CUSTOMERS.EMAIL | Direct | as the table | Use as it is | sure | not decided yet |
| CUSTOMERS.FIRST_NAME |  | CUSTOMERS.FIRST_NAME | Direct | as the table | Use as it is | sure | not decided yet |
| CUSTOMERS.LAST_NAME |  | CUSTOMERS.LAST_NAME | Direct | as the table | Use as it is | sure | not decided yet |
| CUSTOMERS.STATUS |  | CUSTOMERS.STATUS | Direct | as the table | Use as it is | sure | not decided yet |
## `ORDERS`

**Where its rows are in Fusion.** One Fusion table holds them.

| Old table | # | Fusion table | Joined to the first table by | Which rows count |
|---|---|---|---|---|
| ORDERS | 1 | ORDERS | (the first table) | all rows |

**No join is needed:** one Fusion table holds the rows.

```sql
FROM   ORDERS
```

**Its columns.**

| Old column | What it holds | Held in Fusion as | Outcome | Which rows count | What to do with the value | How sure | HCM team |
|---|---|---|---|---|---|---|---|
| ORDERS.CURRENCY |  | ORDERS.CURRENCY | Direct | as the table | Use as it is | sure | not decided yet |
| ORDERS.CUSTOMER_ID |  | ORDERS.CUSTOMER_ID | Direct | as the table | Use as it is | sure | not decided yet |
| ORDERS.ORDER_DATE |  | ORDERS.ORDER_DATE | Direct | as the table | Use as it is | sure | not decided yet |
| ORDERS.ORDER_ID |  | ORDERS.ORDER_ID | Direct | as the table | Use as it is | sure | not decided yet |
| ORDERS.STATUS |  | ORDERS.STATUS | Direct | as the table | Use as it is | sure | not decided yet |
## `ORDER_LINES`

**Where its rows are in Fusion.** One Fusion table holds them.

| Old table | # | Fusion table | Joined to the first table by | Which rows count |
|---|---|---|---|---|
| ORDER_LINES | 1 | ORDER_LINES | (the first table) | all rows |

**No join is needed:** one Fusion table holds the rows.

```sql
FROM   ORDER_LINES
```

**Its columns.**

| Old column | What it holds | Held in Fusion as | Outcome | Which rows count | What to do with the value | How sure | HCM team |
|---|---|---|---|---|---|---|---|
| ORDER_LINES.ORDER_ID |  | ORDER_LINES.ORDER_ID | Direct | as the table | Use as it is | sure | not decided yet |
| ORDER_LINES.QTY |  | ORDER_LINES.QTY | Direct | as the table | Use as it is | sure | not decided yet |
| ORDER_LINES.UNIT_PRICE |  | ORDER_LINES.UNIT_PRICE | Direct | as the table | Use as it is | sure | not decided yet |
## What the new code will read from Fusion

Every Fusion table the group needs delivered, with the columns it uses. The columns named in the joins and filters above are needed too.

| Fusion table | Columns used | History held from |
|---|---|---|
| CUSTOMERS | COUNTRY_CODE, CREATED_DT, CUSTOMER_ID, EMAIL, FIRST_NAME, LAST_NAME, STATUS | not recorded |
| ORDERS | CURRENCY, CUSTOMER_ID, ORDER_DATE, ORDER_ID, STATUS | not recorded |
| ORDER_LINES | ORDER_ID, QTY, UNIT_PRICE | not recorded |
## Open questions

None.
