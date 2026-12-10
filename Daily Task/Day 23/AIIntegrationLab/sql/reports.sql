USE retail_analytics;

-- Report 1: completed revenue by product category.
SELECT
    p.category,
    CAST(SUM(oi.quantity * p.unit_price) AS DECIMAL(12, 2)) AS completed_revenue
FROM orders AS o
JOIN order_item AS oi
    ON oi.order_id = o.order_id
JOIN product AS p
    ON p.product_id = oi.product_id
WHERE o.status = 'COMPLETED'
GROUP BY p.category
ORDER BY p.category;

-- Report 2: completed order count and spending for every customer.
-- Revenue is first reduced to one row per order to avoid multiplying order counts.
WITH order_revenue AS (
    SELECT
        oi.order_id,
        SUM(oi.quantity * p.unit_price) AS revenue
    FROM order_item AS oi
    JOIN product AS p
        ON p.product_id = oi.product_id
    GROUP BY oi.order_id
)
SELECT
    c.customer_id,
    c.customer_name,
    COUNT(o.order_id) AS completed_order_count,
    CAST(COALESCE(SUM(r.revenue), 0) AS DECIMAL(12, 2)) AS completed_spending
FROM customer AS c
LEFT JOIN orders AS o
    ON o.customer_id = c.customer_id
    AND o.status = 'COMPLETED'
LEFT JOIN order_revenue AS r
    ON r.order_id = o.order_id
GROUP BY c.customer_id, c.customer_name
ORDER BY c.customer_id;

-- Report 3: monthly order counts and completed revenue.
-- Joining one pre-aggregated row per order keeps counts independent of item count.
WITH order_revenue AS (
    SELECT
        oi.order_id,
        SUM(oi.quantity * p.unit_price) AS revenue
    FROM order_item AS oi
    JOIN product AS p
        ON p.product_id = oi.product_id
    GROUP BY oi.order_id
)
SELECT
    DATE_FORMAT(o.order_date, '%Y-%m') AS order_month,
    COUNT(*) AS total_order_count,
    SUM(CASE WHEN o.status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed_order_count,
    SUM(CASE WHEN o.status = 'PENDING' THEN 1 ELSE 0 END) AS pending_order_count,
    SUM(CASE WHEN o.status = 'CANCELLED' THEN 1 ELSE 0 END) AS cancelled_order_count,
    CAST(
        SUM(CASE
                WHEN o.status = 'COMPLETED' THEN COALESCE(r.revenue, 0)
                ELSE 0
            END)
        AS DECIMAL(12, 2)
    ) AS completed_revenue
FROM orders AS o
LEFT JOIN order_revenue AS r
    ON r.order_id = o.order_id
GROUP BY DATE_FORMAT(o.order_date, '%Y-%m')
ORDER BY order_month;
