# infa-r12-fixture: TEST DATA

Hand-written by the build for Story 4.1, to build and test step 4 (the HCM mapping) before real inputs exist. Not from
any system, no customer data. `HR_DW.xml` is a small PowerCenter export: the mapping `m_DIM_JOB` reads the R12 tables
`PER_JOBS`, `PER_GRADES` and `HR_ALL_POSITIONS_F` into the job dimension `DIM_JOB`, run by `wf_JOB_DIM`. Its HCM files
are in `knowledge/estates/hcm/`, also test data, and its group is `infa/job-d/`, with its HCM mapping in `hcm/job-d/`. The fixture group stops at step 4: it tests the HCM step only.
