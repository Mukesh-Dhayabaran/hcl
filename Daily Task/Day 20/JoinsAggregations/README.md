# Day 20: Joins and Aggregations

This task uses SQL to answer reporting questions about a small e-commerce business. The queries combine customer, product, order, and employee data to produce useful summaries and lists.

## Sample database

The `ecommerce_day20` database contains:

- `customers` — customer contact and location details.
- `employees` — employee roles and manager relationships.
- `categories` — product categories.
- `suppliers` — supplier contact and location details.
- `products` — products, prices, stock, categories, and suppliers.
- `orders` — the customer, date, and status for each order.
- `order_items` — products, quantities, and prices for each order.

## SQL files

- `schema.sql` creates the database and its tables, including their keys, relationships, and defined constraints.
- `seed.sql` inserts the sample customers, employees, categories, suppliers, products, orders, and order items.
- `joins.sql` contains ten reporting queries:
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

## Concepts practised

The queries practise `INNER`, `LEFT`, and `RIGHT JOIN`, a self-join, and a `UNION` of left and right joins to include unmatched rows on both sides. They use `GROUP BY` to form report groups and `HAVING` to filter grouped results. Aggregate functions include `COUNT`, `SUM`, and `AVG`; results are sorted with `ORDER BY` and, for the top-five report, limited with `LIMIT`. `WHERE` filters individual rows, including missing matches identified with `IS NULL`.
