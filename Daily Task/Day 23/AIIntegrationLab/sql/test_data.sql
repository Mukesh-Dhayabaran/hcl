USE retail_analytics;

INSERT INTO customer (customer_id, customer_name) VALUES
(1, 'Alice'),
(2, 'Bob'),
(3, 'Carol'),
(4, 'David');

INSERT INTO product
(product_id, product_name, category, unit_price, stock_quantity) VALUES
(101, 'Laptop', 'Electronics', 1000.00, 5),
(102, 'Mouse', 'Electronics', 25.00, 2),
(103, 'Desk', 'Furniture', 200.00, 1),
(104, 'Chair', 'Furniture', 100.00, 10);

INSERT INTO orders (order_id, customer_id, order_date, status) VALUES
(1001, 1, '2026-01-05', 'COMPLETED'),
(1002, 1, '2026-01-20', 'PENDING'),
(1003, 2, '2026-02-03', 'COMPLETED'),
(1004, 3, '2026-02-10', 'CANCELLED'),
(1005, 2, '2026-02-15', 'COMPLETED');

INSERT INTO order_item (order_item_id, order_id, product_id, quantity) VALUES
(1, 1001, 101, 1),
(2, 1001, 102, 2),
(3, 1002, 103, 1),
(4, 1003, 102, 1),
(5, 1003, 104, 2),
(6, 1004, 103, 1),
(7, 1005, 104, 1);
