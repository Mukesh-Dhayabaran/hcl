USE online_course_analytics;

-- 1. Demonstrate COMMIT
START TRANSACTION;

UPDATE Payment
SET amount = amount + 100
WHERE payment_id = 2001;

SELECT payment_id, amount
FROM Payment
WHERE payment_id = 2001;

COMMIT;

-- Verify committed change
SELECT payment_id, amount
FROM Payment
WHERE payment_id = 2001;

-- Restore original seed value
UPDATE Payment
SET amount = 5000.00
WHERE payment_id = 2001;

-- 2. Demonstrate ROLLBACK
START TRANSACTION;

UPDATE Payment
SET amount = amount + 500
WHERE payment_id = 2002;

SELECT payment_id, amount
FROM Payment
WHERE payment_id = 2002;

ROLLBACK;

-- Verify rollback restored original value
SELECT payment_id, amount
FROM Payment
WHERE payment_id = 2002;