USE ecommerce_day20;

-- Insert a temporary order and line item, prove the order_items cascade, then roll back.
-- Run in one session so @temporary_order_id remains available throughout the demonstration.
START TRANSACTION;

INSERT INTO orders (customer_id, order_date, status)
SELECT customer_id, CURRENT_TIMESTAMP, 'Processing'
FROM customers
ORDER BY customer_id
LIMIT 1;

SET @temporary_order_id := LAST_INSERT_ID();

INSERT INTO order_items (order_id, product_id, quantity, unit_price)
SELECT @temporary_order_id, product_id, 1, unit_price
FROM products
ORDER BY product_id
LIMIT 1;

-- Confirm the temporary child row exists before deleting its parent.
SELECT order_id, COUNT(order_item_id) AS child_items_before_delete
FROM order_items
WHERE order_id = @temporary_order_id
GROUP BY order_id;

-- Delete only the temporary parent; fk_order_items_order cascades to its line item.
DELETE FROM orders
WHERE order_id = @temporary_order_id;

-- This count should be zero because the child row was cascaded away.
SELECT COUNT(*) AS child_items_after_cascade
FROM order_items
WHERE order_id = @temporary_order_id;

-- Undo the temporary insert/delete sequence; no sample business records are removed.
ROLLBACK;

-- Both counts should be zero after rollback.
SELECT
    (SELECT COUNT(*) FROM orders WHERE order_id = @temporary_order_id)
        AS remaining_temporary_orders,
    (SELECT COUNT(*) FROM order_items WHERE order_id = @temporary_order_id)
        AS remaining_temporary_items;
