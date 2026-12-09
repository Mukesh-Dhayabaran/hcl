# E-commerce Views, Indexing, and Constraints

This project contains supplemental MySQL scripts for the `ecommerce` schema and sample data defined by the E-commerce Joins and Aggregations project. It does not create or seed the database. Run that project's `schema.sql` and `seed.sql` first, using a fresh database and the same MySQL server.

## What the scripts contain

- `constraints.sql` checks existing order statuses and customer emails, then adds `chk_orders_status` and `chk_customers_email_trimmed`. The checks restrict non-NULL values; in MySQL, a `CHECK` accepts an expression that evaluates to `UNKNOWN`, including expressions evaluated with `NULL`. In the referenced schema, both `orders.status` and `customers.email` are `NOT NULL`, so those column definitions also reject NULL. The preflight queries surface NULL values if the script is used with a schema that permits them. The commented negative tests are intentionally invalid examples and should be run individually only after the corresponding constraint exists. Enforced `CHECK` constraints require MySQL 8.0.16 or later.
- `index_explain.sql` runs the same order lookup with `EXPLAIN` before and after creating `idx_orders_customer_date` on `(customer_id, order_date)`. `EXPLAIN` reports optimizer choices and estimates; it does not measure execution time or prove a performance improvement.
- `reporting_view.sql` creates and queries `vw_order_revenue`, with one row per order and aggregated item-line count and revenue.
- `cascade_demo.sql` inserts a temporary order and line item, deletes the order to demonstrate the existing `ON DELETE CASCADE`, checks the child row, and rolls back. It requires the `customers`, `products`, `orders`, and `order_items` tables; at least one existing customer and product; `fk_order_items_order` configured with `ON DELETE CASCADE`; and transactional tables (InnoDB). Run the script in one session so its user variable remains available.

## Execution sequence

Use the same MySQL database/session context for the dependent scripts. Review all preflight results before applying DDL.

1. In `constraints.sql`, inspect the preflight query results, then apply the two constraint definitions once. Do not rerun them if those named constraints already exist.
2. In `index_explain.sql`, capture the first `EXPLAIN` plan before creating the index.
3. Apply the `CREATE INDEX` definition once. Do not rerun it if `idx_orders_customer_date` already exists.
4. Capture the second `EXPLAIN` plan from the same query after the index creation.
5. In `reporting_view.sql`, create and inspect `vw_order_revenue`. Creation fails if that view already exists; do not rerun without first choosing an approved view replacement procedure.
6. Run `cascade_demo.sql` last as a single script in one session and allow its `ROLLBACK` to complete. Do not commit the demonstration transaction.

The constraint, index, and view DDL are not undone by the cascade demonstration's rollback. Check for existing definitions before applying one-time DDL; rerunning a constraint or index addition can fail because its name already exists.

## Available evidence and execution status

The `evidence/explain_before_index.png` and `evidence/explain_after_index.png` files are limited snapshots of displayed EXPLAIN plans. They show differing selected-key/plan information, but do not establish the active database, MySQL server version, that the supplied index creation occurred between captures, or measured execution-time improvement. They do not document execution results for the constraint, reporting-view, or cascade scripts. No broader successful execution status is asserted by this README.
