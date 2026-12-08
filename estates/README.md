# Sample estates (test data)

Public sample exports used to build and test the jar and the agent workflows. **Test data only**: none of it comes from our own systems. Each folder is one estate, laid out as in the migration plan, section 5.

| Estate | Tool | Source | Commit | Licence | Contents |
|---|---|---|---|---|---|
| `infa-sample` | PowerCenter | github.com/codep-ai/informatica-to-dbt, `sample_exports/` | `10c1da811b099a110e4c7dcda352d49149c61bfa` | Apache-2.0 (`LICENSE`) | `SALES_DW.xml` (`wf_NIGHTLY_SALES`) and `FINANCE_DW.xml` (`wf_FINANCE_MONTHLY`): synthetic, complete exports with workflows and sessions. **Phase-1 Informatica group: `wf_NIGHTLY_SALES`** |
| `infa-sample-2` | PowerCenter | github.com/cyphou/InformaticaToFabric, `input/` | `c8a5fd6906e0a3127f4e741c09b11b0b5d11a2ad` | MIT, as stated by the project's README badge (the repository has no LICENSE file) | 5 mappings, 2 workflows, 1 session file, 1 parameter file in `parameters/`. Its IICS files are left out (out of scope) |
| `odi-sample` | ODI 12.2.1 | github.com/RedPillAnalytics/checkmate-examples, `odi/src/main/` | `17444f9bfa3848e8d651155ff09dc8bf265f644b` | Apache-2.0 (`LICENSE`) | Smart Export XML without cipher text: 17 mappings, 2 reusable mappings, 1 package, 1 load plan, 5 models (an EDW star schema). **Phase-1 ODI group: one dimension with its load plan** |

`infa-r12-fixture` is not a public sample: it is a small PowerCenter export hand-written by the build for Story 4.1 (test data, see its `README.md`), reading the R12 tables `PER_JOBS`, `PER_GRADES` and `HR_ALL_POSITIONS_F`, to test step 4 before real inputs exist.

Left out on purpose, because they carry no licence: RedPillAnalytics/checkmate-odi and Barry2904/Informatica (the latter also holds personal documents). They stay outside the repository, in `~/etl-corpus/`, for wider tests only.

`hcm/` is not an estate: it holds everything people hand over for step 4 (the HCM mapping), in one folder per estate (`hcm/<estate>/`), with the queries and templates that produce those files (`hcm/queries/`) and the downloaded Oracle documents (`hcm/ref/`, git-ignored). See `hcm/queries/README.md`.

Files are copied unchanged. Checked before copying: no passwords or keys (the only matches were variable references, such as a vault path in an IICS file that was not copied).
