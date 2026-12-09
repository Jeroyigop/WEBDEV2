-- Safety: run only as a DBA on a disposable schema named webdev2_week16_test.
-- This script creates no production cleanup procedure or cascade.
CREATE DATABASE IF NOT EXISTS webdev2_week16_test
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'webdev2_week16_test'@'localhost'
    IDENTIFIED BY 'REPLACE_WITH_A_LOCAL_TEST_SECRET';

GRANT SELECT, INSERT, UPDATE, DELETE
    ON webdev2_week16_test.*
    TO 'webdev2_week16_test'@'localhost';
