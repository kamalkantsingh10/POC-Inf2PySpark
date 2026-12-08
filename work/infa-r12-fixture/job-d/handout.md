Status: draft, not reviewed

## Mapping m_DIM_JOB

*TEST RUN on the fixture: lines drafted by the build from the slice's lineage (Story 4.1).*

`m_DIM_JOB` [kb:infa-r12-fixture::mapping::HR_DW.m_DIM_JOB] loads `DIM_JOB` [kb:infa-r12-fixture::target::HR_DW.DIM_JOB]; the source qualifier joins `PER_JOBS.JOB_ID = HR_ALL_POSITIONS_F.JOB_ID AND HR_ALL_POSITIONS_F.ENTRY_GRADE_ID = PER_GRADES.GRADE_ID` [kb:infa-r12-fixture::transformation_attribute::HR_DW.m_DIM_JOB.SQ_JOBS.User Defined Join].

| Line | Target column | Logic | Citations |
|---|---|---|---|
| L0001 | `HR_DW.DIM_JOB.APPROVAL_LEVEL` | as is | [kb:infa-r12-fixture::tcol::HR_DW.DIM_JOB.APPROVAL_LEVEL] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.APPROVAL_LEVEL#1] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.APPROVAL_LEVEL#2] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.APPROVAL_LEVEL#3] |
| L0002 | `HR_DW.DIM_JOB.BENCHMARK_FLAG` | as is | [kb:infa-r12-fixture::tcol::HR_DW.DIM_JOB.BENCHMARK_FLAG] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.BENCHMARK_FLAG#1] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.BENCHMARK_FLAG#2] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.BENCHMARK_FLAG#3] |
| L0003 | `HR_DW.DIM_JOB.BUSINESS_GROUP_ID` | as is | [kb:infa-r12-fixture::tcol::HR_DW.DIM_JOB.BUSINESS_GROUP_ID] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.BUSINESS_GROUP_ID#1] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.BUSINESS_GROUP_ID#2] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.BUSINESS_GROUP_ID#3] |
| L0004 | `HR_DW.DIM_JOB.CREATED_BY` | as is | [kb:infa-r12-fixture::tcol::HR_DW.DIM_JOB.CREATED_BY] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.CREATED_BY#1] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.CREATED_BY#2] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.CREATED_BY#3] |
| L0005 | `HR_DW.DIM_JOB.EMP_RIGHTS` | as is | [kb:infa-r12-fixture::tcol::HR_DW.DIM_JOB.EMP_RIGHTS] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.EMP_RIGHTS#1] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.EMP_RIGHTS#2] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.EMP_RIGHTS#3] |
| L0006 | `HR_DW.DIM_JOB.GRADE_ID` | as is | [kb:infa-r12-fixture::tcol::HR_DW.DIM_JOB.GRADE_ID] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.GRADE_ID#1] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.GRADE_ID#2] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.GRADE_ID#3] |
| L0007 | `HR_DW.DIM_JOB.GRADE_NAME` | as is | [kb:infa-r12-fixture::tcol::HR_DW.DIM_JOB.GRADE_NAME] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.GRADE_NAME#1] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.GRADE_NAME#2] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.GRADE_NAME#3] |
| L0008 | `HR_DW.DIM_JOB.GRADE_SEQUENCE` | as is | [kb:infa-r12-fixture::tcol::HR_DW.DIM_JOB.GRADE_SEQUENCE] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.GRADE_SEQUENCE#1] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.GRADE_SEQUENCE#2] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.GRADE_SEQUENCE#3] |
| L0009 | `HR_DW.DIM_JOB.JOB_DEFINITION_ID` | as is | [kb:infa-r12-fixture::tcol::HR_DW.DIM_JOB.JOB_DEFINITION_ID] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.JOB_DEFINITION_ID#1] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.JOB_DEFINITION_ID#2] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.JOB_DEFINITION_ID#3] |
| L0010 | `HR_DW.DIM_JOB.JOB_FAMILY` | LTRIM(RTRIM(ATTRIBUTE1)) | [kb:infa-r12-fixture::tcol::HR_DW.DIM_JOB.JOB_FAMILY] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.JOB_FAMILY#1] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.JOB_FAMILY#2] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.JOB_FAMILY#3] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.JOB_FAMILY#4] |
| L0011 | `HR_DW.DIM_JOB.JOB_ID` | as is | [kb:infa-r12-fixture::tcol::HR_DW.DIM_JOB.JOB_ID] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.JOB_ID#1] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.JOB_ID#2] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.JOB_ID#3] |
| L0012 | `HR_DW.DIM_JOB.JOB_KEY` | next value of the sequence SEQ_JOB_KEY | [kb:infa-r12-fixture::tcol::HR_DW.DIM_JOB.JOB_KEY] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.JOB_KEY#1] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.JOB_KEY#2] |
| L0013 | `HR_DW.DIM_JOB.JOB_NAME` | UPPER(NAME) | [kb:infa-r12-fixture::tcol::HR_DW.DIM_JOB.JOB_NAME] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.JOB_NAME#1] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.JOB_NAME#2] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.JOB_NAME#3] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.JOB_NAME#4] |
| L0014 | `HR_DW.DIM_JOB.JOB_START_DATE` | as is | [kb:infa-r12-fixture::tcol::HR_DW.DIM_JOB.JOB_START_DATE] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.JOB_START_DATE#1] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.JOB_START_DATE#2] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.JOB_START_DATE#3] |
| L0015 | `HR_DW.DIM_JOB.OLD_JOB_CODE` | as is | [kb:infa-r12-fixture::tcol::HR_DW.DIM_JOB.OLD_JOB_CODE] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.OLD_JOB_CODE#1] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.OLD_JOB_CODE#2] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.OLD_JOB_CODE#3] |
| L0016 | `HR_DW.DIM_JOB.POSITION_ID` | as is | [kb:infa-r12-fixture::tcol::HR_DW.DIM_JOB.POSITION_ID] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.POSITION_ID#1] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.POSITION_ID#2] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.POSITION_ID#3] |
| L0017 | `HR_DW.DIM_JOB.POSITION_START_DATE` | as is | [kb:infa-r12-fixture::tcol::HR_DW.DIM_JOB.POSITION_START_DATE] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.POSITION_START_DATE#1] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.POSITION_START_DATE#2] [kb:infa-r12-fixture::hop::HR_DW.DIM_JOB.POSITION_START_DATE#3] |
## Open questions

None.
