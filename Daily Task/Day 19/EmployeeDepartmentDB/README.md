# Employee and Department Database

## Purpose

This project defines an employee and department database, loads sample records, and demonstrates filtering, sorting, joins, updates, deletes, and transaction rollback.

## Prerequisites

A MySQL server and client are required. The SQL files do not establish a specific MySQL version.

## Setup and execution

Run the files in this order:

1. `schema.sql` creates the database and tables.
2. `seed.sql` inserts five departments and 25 employees.
3. `queries.sql` runs the example queries and transaction demonstrations.

**Warning:** `schema.sql` drops and recreates the `employees` and `departments` tables. Running it deletes existing data in those tables.

**Warning:** Run `seed.sql` once after creating the schema. It is not designed to be rerun and may fail on duplicate employee email addresses.

The query file demonstrates employee filtering and sorting, department joins, and temporary update and delete operations that are rolled back after verification.
