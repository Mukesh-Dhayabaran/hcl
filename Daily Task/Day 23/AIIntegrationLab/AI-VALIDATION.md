# AI Validation Log

## Dataset and independent calculations

The calculations below use the four products, five orders, and seven order
items in `Main.java` and `sql/test_data.sql`. Item revenue is quantity times
the product's unit price:

- Order 1001: Laptop `1 x 1000.00` plus Mouse `2 x 25.00` = `1050.00`.
- Order 1003: Mouse `1 x 25.00` plus Chair `2 x 100.00` = `225.00`.
- Order 1005: Chair `1 x 100.00` = `100.00`.
- Only orders 1001, 1003, and 1005 are completed. Therefore completed
  category revenue is Electronics `1075.00` and Furniture `300.00`;
  customer totals are Alice `1 / 1050.00`, Bob `2 / 325.00`, Carol
  `0 / 0.00`, and David `0 / 0.00`.
- The only products with stock at most 2 are Mouse (Electronics, 2) and
  Desk (Furniture, 1).
- January has completed order 1001 and pending order 1002, giving counts
  `2 / 1 / 1 / 0` and completed revenue `1050.00`. February has completed
  orders 1003 and 1005 and cancelled order 1004, giving counts
  `3 / 2 / 0 / 1` and completed revenue `325.00`.

The monetary amounts above are calculated from the source dataset rather
than copied from pipeline output.

## Java pipelines

### Pipeline 1 — Category-wise completed revenue

- **Requirement:** Include completed orders only; multiply product unit
  price by item quantity; group revenue by product category with
  `BigDecimal`.
- **AI-generated approach:** Build order and product lookup maps, filter
  order items through their order status, calculate each item's
  `BigDecimal` revenue, and reduce revenue by category.
- **Review findings / defects:** The implementation uses the existing
  integer-ID model records and sums `BigDecimal` values. No defect was
  observed against the controlled dataset.
- **Corrections made:** None to the working pipeline.
- **Expected:** Electronics `1075.00`; Furniture `300.00`.
- **Actual execution:** Electronics `1075.00`; Furniture `300.00`.
- **Status:** PASS — compiled and executed from `lab.Main`; values and
  category set matched.

### Pipeline 2 — Customer completed-order summaries

- **Requirement:** Include all customers; count completed orders, not order
  items; sum completed spending; report zero values for customers without
  completed orders.
- **AI-generated approach:** Aggregate item spending per order, aggregate
  completed order count and spending by customer, then map over every
  customer with zero totals as the default.
- **Review findings / defects:** The current implementation counts each
  completed order once and includes customers with no completed orders. The
  task history reports that an initial suggestion used String IDs and
  `long` quantities, which did not match the existing `int`-based model
  records; the subsequent correction uses the existing records. The
  `long` completed-order count in the final summary is the aggregate count
  type, not the item quantity type.
- **Corrections made:** The project retains the corrected model-compatible
  implementation. Validation now compares the complete expected customer
  ID set as well as each name, order count, and spending amount.
- **Expected:** Alice `1 / 1050.00`; Bob `2 / 325.00`; Carol `0 / 0.00`;
  David `0 / 0.00`.
- **Actual execution:** Alice `1 / 1050.00`; Bob `2 / 325.00`; Carol
  `0 / 0`; David `0 / 0`. Numeric values matched; `BigDecimal.ZERO` prints
  without decimal scale.
- **Status:** PASS — all four customers, including both with no completed
  orders, matched.

### Pipeline 3 — Low-stock products by category

- **Requirement:** Select stock quantity at most 2, group by category, sort
  each group by stock ascending and product name alphabetically on ties,
  without mutating input.
- **AI-generated approach:** Filter the product stream, group with
  `groupingBy`, then use `collectingAndThen` to sort each collected list by
  stock quantity and product name.
- **Review findings / defects:** The pipeline produces sorted lists and
  does not mutate its input. The original `Main.java` did not yet validate
  this pipeline or its tie behavior.
- **Corrections made:** Added assertions for the exact expected category
  map and product lists; added a mutable tie-case input that confirms name
  ordering within equal stock quantities, stock ordering across unequal
  quantities, exclusion of stock 3, and input preservation.
- **Expected:** Electronics: Mouse (stock 2); Furniture: Desk (stock 1).
  Tie case names: Alpha (1), Zulu (1), Beta (2).
- **Actual execution:** Dataset results were Mouse (2) and Desk (1). Tie
  case sorted as Alpha, Zulu, Beta; both mutable inputs remained equal to
  their pre-call copies.
- **Status:** PASS — main dataset, tie case, and non-mutation assertions
  passed.

## SQL reports

The initial `sql/reports.sql` file was empty, so there were no pre-existing
SQL suggestions or execution results to review. The SQL approaches below
describe the reports added for this task. All three reports executed
successfully against the loaded database in an authenticated MySQL 8.0.43
root session using:

```sql
USE retail_analytics;
SOURCE D:/HCL/Daily Task/Day 23/AIIntegrationLab/sql/reports.sql;
```

### SQL Report 1 — Category-wise completed revenue

- **Requirement:** Sum quantity times unit price by category for completed
  orders only.
- **AI-generated approach:** Join orders to order items and products,
  filter to `COMPLETED`, and group the decimal revenue sum by category.
- **Review findings / defects:** The report file contained no query before
  this task. The new query filters completed orders before grouping and
  uses the product table's decimal unit price.
- **Corrections made:** Added the query to `sql/reports.sql`.
- **Expected:** Electronics `1075.00`; Furniture `300.00`.
- **Actual execution:** Electronics `1075.00`; Furniture `300.00`.
- **Status:** PASS — actual results matched the expected category values.

### SQL Report 2 — Customer completed-order summary

- **Requirement:** Include every customer; count completed orders once and
  sum their completed spending, including zero totals.
- **AI-generated approach:** Pre-aggregate item revenue to one row per
  order, left join completed orders from every customer, then left join the
  per-order revenue. Count the order ID rather than item rows.
- **Review findings / defects:** The initial report file was empty. The
  left-join status condition preserves customers with no completed orders;
  per-order pre-aggregation prevents orders with multiple items from
  inflating counts.
- **Corrections made:** Added the query to `sql/reports.sql`.
- **Expected:** Alice `1 / 1050.00`; Bob `2 / 325.00`; Carol `0 / 0.00`;
  David `0 / 0.00`.
- **Actual execution:** Alice `1 / 1050.00`; Bob `2 / 325.00`; Carol
  `0 / 0.00`; David `0 / 0.00`.
- **Status:** PASS — actual counts and spending matched all four expected
  customer summaries.

### SQL Report 3 — Monthly order summary

- **Requirement:** Group all orders by month; show total, completed,
  pending, and cancelled counts and completed-order revenue without
  multiplying orders by item rows.
- **AI-generated approach:** Pre-aggregate item revenue to one row per
  order, left join it to orders, conditionally sum each status count and
  completed revenue, and group by formatted year-month.
- **Review findings / defects:** The initial report file was empty. Joining
  one revenue row per order keeps `COUNT(*)` and conditional order counts
  independent of the number of items.
- **Corrections made:** Added the query to `sql/reports.sql`.
- **Expected:** `2026-01`: total 2, completed 1, pending 1, cancelled 0,
  revenue `1050.00`; `2026-02`: total 3, completed 2, pending 0, cancelled
  1, revenue `325.00`.
- **Actual execution:** `2026-01`: total 2, completed 1, pending 1,
  cancelled 0, revenue `1050.00`; `2026-02`: total 3, completed 2, pending
  0, cancelled 1, revenue `325.00`.
- **Status:** PASS — actual counts and completed revenue matched both
  expected monthly summaries.

## Java validation command and outcome

Executed from the workspace root with the installed Java 21.0.8 toolchain:

```powershell
$sources = Get-ChildItem java\src\main\java -Recurse -Filter *.java |
    ForEach-Object { $_.FullName }
javac --release 21 -d java\out $sources
java -cp java\out lab.Main
```

Compilation succeeded and `Main` printed PASS for all three pipelines.
All three SQL reports also executed successfully on MySQL 8.0.43 and
matched their independently calculated expected results. All six outputs
passed validation.
