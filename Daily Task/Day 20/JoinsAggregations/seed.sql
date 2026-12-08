USE ecommerce_day20;

INSERT INTO customers
    (customer_id, first_name, last_name, email, phone, city, country)
VALUES
    (1, 'Olivia', 'Bennett', 'olivia.bennett@example.com', '+1-206-555-0101', 'Seattle', 'United States'),
    (2, 'Noah', 'Patel', 'noah.patel@example.com', '+1-416-555-0102', 'Toronto', 'Canada'),
    (3, 'Emma', 'Fischer', 'emma.fischer@example.com', '+49-30-555-0103', 'Berlin', 'Germany'),
    (4, 'Liam', 'Chen', 'liam.chen@example.com', '+65-5550-0104', 'Singapore', 'Singapore'),
    (5, 'Ava', 'Thompson', 'ava.thompson@example.com', '+44-20-5550-0105', 'London', 'United Kingdom'),
    (6, 'Ethan', 'Garcia', 'ethan.garcia@example.com', '+34-91-555-0106', 'Madrid', 'Spain'),
    (7, 'Sophia', 'Kim', 'sophia.kim@example.com', '+82-2-555-0107', 'Seoul', 'South Korea'),
    (8, 'Mason', 'Dubois', 'mason.dubois@example.com', '+33-1-5550-0108', 'Paris', 'France'),
    (9, 'Isabella', 'Rossi', 'isabella.rossi@example.com', '+39-06-555-0109', 'Rome', 'Italy'),
    (10, 'Lucas', 'Silva', 'lucas.silva@example.com', '+55-11-5550-0110', 'Sao Paulo', 'Brazil'),
    (11, 'Mia', 'Andersen', 'mia.andersen@example.com', '+45-33-555-0111', 'Copenhagen', 'Denmark'),
    (12, 'James', 'Wilson', 'james.wilson@example.com', '+61-2-5550-0112', 'Sydney', 'Australia');

INSERT INTO employees
    (employee_id, first_name, last_name, job_title, manager_id, hired_on)
VALUES
    (1, 'Grace', 'Morgan', 'Chief Executive Officer', NULL, '2018-03-12'),
    (2, 'Daniel', 'Reed', 'Sales Manager', 1, '2019-06-03'),
    (3, 'Priya', 'Nair', 'Operations Manager', 1, '2020-01-20'),
    (4, 'Alex', 'Rivera', 'Account Executive', 2, '2021-08-16'),
    (5, 'Zoe', 'Campbell', 'Sales Associate', 2, '2022-04-11'),
    (6, 'Henry', 'Brooks', 'Warehouse Coordinator', 3, '2023-02-06');

INSERT INTO categories
    (category_id, category_name, description)
VALUES
    (1, 'Electronics', 'Consumer electronics and accessories'),
    (2, 'Home & Kitchen', 'Small appliances and household goods'),
    (3, 'Books', 'Fiction and general-interest books'),
    (4, 'Outdoor', 'Camping and outdoor equipment'),
    (5, 'Office', 'Furniture and office accessories');

INSERT INTO suppliers
    (supplier_id, supplier_name, contact_email, city, country)
VALUES
    (1, 'Northstar Electronics', 'sales@northstar.example.com', 'Seattle', 'United States'),
    (2, 'BrightHome Supply', 'orders@brighthome.example.com', 'Toronto', 'Canada'),
    (3, 'Paper & Story Distributors', 'trade@paperstory.example.com', 'London', 'United Kingdom'),
    (4, 'Trailwise Outfitters', 'supply@trailwise.example.com', 'Denver', 'United States'),
    (5, 'Workspace Partners', 'hello@workspace.example.com', 'Berlin', 'Germany'),
    (6, 'Harbor Wholesale', 'contact@harborwholesale.example.com', 'Sydney', 'Australia');

INSERT INTO products
    (product_id, product_name, category_id, supplier_id, unit_price, stock_quantity, is_active)
VALUES
    (1, 'Smartphone', 1, 1, 499.00, 35, TRUE),
    (2, 'Wireless Earbuds', 1, 1, 79.00, 80, TRUE),
    (3, 'Laptop', 1, 1, 999.00, 18, TRUE),
    (4, 'Digital Camera', 1, 1, 349.00, 22, TRUE),
    (5, 'Electric Kettle', 2, 2, 49.00, 50, TRUE),
    (6, 'Countertop Blender', 2, 2, 89.00, 32, TRUE),
    (7, 'Canister Vacuum', 2, 2, 229.00, 14, TRUE),
    (8, 'The Quiet Harbor', 3, 3, 19.99, 120, TRUE),
    (9, 'A Map of Tomorrow', 3, 3, 29.99, 75, TRUE),
    (10, 'Everyday Baking', 3, 3, 14.99, 64, TRUE),
    (11, 'Two-Person Tent', 4, 4, 299.00, 20, TRUE),
    (12, 'Insulated Bottle', 4, 4, 24.99, 90, TRUE),
    (13, 'Hiking Backpack', 4, 4, 89.99, 27, TRUE),
    (14, 'Ergonomic Office Chair', 5, NULL, 179.99, 16, TRUE),
    (15, 'LED Desk Lamp', 5, 5, 39.99, 40, TRUE);

INSERT INTO orders
    (order_id, customer_id, order_date, status)
VALUES
    (1, 1, '2025-01-05 10:15:00', 'Delivered'),
    (2, 2, '2025-01-10 14:30:00', 'Delivered'),
    (3, 3, '2025-01-15 09:20:00', 'Shipped'),
    (4, 4, '2025-01-20 16:45:00', 'Delivered'),
    (5, 5, '2025-01-25 11:10:00', 'Delivered'),
    (6, 6, '2025-02-02 13:00:00', 'Delivered'),
    (7, 7, '2025-02-07 08:40:00', 'Shipped'),
    (8, 8, '2025-02-12 15:25:00', 'Delivered'),
    (9, 9, '2025-02-17 10:05:00', 'Delivered'),
    (10, 10, '2025-02-22 17:30:00', 'Processing'),
    (11, 1, '2025-03-01 12:15:00', 'Delivered'),
    (12, 2, '2025-03-06 09:50:00', 'Delivered'),
    (13, 3, '2025-03-11 14:05:00', 'Shipped'),
    (14, 4, '2025-03-16 11:35:00', 'Delivered'),
    (15, 5, '2025-03-21 16:20:00', 'Delivered'),
    (16, 6, '2025-04-02 10:10:00', 'Delivered'),
    (17, 7, '2025-04-08 13:45:00', 'Shipped'),
    (18, 8, '2025-04-14 08:55:00', 'Delivered'),
    (19, 9, '2025-04-20 15:15:00', 'Processing'),
    (20, 10, '2025-04-26 12:40:00', 'Delivered');

INSERT INTO order_items
    (order_item_id, order_id, product_id, quantity, unit_price)
VALUES
    (1, 1, 3, 1, 999.00),
    (2, 1, 2, 2, 79.00),
    (3, 2, 1, 1, 499.00),
    (4, 2, 8, 1, 19.99),
    (5, 3, 4, 1, 349.00),
    (6, 3, 5, 2, 49.00),
    (7, 4, 3, 1, 999.00),
    (8, 4, 1, 1, 499.00),
    (9, 5, 2, 2, 79.00),
    (10, 5, 9, 2, 29.99),
    (11, 6, 7, 1, 229.00),
    (12, 6, 6, 1, 89.00),
    (13, 7, 11, 1, 299.00),
    (14, 7, 12, 2, 24.99),
    (15, 8, 8, 3, 19.99),
    (16, 8, 9, 1, 29.99),
    (17, 9, 14, 1, 179.99),
    (18, 9, 6, 1, 89.00),
    (19, 10, 1, 1, 499.00),
    (20, 10, 4, 1, 349.00),
    (21, 11, 3, 1, 999.00),
    (22, 11, 11, 1, 299.00),
    (23, 12, 13, 1, 89.99),
    (24, 12, 12, 1, 24.99),
    (25, 13, 5, 1, 49.00),
    (26, 13, 6, 2, 89.00),
    (27, 14, 1, 1, 499.00),
    (28, 14, 2, 1, 79.00),
    (29, 15, 8, 2, 19.99),
    (30, 15, 9, 3, 29.99),
    (31, 16, 7, 1, 229.00),
    (32, 16, 14, 1, 179.99),
    (33, 17, 11, 1, 299.00),
    (34, 17, 13, 1, 89.99),
    (35, 18, 4, 1, 349.00),
    (36, 18, 6, 1, 89.00),
    (37, 19, 2, 3, 79.00),
    (38, 19, 12, 2, 24.99),
    (39, 20, 3, 1, 999.00),
    (40, 20, 5, 2, 49.00);