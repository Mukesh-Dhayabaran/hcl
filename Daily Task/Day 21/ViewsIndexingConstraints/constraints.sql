USE ecommerce;

-- Check existing orders before adding the approved status constraint.
SELECT status, COUNT(*) AS row_count
FROM orders
GROUP BY status
HAVING status IS NULL
    OR status NOT IN ('Processing', 'Shipped', 'Delivered');

-- Check customer emails for blank values or leading/trailing spaces.
SELECT customer_id, email
FROM customers
WHERE email IS NULL
   OR OCTET_LENGTH(email) = 0
   OR OCTET_LENGTH(email) <> OCTET_LENGTH(TRIM(email));

-- One-time DDL: add the approved business-rule constraints after reviewing preflight results.
ALTER TABLE orders
ADD CONSTRAINT chk_orders_status
CHECK (status IN ('Processing', 'Shipped', 'Delivered'));

ALTER TABLE customers
ADD CONSTRAINT chk_customers_email_trimmed
CHECK (
    OCTET_LENGTH(email) > 0
    AND OCTET_LENGTH(email) = OCTET_LENGTH(TRIM(email))
);

-- NEGATIVE TEST 1 (INTENTIONALLY FAILING): copy and run this INSERT by itself after its constraint succeeds.
-- Expected error: CHECK constraint 'chk_orders_status' is violated.
-- INSERT INTO orders (customer_id, order_date, status)
-- VALUES (
--     (SELECT customer_id FROM customers ORDER BY customer_id LIMIT 1),
--     '2025-05-01 10:00:00',
--     'Unknown'
-- );

-- NEGATIVE TEST 2 (INTENTIONALLY FAILING): copy and run this INSERT by itself after its constraint succeeds.
-- Expected error: CHECK constraint 'chk_customers_email_trimmed' is violated.
-- INSERT INTO customers
--     (first_name, last_name, email, phone, city, country)
-- VALUES
--     ('Test', 'Invalid', '', '', 'Test City', 'Test Country');
