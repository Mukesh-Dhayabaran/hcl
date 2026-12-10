# Retail Order Analytics Lab

## Purpose

Compare three Java Stream API pipelines and three MySQL reports against a
small, controlled retail dataset. `lab.Main` contains executable assertions
for the Java results, including a tie case and input-collection preservation.

## Data Model

The Java records in `java/src/main/java/lab/model` and the tables defined by
`sql/schema.sql` represent customers, products, orders, and order items.
Products supply category and unit price; order items associate products and
quantities with orders. Orders carry a customer, date, and status.

## Java Stream Requirements

1. Calculate completed-order revenue by product category using `BigDecimal`.
2. Summarize every customer with completed order count and completed
   spending, including customers with no completed orders.
3. Group products with stock quantity at most 2 by category and sort each
   category by stock quantity, then product name.

## SQL Report Requirements

`sql/reports.sql` contains:

1. Category-wise revenue from completed orders.
2. Customer-wise completed order counts and spending, including customers
   with no completed orders.
3. Monthly total, completed, pending, and cancelled order counts plus
   completed-order revenue. Order-item revenue is aggregated per order
   before joining so item counts cannot inflate order counts.

## Compile and Run Java

From the workspace root in PowerShell, compile with Java 21 and run the
assertion-based validation:

```powershell
$sources = Get-ChildItem java\src\main\java -Recurse -Filter *.java |
    ForEach-Object { $_.FullName }
javac --release 21 -d java\out $sources
java -cp java\out lab.Main
```

Successful execution prints each report and a `PASS` line for each pipeline.
The low-stock check also exercises equal-stock name ordering and verifies
that the input collections remain unchanged.

## Load and Run SQL

With MySQL 8.0 available, run these commands from the workspace root in
Command Prompt, replacing `YOUR_USER` with a MySQL account that can create
the database and read its tables. Each invocation prompts for the password:

```text
mysql --user=YOUR_USER --password < sql\schema.sql
mysql --user=YOUR_USER --password < sql\test_data.sql
mysql --user=YOUR_USER --password < sql\reports.sql
```

Load the schema and test data once into an empty `retail_analytics` database;
the inserts use fixed primary keys and are not intended to be rerun over
already-loaded rows.

## Validation Rules

The controlled dataset's expected Java results are Electronics `1075.00`
and Furniture `300.00`; customer summaries are Alice `1 / 1050.00`, Bob
`2 / 325.00`, Carol `0 / 0.00`, and David `0 / 0.00`; low-stock products
are Mouse (`2`) in Electronics and Desk (`1`) in Furniture.

The expected monthly SQL results are `2026-01`: `2 / 1 / 1 / 0 / 1050.00`
and `2026-02`: `3 / 2 / 0 / 1 / 325.00`, in total/completed/pending/
cancelled/revenue order. These independently calculated values are compared
with actual Java and SQL execution results in `AI-VALIDATION.md`; unavailable
database execution is explicitly marked rather than treated as a pass.
