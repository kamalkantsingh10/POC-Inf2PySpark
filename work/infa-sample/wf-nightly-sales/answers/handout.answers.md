### Q1
TEST ANSWER, written by the build for the test run on the public sample (Story 3.8), not by a person: $$LOAD_FROM is the day before the run date, set in the session's parameter file.

### Q2
TEST ANSWER, written by the build for the test run on the public sample (Story 3.8), not by a person: NRM_ADDRESS writes one row per occurrence of EMAIL; EMAIL_OUT is that occurrence.

### Q3
TEST ANSWER, written by the build for the test run on the public sample (Story 3.8), not by a person: the procedure only writes an audit row and returns CUSTOMER_ID unchanged; its code is in supplied/pkg_audit_log_row.sql.

### Q4
TEST ANSWER, written by the build for the test run on the public sample (Story 3.8), not by a person: each customer orders in one currency per day, so every row of a group carries the same CURRENCY.
