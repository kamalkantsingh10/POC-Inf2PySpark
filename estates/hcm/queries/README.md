# HCM inputs for step 4: what to provide, and how

Step 4 maps each R12 column a group reads to its Fusion HCM table and column. It needs metadata about R12 and Fusion, and decisions from the HCM team. **No agent and no jar connects to R12, Fusion or the web**: every input is a file a person runs or writes.

**Everything people hand over for step 4 goes under `estates/hcm/`**, one folder per estate. Informatica and ODI estates never share HCM files: an estate's mapping is built from its own folder only. What the jars and Mary write goes to `new-sources/hcm/<estate>/`, never here.

How the jar uses these files (the order of the rules, the `match` keys of `rules.csv`, the guards, the candidates, the confidence formula and the settings, the threshold and the routing) is in [`docs/hcm-matching-and-confidence.md`](../../../docs/hcm-matching-and-confidence.md).

```
estates/hcm/
  queries/                 this folder: the SQL and templates (shared)
  ref/                     downloaded Oracle documents and documents.csv (shared, git-ignored)
  <estate>/                for example infa-prod, odi-prod
    r12/                   columns.csv  flexfields.csv  lookups.csv  lookup-values.csv  [profile.csv]
    fusion/                release.txt  flexfields.csv  lookup-values.csv  [columns-export.csv]
    fusion-pages/          offline copy of Tables and Views for HCM (option A; git-ignored)
    hdl/                   mapping.csv
    rules/                 rules.csv  lookup-map.csv
    golden/                golden.csv
    settings.csv
    history.csv
    fact-decisions.csv
    reviews/               review-<group>-<n>.csv, returned by the HCM team
```

The SQL here is a **starting point**, taken from the R12 to Fusion note (`docs/reference/r12-to-fusion-mapping-agent.md`, section 3). Names are standard for EBS R12 and recent Fusion releases; **check them against your deployed versions** before running. Every query returns **metadata or configuration only, never HR data.** Each is run **once per estate**, and again only when R12 or Fusion changes (for Fusion, each quarterly release). Two estates reading the same R12 and Fusion each get their own copy of the files.

## File rules (all CSV files)

- UTF-8, comma-separated, one header row with exactly the column names given, values quoted when they hold a comma, quote or line break.
- Each query names its columns in lower case (`AS "table"`), so the header comes out right. In SQL Developer: run, then *Export → csv*. In SQL*Plus 12.2 or later: `SET MARKUP CSV ON` and `SPOOL <file>.csv`. In BI Publisher: a data model with the SQL as its data set, output CSV.
- Write no passwords or connection details into any file.

## 1. From the R12 DBA (read-only account)

| File in `estates/hcm/<estate>/` | Query | What it gives step 4 | Priority |
|---|---|---|---|
| `r12/columns.csv` | `r12-columns.sql` | what each R12 column means, from `FND_TABLES` and `FND_COLUMNS` (the content of eTRM, so eTRM itself is not needed); custom tables from the database dictionary | **Must** |
| `r12/flexfields.csv` | `r12-flexfields.sql` | what each `ATTRIBUTEn` and `SEGMENTn` holds: descriptive and key flexfields, with disabled segments marked | **Must** |
| `r12/lookup-values.csv` | `r12-lookup-values.sql` | the codes and meanings of each lookup type the group's columns use | Recommended |
| `r12/profile.csv` (`table, column, always_null, single_value`) | aggregate query of the note, section 3.2, **run beside the data**; only the Y/N flags are written | drops dead columns from scope | Optional |

## 2. From the R12 functional team (by hand)

| File | Template | What to fill in | Priority |
|---|---|---|---|
| `r12/lookups.csv` | `templates/r12-lookups.csv` | which R12 column holds codes of which lookup type. No R12 dictionary table records this, so it is filled by hand for the columns of the group's `r12-list.csv` | Recommended |

## 3. From the Fusion technical team (BI Publisher data models)

| File | Query or source | What it gives step 4 | Priority |
|---|---|---|---|
| `fusion/release.txt` | one line, from *About This Application* (for example `25A`) | pins the mapping to the release in use | **Must** |
| `fusion/flexfields.csv` | `fusion-flexfields.sql` | which of your Fusion segments is stored in which `ATTRIBUTEn` column. Oracle's pages show only the generic columns | **Must** |
| `fusion/lookup-values.csv` | `fusion-lookup-values.sql` | Fusion codes and meanings, for value translation | Recommended |
| `fusion/columns-export.csv` | `fusion-columns.sql` (option B, the main source) | the exact Fusion columns of your release: the only names Mary may pick from | **Must** |

## 4. The Fusion column list: the only names Mary may pick from

**Option B is the main source** (decided 2026-11-27: BI Publisher can read the data dictionary). Option A is optional and adds descriptions. `hcm-import-fusion` turns what is there into `new-sources/hcm/<estate>/fusion/columns.csv`.

**Option A (optional): an offline copy of Oracle's Tables and Views for HCM.** Made once per Fusion release by a person, never by an agent or a jar. Governance has approved the use of Oracle documentation (2026-11-27). Copy the whole set for your release, politely, for example:

```bash
wget --mirror --no-parent --adjust-extension --wait=2 --random-wait \
     -P estates/hcm/<estate>/fusion-pages \
     https://docs.oracle.com/en/cloud/saas/human-resources/<release>/oedmh/
```

Check the URL for your release on docs.oracle.com first (release paths look like `/25a/oedmh/`), or use a PDF or download if Oracle offers one. Write `fusion-pages/SOURCE.txt` with the URL, the release and the download date. The folder is git-ignored: Oracle content is never committed.

**Option B (main): export the column list from your Fusion.** `fusion-columns.sql` reads the data dictionary through BI Publisher. It gives the exact columns of your release. Descriptions may be empty; option A fills them where it is given.

## 5. From the HCM team (decisions)

| File | Template | What it holds | Priority |
|---|---|---|---|
| `hdl/mapping.csv` | `templates/hdl-mapping.csv` | the R12 to Fusion decisions the data migration (HDL) already made. Applied as rule H2, ahead of the catalogue, and the seed of the golden set. Give it in any form you have; it is converted to this template | Recommended, high value |
| `rules/rules.csv` | columns in the architecture, AD-17; seed rules in the note, section 8 | the rule catalogue: settles most columns before any judgement | **Must** |
| `golden/golden.csv` | columns in AD-17 | hand-confirmed mappings: the answer key that sets the confidence threshold | **Must** |
| `settings.csv` | `templates/settings.csv` | the weights of the confidence score, the starting confidence of HDL decisions, the G3 description threshold and the spot-check rate. Step 4 stops until each is set | **Must** |
| `rules/lookup-map.csv` | `templates/lookup-map.csv` | R12 code to Fusion code, per lookup type. Without it a lookup column can only be flagged, not translated | Recommended |
| `reviews/review-<group>-<n>.csv` | written back on the to-review file step 4 sends | one action per routed row (every join path, and the columns routed to review): `accept`, `change`, `reject`, `needs_functional_input` | **Must**, per group |
| `history.csv` | `templates/history.csv` | for every date-effective Fusion table on an accepted join path (one with `EFFECTIVE_START_DATE`), the earliest date from which Fusion holds its rows (`held_from`, `yyyy-mm-dd`), with the data migration lead. Gate 4 waits for it | **Must**, per group |
| `fact-decisions.csv` | `templates/fact-decisions.csv` | `accepted` or `rejected` for each reference fact Mary drafted, after reading its quote | Optional |

## 6. Reference documents (Oracle Support and other downloads)

HCM Cloud Solution Library material, HDL templates, white papers and guides: downloaded by the Operator (never by an agent or a jar) into **`estates/hcm/ref/`**, shared by every estate and git-ignored. Mary's "Reference facts" workflow reads them one section at a time and writes `new-sources/hcm/<estate>/facts.csv`, one row per point with a word-for-word quote; `hcm-merge` checks each quote is in its document and each Fusion name exists; only facts accepted in `fact-decisions.csv` are used. See `estates/hcm/ref/README.md`.

## 7. After phase 1: the HCM extract

Phase 1 maps to Fusion tables and columns only. The HCM Extracts that will deliver the data files come after phase 1, and need more metadata: the **DBI dictionary** (`FF_DATA_DICTIONARY`, or the BI Publisher query of the note, section 3.4), existing extract definitions (*Data Exchange → Extract Definitions → export*), the CSV conventions and the OLAP model with history per field. Their queries will be added here then.
