# The raw files (test data)

Public sample exports used to build and test the jar and the agent workflows. **Test data only**: none of it comes from our own systems. `infa/` holds every PowerCenter file, `odi/` every ODI file, `hcm/` every HCM file collected for step 4. Each of `infa/` and `odi/` is extracted as one whole into `knowledge/kb/infa` and `knowledge/kb/odi`; the sub-folders below only record where the files came from.

| Folder | Tool | Source | Commit | Licence | Contents |
|---|---|---|---|---|---|
| `infa/infa-sample` | PowerCenter | github.com/codep-ai/informatica-to-dbt, `sample_exports/` | `10c1da811b099a110e4c7dcda352d49149c61bfa` | Apache-2.0 (`LICENSE`) | `SALES_DW.xml` (`wf_NIGHTLY_SALES`) and `FINANCE_DW.xml` (`wf_FINANCE_MONTHLY`): synthetic, complete exports with workflows and sessions. **Phase-1 Informatica group: `wf_NIGHTLY_SALES`** |
| `infa/infa-sample-2` | PowerCenter | github.com/cyphou/InformaticaToFabric, `input/` | `c8a5fd6906e0a3127f4e741c09b11b0b5d11a2ad` | MIT, as stated by the project's README badge (the repository has no LICENSE file) | 5 mappings, 2 workflows, 1 session file, 1 parameter file in `parameters/`. Its IICS files are left out (out of scope) |
| `odi/odi-sample` | ODI 12.2.1 | github.com/RedPillAnalytics/checkmate-examples, `odi/src/main/` | `17444f9bfa3848e8d651155ff09dc8bf265f644b` | Apache-2.0 (`LICENSE`) | Smart Export XML without cipher text: 17 mappings, 2 reusable mappings, 1 package, 1 load plan, 5 models (an EDW star schema). **Phase-1 ODI group: one dimension with its load plan** |

`infa/infa-r12-fixture` is not a public sample: it is a small PowerCenter export hand-written by the build for Story 4.1 (test data, see its `README.md`), reading the R12 tables `PER_JOBS`, `PER_GRADES` and `HR_ALL_POSITIONS_F`, to test step 4 before real inputs exist.

Left out on purpose, because they carry no licence: RedPillAnalytics/checkmate-odi and Barry2904/Informatica (the latter also holds personal documents). They stay outside the repository, in `~/etl-corpus/`, for wider tests only.

The HCM files of step 4 are in `hcm/`: one set for every group of both tools. See `hcm/queries/README.md`. What is there now is test data, hand-written for the fixture: the R12 and Fusion column lists (the Fusion list also holds the public samples' tables under their own names, so that their groups have something to map to), the flexfield and lookup files, `history.csv`, and `evidence/job-and-grade-mapping-notes.md`, which stands in for the notes a real HCM team would have.

Files are copied unchanged. Checked before copying: no passwords or keys (the only matches were variable references, such as a vault path in an IICS file that was not copied).
