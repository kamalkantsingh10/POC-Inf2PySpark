# Oracle reference documents

Oracle documents downloaded by a person for step 4: guides, HCM Data Loader object documentation, white papers, support notes. They serve every group, because they describe Fusion, not the old code.

**Everything here except this README, `documents.csv` and hand-written test documents (`test-*`) is git-ignored**: Oracle content is never committed. Governance approved the use of Oracle content in the AI tool on 2026-11-27 (migration plan, open decision 3).

| File | Written by | What |
|---|---|---|
| the documents: a web page saved as HTML ("Web page, HTML only"), a PDF saved as text (for example with `pdftotext`) | the Operator, who downloads them | |
| `documents.csv` (committed: titles and links only) | the Operator | `doc_id, title, source_url, release, downloaded_on, file`: what each document is and which Fusion release it describes |

**How they are used (decision D135).** Mary searches them, with every other source, for each R12 column she works on. A passage she relies on goes into `hcm/<group>/evidence-ref.csv` (`evidence_id, source_column_id, file, quote`), which is git-ignored too, and gate 4 checks that the document holds the quote word for word. The mapping document names the document and section, and never reproduces Oracle's wording. There is no separate pass over a whole document and no separate approval of each passage: the HCM team judges the quote when it decides the row.

A document for another Fusion release than the one in use still passes the quote check: check `release` in `documents.csv`.
