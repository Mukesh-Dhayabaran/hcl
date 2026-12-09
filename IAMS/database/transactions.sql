-- Transaction and concurrency demonstration for the IAMS relational schema.
-- Requires the existing iams_db schema and seeded test records.
-- Uses InnoDB transactions and row-level locking.

USE `iams_db`;

-- ============================================================
-- 1. SUCCESSFUL ASSIGNMENT TRANSACTION
-- ============================================================
-- Run this section in Session A.
-- Asset 46 is the concurrency demonstration asset.
-- Employee 26 is a valid EMPLOYEE recipient.

START TRANSACTION;

SELECT asset_id, asset_tag, status
FROM asset
WHERE asset_id = 46
FOR UPDATE;

UPDATE asset
SET status = 'ASSIGNED'
WHERE asset_id = 46
  AND status = 'AVAILABLE';

SELECT ROW_COUNT() AS asset_rows_updated;

INSERT INTO assignment (asset_id, employee_id, assignment_date)
VALUES (46, 26, CURRENT_DATE);

-- Inspect the uncommitted changes in Session A.
SELECT a.asset_id, a.status, x.assignment_id, x.employee_id
FROM asset AS a
LEFT JOIN assignment AS x
    ON x.asset_id = a.asset_id
   AND x.return_date IS NULL
WHERE a.asset_id = 46;

-- COMMIT only after confirming the update and insert.
COMMIT;


-- ============================================================
-- 2. COMPETING ASSIGNMENT TRANSACTION
-- Run this section in Session B while Session A is holding the lock on asset 46.
-- The locking read waits until Session A commits or rolls back.

START TRANSACTION;

SELECT asset_id, asset_tag, status FROM asset WHERE asset_id = 46 FOR UPDATE;

-- After Session A commits, this locking read should show ASSIGNED.
-- The guarded update should affect zero rows because the asset is no longer AVAILABLE.
UPDATE asset SET status = 'ASSIGNED' WHERE asset_id = 46 AND status = 'AVAILABLE';
SELECT ROW_COUNT() AS second_session_rows_updated;

ROLLBACK;


-- 3. FORCED FAILURE AND ROLLBACK
-- ============================================================
-- Asset 47 is reserved for the rollback demonstration.
-- Employee 999999 intentionally does not exist.
-- The database employee-role validation trigger should reject the invalid recipient.

START TRANSACTION;

SELECT asset_id, asset_tag, status
FROM asset
WHERE asset_id = 47
FOR UPDATE;

UPDATE asset
SET status = 'ASSIGNED'
WHERE asset_id = 47
  AND status = 'AVAILABLE';

SELECT ROW_COUNT() AS asset_rows_updated_before_failure;

-- Expected failure: employee 999999 is not a valid EMPLOYEE recipient.
INSERT INTO assignment (asset_id, employee_id, assignment_date)
VALUES (47, 999999, CURRENT_DATE);

-- Execute this after the expected INSERT error.
ROLLBACK;


-- ============================================================
-- 4. VERIFY ROLLBACK
-- ============================================================
-- Asset 47 must still be AVAILABLE.
-- No active assignment must exist for asset 47.

SELECT asset_id, asset_tag, status
FROM asset
WHERE asset_id = 47;

SELECT assignment_id, asset_id, employee_id, return_date
FROM assignment
WHERE asset_id = 47
  AND return_date IS NULL;

-- Final state of the successful concurrency demonstration.
SELECT asset_id, asset_tag, status
FROM asset
WHERE asset_id = 46;

SELECT assignment_id, asset_id, employee_id, assignment_date, return_date
FROM assignment
WHERE asset_id = 46
  AND return_date IS NULL;


