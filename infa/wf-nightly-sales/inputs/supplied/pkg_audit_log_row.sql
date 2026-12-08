-- TEST MATERIAL, hand-written by the build for the test run on the public sample (Story 3.8).
-- Not real code from any system.
PROCEDURE LOG_ROW (P_CUSTOMER_ID IN OUT NUMBER) IS
BEGIN
  INSERT INTO AUDIT_LOG (CUSTOMER_ID, LOGGED_AT) VALUES (P_CUSTOMER_ID, SYSDATE);
END LOG_ROW;
