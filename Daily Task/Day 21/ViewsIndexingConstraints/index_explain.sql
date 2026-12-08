USE ecommerce_day20;

-- Baseline plan: run and save this EXPLAIN output before creating the index.
EXPLAIN
SELECT order_id, order_date, status
FROM orders
WHERE customer_id = 1
  AND order_date >= '2025-01-01 00:00:00'
  AND order_date < '2026-01-01 00:00:00'
ORDER BY order_date DESC;

-- One-time DDL: do not rerun if idx_orders_customer_date already exists.
-- customer_id is first for equality filtering; order_date follows for the date range/order.
-- The leftmost-prefix principle lets this index support lookups starting with customer_id.
CREATE INDEX idx_orders_customer_date
ON orders (customer_id, order_date);

-- After-index plan: run and save the same EXPLAIN output for comparison.
-- Compare actual plans; this script makes no performance guarantee.
EXPLAIN
SELECT order_id, order_date, status
FROM orders
WHERE customer_id = 1
  AND order_date >= '2025-01-01 00:00:00'
  AND order_date < '2026-01-01 00:00:00'
ORDER BY order_date DESC;
