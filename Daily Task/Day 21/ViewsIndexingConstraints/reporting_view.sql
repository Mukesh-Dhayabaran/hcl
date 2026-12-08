USE ecommerce_day20;

-- One row per order. The order_items join aggregates each order's line revenue once.
-- One-time DDL: the live audit reported that this view name does not yet exist.
CREATE VIEW vw_order_revenue AS
SELECT
    o.order_id,
    o.order_date,
    o.status,
    c.customer_id,
    c.first_name,
    c.last_name,
    COUNT(oi.order_item_id) AS item_line_count,
    COALESCE(SUM(oi.unit_price * oi.quantity), 0.00) AS order_revenue
FROM orders AS o
INNER JOIN customers AS c
    ON c.customer_id = o.customer_id
LEFT JOIN order_items AS oi
    ON oi.order_id = o.order_id
GROUP BY
    o.order_id,
    o.order_date,
    o.status,
    c.customer_id,
    c.first_name,
    c.last_name;

-- Display all view columns in chronological order.
SELECT
    order_id,
    order_date,
    status,
    customer_id,
    first_name,
    last_name,
    item_line_count,
    order_revenue
FROM vw_order_revenue
ORDER BY order_date, order_id;
