# HCM reference documents

Oracle documents downloaded by a person (HCM Cloud Solution Library, HDL templates, white papers, guides) for step 4. **Not an estate**: no jar extracts this folder. It is shared by every estate, because the documents describe Fusion, not the old code; the facts taken from them are kept per estate.

**Everything here except this README, `documents.csv` and hand-written test documents (`test-*`) is git-ignored**: Oracle content is never committed. Governance approved the use of Oracle content in the AI tool on 2026-11-27 (migration plan, open decision 3).

## Files

| File | Written by | Columns |
|---|---|---|
| the documents (`.html` or `.txt`; a PDF is first converted to text, for example with `pdftotext`) | the Operator, who downloads them | |
| `documents.csv` (here, committed: titles and links only) | the Operator | `doc_id, title, source_url, release, downloaded_on, file` |
| `new-sources/hcm/<estate>/facts.csv` | Mary, through the "Reference facts" workflow, one section at a time | `fact_id, doc_id, location, quote, r12_table, r12_column, fusion_table, fusion_column, kind` |
| `estates/hcm/<estate>/fact-decisions.csv` | the HCM team | `fact_id, decision, decided_by, note` |

- `location`: page or section of the document.
- `quote`: the passage the fact rests on, **word for word**.
- `kind`: `maps_to` (this R12 column goes to this Fusion column), `lands_in` (data of this kind is held in this Fusion table) or `note` (a caution that is neither).
- `decision`: `accepted` or `rejected`, after reading the quote.

## Checks

`hcm-merge` checks every fact: the quote appears word for word in its document (after collapsing runs of white space), the document is listed in `documents.csv`, and every Fusion table and column named exists in the estate's Fusion column list. A failing fact is reported and never used. Only accepted facts count in step 4: they raise a candidate's rank, appear in Mary's packets beside the column, and are cited as `[ref:<fact_id>]`.

*Planned (Epic 4, Story 4.7); not built yet.*
