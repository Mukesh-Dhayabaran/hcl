USE ecommerce_day20;

-- 1. Which customers have never placed an order?
-- LEFT JOIN plus IS NULL keeps only customer rows with no matching order.
SELECT
    c.customer_id,
    c.first_name,
    c.last_name,
    c.email
FROM customers AS c
LEFT JOIN orders AS o
    ON o.customer_id = c.customer_id
WHERE o.order_id IS NULL
ORDER BY c.customer_id;

-- 2. How much revenue has each product category generated?
-- INNER JOIN links sold products to their category; GROUP BY and SUM aggregate line revenue.
SELECT
    c.category_id,
    c.category_name,
    SUM(oi.unit_price * oi.quantity) AS category_revenue
FROM categories AS c
INNER JOIN products AS p
    ON p.category_id = c.category_id
INNER JOIN order_items AS oi
    ON oi.product_id = p.product_id
GROUP BY c.category_id, c.category_name
ORDER BY category_revenue DESC, c.category_name;

-- 3. Which categories average more than $200 of category revenue per order?
-- Aggregate each category/order once before AVG, avoiding inflation from item-level rows.
WITH category_order_values AS (
    SELECT
        c.category_id,
        c.category_name,
        o.order_id,
        SUM(oi.unit_price * oi.quantity) AS category_order_revenue
    FROM categories AS c
    INNER JOIN products AS p
        ON p.category_id = c.category_id
    INNER JOIN order_items AS oi
        ON oi.product_id = p.product_id
    INNER JOIN orders AS o
        ON o.order_id = oi.order_id
    GROUP BY c.category_id, c.category_name, o.order_id
)
SELECT
    category_id,
    category_name,
    AVG(category_order_revenue) AS average_category_revenue_per_order
FROM category_order_values
GROUP BY category_id, category_name
HAVING AVG(category_order_revenue) > 200.00
ORDER BY average_category_revenue_per_order DESC, category_name;

-- 4. Who does each employee report to?
-- A self JOIN matches each employee to another row in employees representing their manager.
SELECT
    e.employee_id,
    CONCAT(e.first_name, ' ', e.last_name) AS employee_name,
    e.job_title,
    m.employee_id AS manager_id,
    CONCAT(m.first_name, ' ', m.last_name) AS manager_name
FROM employees AS e
LEFT JOIN employees AS m
    ON m.employee_id = e.manager_id
ORDER BY e.employee_id;

-- 5. Which products and suppliers exist, including records without a match on either side?
-- LEFT JOIN plus RIGHT JOIN with UNION emulates FULL OUTER JOIN in MySQL; UNION removes matched-row repeats.
SELECT
    p.product_id,
    p.product_name,
    s.supplier_id,
    s.supplier_name
FROM products AS p
LEFT JOIN suppliers AS s
    ON s.supplier_id = p.supplier_id
UNION
SELECT
    p.product_id,
    p.product_name,
    s.supplier_id,
    s.supplier_name
FROM products AS p
RIGHT JOIN suppliers AS s
    ON s.supplier_id = p.supplier_id
ORDER BY supplier_id, product_id;

-- 6. How many orders has each customer placed, including customers with none?
-- COUNT(order_id) ignores the NULL-extended row from the LEFT JOIN, preserving zero counts.
SELECT
    c.customer_id,
    c.first_name,
    c.last_name,
    COUNT(o.order_id) AS order_count
FROM customers AS c
LEFT JOIN orders AS o
    ON o.customer_id = c.customer_id
GROUP BY c.customer_id, c.first_name, c.last_name
ORDER BY c.customer_id;

-- 7. Which products are supplied by each supplier, including suppliers with no products?
-- RIGHT JOIN preserves every supplier even when no product references it.
SELECT
    s.supplier_id,
    s.supplier_name,
    p.product_id,
    p.product_name
FROM products AS p
RIGHT JOIN suppliers AS s
    ON s.supplier_id = p.supplier_id
ORDER BY s.supplier_id, p.product_id;

-- 8. What is the revenue by calendar month?
-- Join orders to their line items and group by year/month; each line contributes revenue once.
SELECT
    DATE_FORMAT(o.order_date, '%Y-%m') AS revenue_month,
    SUM(oi.unit_price * oi.quantity) AS monthly_revenue
FROM orders AS o
INNER JOIN order_items AS oi
    ON oi.order_id = o.order_id
GROUP BY DATE_FORMAT(o.order_date, '%Y-%m')
ORDER BY revenue_month;

-- 9. Which five customers have spent the most?
-- Aggregate line revenue per customer, then sort and limit the result set.
SELECT
    c.customer_id,
    c.first_name,
    c.last_name,
    SUM(oi.unit_price * oi.quantity) AS total_spending
FROM customers AS c
INNER JOIN orders AS o
    ON o.customer_id = c.customer_id
INNER JOIN order_items AS oi
    ON oi.order_id = o.order_id
GROUP BY c.customer_id, c.first_name, c.last_name
ORDER BY total_spending DESC, c.customer_id
LIMIT 5;

-- 10. Which products have never appeared in an order item?
-- LEFT JOIN plus IS NULL finds products with no matching order-item row.
SELECT
    p.product_id,
    p.product_name,
    p.category_id,
    p.supplier_id
FROM products AS p
LEFT JOIN order_items AS oi
    ON oi.product_id = p.product_id
WHERE oi.order_item_id IS NULL
ORDER BY p.product_id;