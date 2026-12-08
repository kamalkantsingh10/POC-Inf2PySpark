# Step 4, the HCM mapping: who does what

Step 4 answers one question for each R12 column a group reads: **where is this data held in Fusion HCM?** Since decision D135 it works the way an analyst would work for senior colleagues, and almost none of it is code.

## The flow

```mermaid
flowchart LR
  T["Tool team (infa/ or odi/)<br/>hcm-request<br/>handover/r12-columns.csv"] -- "a person copies" --> R["hcm/&lt;group&gt;/inputs/<br/>r12-columns.csv"]
  S["Sources in knowledge/estates/hcm/<br/>r12 and Fusion column lists<br/>evidence/ (the HCM team's files)<br/>ref/ (Oracle documents)<br/>hcm/master/decisions.csv"] --> M
  R --> M["Mary, by checklist<br/>mapping.csv, join-paths.csv<br/>evidence.csv, mapping.md"]
  M --> G["gate 4: two checks<br/>every Fusion name exists<br/>every quote is in its source"]
  G --> H["HCM team<br/>reads mapping.md<br/>fills the decision columns<br/>of mapping.csv"]
  H --> M
  H --> O["hcm-response<br/>handover/hcm/"] -- "a person copies" --> B["&lt;tool&gt;/&lt;group&gt;/inputs/hcm/<br/>mapping.md, mapping.csv"]
```

## Who does what

| Work | Who | How |
|---|---|---|
| List the R12 columns the group reads | the tool's team | `hcm-request`, from the Knowledge Base |
| Say which sources exist and which are missing | Mary | checklist, section 2 |
| Find which Fusion tables hold each R12 table, and how they join | Mary | checklist; asks when the sources do not show it |
| Find the Fusion column of each R12 column, with the reason and the quote | Mary | checklist; looks in every source, then the whole Fusion column list |
| Say how sure she is: sure, likely or unsure | Mary | her judgement, with the rule for each in the checklist |
| Write the pack: what needs a senior first, then everything table by table | Mary | checklist |
| **Check that every Fusion name exists** | the tool | gate 4, against the Fusion column list |
| **Check that every quote is in its source, word for word** | the tool | gate 4 (`inf2py.core.Quotes`) |
| Decide each row | the HCM team | in the `decision` columns of `mapping.csv` |
| Record decisions so they are never asked again | Mary | `hcm/master/decisions.csv` |
| Say what the group needs delivered from Fusion: every column mapped, joined on or filtered on, block by block | Mary | checklist, section 5b: `extract-request.md`, `extract-request.csv` |
| Choose the database item, extract, block, file and file column for each | the HCM team | the delivery columns of `extract-request.csv` |
| Copy the result to the tool's team | `hcm-response`, then a person | `handover/hcm/` to `inputs/hcm/` |

The two checks are in code because they are what an author cannot be trusted to check alone: a plausible column name that does not exist, and a sentence that sounds like the source but is not in it. Everything else is a checklist in `skills/migration-hcm-mapping/SKILL.md`.

## What the tool does not check

- That every requested column has a row, and that the document says what the sheet says: Mary's own check list (section 6). On the tool team's side, gate 5 does fail when a column of the R12 list has no row in the mapping copied in.
- That "no equivalent" is true. Nothing can prove an absence; the row must say where Mary looked, so that a senior can check.
- That the HCM team has decided every row. `hcm-response` will hand back a sheet with empty decisions; the checklist tells Mary not to, and the to-be workflow treats an undecided row as an open question.
- That a quote means what the reason says it means. That is the HCM team's judgement.

## The files of one group

| File in `hcm/<group>/` | Written by | What |
|---|---|---|
| `inputs/r12-columns.csv` | the tool's team, copied by a person | the request |
| `mapping.csv` | Mary; the decision columns by the HCM team | one row per column: proposal, outcome, which rows, what to do, how sure, reason, sources, then decision |
| `join-paths.csv` | Mary | which Fusion tables hold each R12 table, how they join, which rows count |
| `evidence.csv`, `evidence-ref.csv` | Mary | every passage quoted; the second holds Oracle's text and is never committed |
| `parts/mapping/`, `mapping.md` | Mary, joined by `assemble-doc` | the pack people read |
| `extract-request.csv`, `parts/extract-request/`, `extract-request.md` | Mary; the delivery columns by the HCM team | what the group needs delivered, for whoever builds the HCM Extract; later, what the data engineering team will receive |
| `handover/hcm/` | `hcm-response` | the mapping and the extract request, to give back |

For a worked example open [`hcm/job-d/mapping.md`](../hcm/job-d/mapping.md) (test data).
