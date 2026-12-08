# Day 21: Views, Indexes, and Constraints

This task builds on the e-commerce tables from Day 20. The SQL files use the existing `ecommerce_day20` database; they do not create or seed it.

## What the scripts demonstrate

- **Business-rule CHECK constraints:** `constraints.sql` checks existing order statuses and customer emails, then defines rules that allow only `Processing`, `Shipped`, or `Delivered` order statuses and require customer emails to be non-empty and have no surrounding spaces. Its two commented negative-test inserts use an unsupported status and a blank email; run them individually only after their corresponding constraints exist, and expect each to be rejected. CHECK constraints require MySQL 8.0.16 or later.
- **Composite index and EXPLAIN:** `index_explain.sql` runs the same order lookup with `EXPLAIN` before and after creating `idx_orders_customer_date` on `(customer_id, order_date)`. The index is one-time DDL.
- **Reporting view:** `reporting_view.sql` creates `vw_order_revenue`, which reports order and customer details, item-line counts, and revenue per order, then selects the view's rows in date order.
- **Cascading delete:** `cascade_demo.sql` starts a transaction, adds a temporary order and item, deletes that order to demonstrate the existing cascade to its item, checks the result, and rolls back. Run the whole script in one session; it ends by checking that the temporary records are gone.

## Completed execution results

- **Constraints:** Created and verified `chk_orders_status` and `chk_customers_email_trimmed`. The invalid order status and blank email were both rejected with MySQL Error 3819.
- **Composite index:** Created `idx_orders_customer_date` on `(customer_id, order_date)` and retained the existing indexes. Before creation, `idx_orders_customer_id` was selected with `Using where; Using filesort`. After creation, `idx_orders_customer_date` was selected with `Using index condition; Backward index scan`. The estimated row count remained 2. These plan details do not establish a measured query-time improvement.
- **Reporting view:** Created and verified `vw_order_revenue`. It reports 20 orders and 40 item lines, with total revenue of 10,680.79.
- **Cascade demonstration:** Temporary order ID 21 had one child item. Its child count was zero after deleting the order; after rollback, there were zero temporary orders and zero temporary items. Existing sample records were preserved.

## Execution order

Run the files in this order, reviewing each step before moving on:

1. `constraints.sql` — inspect both preflight query results before applying the `ALTER TABLE` statements. The commented negative tests are separate checks to run only after the constraints have been created.
2. `index_explain.sql` — capture the first `EXPLAIN` before the `CREATE INDEX`, then capture the second `EXPLAIN` after it. Do not rerun the index creation if `idx_orders_customer_date` already exists.
3. `reporting_view.sql` — create and query the view. View creation is one-time; do not rerun it if `vw_order_revenue` already exists.
4. `cascade_demo.sql` — run as a single script in one session and let its `ROLLBACK` complete; do not commit the demonstration transaction.

The constraint, index, and view statements change the database schema and are not undone by the cascade demonstration's rollback. Review the scripts before running their one-time DDL statements.

## EXPLAIN evidence

The before/after `EXPLAIN` screenshots are saved in `evidence/explain_before_index.png` and `evidence/explain_after_index.png`.
