# E-commerce Joins and Aggregations

This SQL project demonstrates relational joins and aggregate reports using sample e-commerce data.

## Database

The `ecommerce` database contains:

- `customers` — customer contact and location details.
- `employees` — employee roles and manager relationships.
- `categories` — product categories.
- `suppliers` — supplier contact and location details.
- `products` — products, prices, stock, categories, and suppliers.
- `orders` — the customer, date, and status for each order.
- `order_items` — products, quantities, and prices for each order.

## Setup and execution

Run the files in this order against a fresh MySQL database:

1. `schema.sql` creates the `ecommerce` database and its seven tables, including keys, relationships, and constraints.
2. `seed.sql` inserts the sample customers, employees, categories, suppliers, products, orders, and order items.
3. `joins.sql` runs the ten reports.

The schema does not drop existing tables. It is intended for a fresh database; if tables already exist, table creation can fail. The seed script is intended to run once after schema creation. Running it again can fail because the sample rows reuse explicit primary and unique-key values.

## Reports

The reports:
  1. Find customers who have never placed an order.
  2. Calculate revenue for each product category.
  3. Find categories with average revenue per order above $200.
  4. Show each employee and their manager.
  5. List products and suppliers, including records without a match on either side.
  6. Count orders for each customer, including customers with none.
  7. List products for each supplier, including suppliers with no products.
  8. Calculate revenue by calendar month.
  9. Show the five customers with the highest spending.
  10. Find products that have never appeared in an order.

Reports that join to sales using inner joins include only matching activity. In particular, category revenue and average revenue reports omit categories without sales, the monthly revenue report omits months without orders containing items, and the top-spending report omits customers without qualifying orders and items. The `HAVING` condition also limits the average-revenue report to categories above its threshold. Reports using outer joins preserve the unmatched customers, suppliers, or products described in their query comments.

## SQL concepts

The reports use `INNER`, `LEFT`, and `RIGHT JOIN`, a self-join, and a `UNION` of left and right joins to include unmatched rows on both sides. They use `GROUP BY`, `HAVING`, `COUNT`, `SUM`, `AVG`, `ORDER BY`, and `LIMIT`. `WHERE` filters individual rows, including missing matches identified with `IS NULL`.

The scripts target MySQL. No expected output values or successful execution results are asserted here.
