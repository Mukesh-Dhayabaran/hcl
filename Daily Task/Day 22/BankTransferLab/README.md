# Bank Transfer and Transaction Locking

This project demonstrates bank transfers, SQL transactions, ACID properties, rollback, concurrency, and row-level locking with MySQL Server 8.0.43 and InnoDB. It creates and uses only the `bank_transfer_lab` database and its `bank_accounts` table. The SQL demonstrations have been executed using MySQL CLI against MySQL Server 8.0.43. Evidence screenshots are available in `evidence/`.

## Database setup and execution order

1. Open `transactions.sql` in a MySQL client and connect to a local MySQL Server 8.0.43 instance.
2. Execute the setup section through the seed `INSERT`. It creates `bank_transfer_lab`, selects it, creates `bank_accounts` with a non-negative `CHECK` constraint, and seeds three deterministic accounts:

   | Account | Holder | Starting balance |
   |---|---|---:|
   | 1 | Alex Morgan | 1000.00 |
   | 2 | Jordan Lee | 500.00 |
   | 3 | Casey Taylor | 250.00 |

   The setup is scoped to this database. Re-running the seed upserts only these three IDs and resets them to the listed values.
3. Execute the successful transfer section, then follow the forced-failure section carefully. The failure is intentional and may stop script execution in Workbench.
4. Run each two-session demonstration using the exact sequence below. The SQL file also contains the labelled statements for copying into each connection; these blocks are comments and are not executed automatically.

The script has been demonstrated against MySQL Server 8.0.43. It does not connect to or alter any database other than `bank_transfer_lab`.

## Successful transfer: `COMMIT`

In the successful transfer section, one transaction reads the starting balances and total, debits account 1 by `100.00`, credits account 2 by `100.00`, and commits both updates together.

| Point | Account 1 | Account 2 | Total across all accounts |
|---|---:|---:|---:|
| Before transfer | 1000.00 | 500.00 | 1750.00 |
| After `COMMIT` | 900.00 | 600.00 | 1750.00 |

The `SUM(balance)` queries before and after the transfer should both show `1750.00`.

## Forced failure: `ROLLBACK`

After the committed transfer, account 1 is `900.00` and account 2 is `600.00`. The rollback demonstration starts a new transaction, makes a valid provisional `25.00` debit from account 1, and then attempts to set that account's balance to `-1.00`. The latter statement is deliberately invalid and should fail the `chk_bank_accounts_balance_nonnegative` constraint. The script does not hide the error or restore the balance by another update.

The MySQL client may stop executing the remaining script after the expected error. If it does:

1. Keep the same connection/session open. The transaction is still active because a failed statement does not itself roll back the preceding debit.
2. Execute `ROLLBACK;` manually in that same session.
3. Execute the two verification `SELECT` queries immediately after `ROLLBACK` in `transactions.sql`.

If Workbench continues after the statement error, the script's explicit `ROLLBACK` and verification queries perform the same steps. Expected verification results are account 1 = `900.00`, account 2 = `600.00`, and total = `1750.00`.

## Preparing two independent sessions

Open two separate MySQL CLI or Workbench connections to the same MySQL server and database, both using `bank_transfer_lab`. They must be independent sessions, not two query tabs sharing one connection. In each session, run `USE bank_transfer_lab;` if it is not already the selected schema. Execute the statements below in the stated interleaving; do not run either session's whole block before the other session's reads.

## Lost update: two-session procedure

First, in either session while both are idle, reset account 1:

```sql
UPDATE bank_accounts SET balance = 1000.00 WHERE account_id = 1;
```

Then perform this exact order:

| Order | Session | Statement/action | Expected balance/read |
|---:|:---:|---|---:|
| 1 | A | `START TRANSACTION;` | — |
| 2 | A | `SELECT balance FROM bank_accounts WHERE account_id = 1;` | A reads `1000.00` |
| 3 | B | `START TRANSACTION;` | — |
| 4 | B | `SELECT balance FROM bank_accounts WHERE account_id = 1;` | B reads `1000.00` |
| 5 | A | `UPDATE bank_accounts SET balance = 900.00 WHERE account_id = 1;` | A's uncommitted value is `900.00` |
| 6 | A | `COMMIT;` | Committed balance is `900.00` |
| 7 | B | `UPDATE bank_accounts SET balance = 800.00 WHERE account_id = 1;` | B writes from its stale `1000.00` read |
| 8 | B | `COMMIT;` | Final balance is `800.00` |
| 9 | Either | `SELECT account_id, balance FROM bank_accounts WHERE account_id = 1;` | `800.00` |

The correct result for both withdrawals applied in sequence is `1000.00 - 100.00 - 200.00 = 700.00`. Session B's absolute assignment of `800.00`, calculated from its earlier `1000.00` read, overwrites the effect of A's committed withdrawal. That is the lost update.

## Corrected procedure: `SELECT ... FOR UPDATE`

Reset account 1 to `1000.00` again while both sessions are idle:

```sql
UPDATE bank_accounts SET balance = 1000.00 WHERE account_id = 1;
```

Then follow this exact order. Leave Session B's locking `SELECT` running while it waits; do not cancel it.

| Order | Session | Statement/action | Expected balance/read |
|---:|:---:|---|---:|
| 1 | A | `START TRANSACTION;` | — |
| 2 | A | `SELECT balance FROM bank_accounts WHERE account_id = 1 FOR UPDATE;` | A reads `1000.00` and locks the row |
| 3 | B | `START TRANSACTION;` | — |
| 4 | B | `SELECT balance FROM bank_accounts WHERE account_id = 1 FOR UPDATE;` | B waits for A's row lock |
| 5 | A | `UPDATE bank_accounts SET balance = balance - 100.00 WHERE account_id = 1 AND balance >= 100.00;` | A's uncommitted balance is `900.00` |
| 6 | A | `COMMIT;` | `900.00` is committed and A releases the lock |
| 7 | B | Let its waiting `SELECT ... FOR UPDATE` finish | B reads the current committed balance, `900.00` |
| 8 | B | `UPDATE bank_accounts SET balance = balance - 200.00 WHERE account_id = 1 AND balance >= 200.00;` | B's uncommitted balance is `700.00` |
| 9 | B | `COMMIT;` | Final balance is `700.00` |
| 10 | Either | `SELECT account_id, balance FROM bank_accounts WHERE account_id = 1;` | `700.00` |

Under InnoDB `REPEATABLE READ`, an ordinary `SELECT` is a consistent read based on the transaction's snapshot. `SELECT ... FOR UPDATE` is a locking/current read. If another transaction holds a conflicting row lock, the locking read can wait; after the lock is released, it reads the latest committed row version. In this procedure, Session B's ordinary read can still return its snapshot value of `1000.00`, while its waiting `SELECT ... FOR UPDATE` returns the newly committed `900.00`. B's subsequent withdrawal is based on that current value, preserving both updates.

After both withdrawals, account 1 is `700.00`. With accounts 2 and 3 unchanged at `600.00` and `250.00`, respectively, the total balance is `1550.00`.

## ACID properties demonstrated

- **Atomicity:** The transfer's debit and credit commit together. The failed-check example explicitly rolls back its valid provisional debit.
- **Consistency:** The non-negative balance `CHECK` rejects an invalid account state, and the transfer preserves the total balance.
- **Isolation:** The two-session demonstration exposes a lost update when both sessions make absolute writes from stale reads; the locking-read procedure serializes those withdrawals.
- **Durability:** The committed transfer and withdrawals remain after their transactions finish.

## Evidence screenshots

The screenshots below are existing MySQL CLI evidence. Their contents do not all show every step or expected result in the procedures above; the limitations are noted for each image.

| File | Visible commands and results | Demonstration and limitation |
|---|---|---|
| [`evidence/1-Initial-state.png`](evidence/1-Initial-state.png) | Starts a transaction, subtracts `100.00` from account 1, adds `100.00` to account 2, selects the resulting balances (`900.00` and `600.00`), commits, and selects all three accounts (`900.00`, `600.00`, `250.00`). | Supports the committed transfer result. It does not show the starting balances or the total-balance query. |
| [`evidence/2-commit-transfer.png`](evidence/2-commit-transfer.png) | Updates the three accounts to `1000.00`, `500.00`, and `250.00`, selects those balances, and shows `SUM(balance) = 1750.00`. | Supports the reset/initial-state values and initial total. It does not show the transfer, committed post-transfer balances, or a before-and-after total comparison. |
| [`evidence/3-rollback-check-failure.png`](evidence/3-rollback-check-failure.png) | Shows account 1 at `900.00`, starts a transaction, provisionally debits it to `875.00`, gets error 3819 for the `-1.00` update, shows `875.00` before rollback, executes `ROLLBACK`, and then shows account 1 at `900.00`. | Supports the rejected constraint update and restoration by rollback. It does not show account 2 or the post-rollback total. |
| [`evidence/4-lost-update-two-sessions.png`](evidence/4-lost-update-two-sessions.png) | Shows two connections (IDs 34 and 35), transactions, reads of `900.00`, writes of `800.00` and `700.00`, and subsequent reads including `700.00`. | Shows concurrent sessions and differing writes, but it does not show the documented lost-update sequence: both sessions reading `1000.00`, A writing `900.00`, B overwriting with `800.00`, and final `800.00`. It is not evidence of that stated outcome. |
| [`evidence/5-for-update-two-sessions.png`](evidence/5-for-update-two-sessions.png) | Shows Session A resetting account 1 to `1000.00`, selecting it `FOR UPDATE`, decrementing it to `900.00`, and committing. Session B shows an ordinary read of `1000.00`, then a locking read of `900.00` after waiting, a `200.00` withdrawal to `700.00`, and commit. The image also shows account 1 at `700.00` and total balance `1550.00`. | Supports the stale snapshot versus locking/current read behavior and the final locking-demo results. |
