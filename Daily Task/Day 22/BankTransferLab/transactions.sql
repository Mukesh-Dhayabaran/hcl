-- Bank transfers, transactions, and row-level locking (MySQL 8.0.43)
-- Target: MySQL Server 8.0.43 with InnoDB.
-- This script uses only the bank_transfer_lab database.

-- SECTION 1: CREATE AND SEED THE BANK TRANSFER DATABASE
CREATE DATABASE IF NOT EXISTS bank_transfer_lab
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

-- Select the project database so all following objects and statements stay scoped to it.
USE bank_transfer_lab;

-- Create the account table with an InnoDB engine for transactions and row-level locks.
CREATE TABLE IF NOT EXISTS bank_accounts (
    account_id INT NOT NULL,
    account_holder VARCHAR(100) NOT NULL,
    balance DECIMAL(12, 2) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_bank_accounts PRIMARY KEY (account_id),
    CONSTRAINT chk_bank_accounts_balance_nonnegative CHECK (balance >= 0.00)
) ENGINE = InnoDB;

-- Seed three known accounts; rerunning this setup restores these rows to their starting values.
-- The upsert is limited to these sample account IDs in this project table.
INSERT INTO bank_accounts (account_id, account_holder, balance, created_at)
VALUES
    (1, 'Alex Morgan', 1000.00, '2026-01-01 09:00:00'),
    (2, 'Jordan Lee',   500.00, '2026-01-01 09:00:00'),
    (3, 'Casey Taylor', 250.00, '2026-01-01 09:00:00')
    AS seed
ON DUPLICATE KEY UPDATE
    account_holder = seed.account_holder,
    balance = seed.balance,
    created_at = seed.created_at;

-- SECTION 2: SUCCESSFUL TRANSFER OF 100.00 (COMMIT)
-- Start one transaction so the debit and credit succeed or fail together.
START TRANSACTION;

-- Show the participating balances and the total before changing either account.
SELECT account_id, account_holder, balance
FROM bank_accounts
WHERE account_id IN (1, 2)
ORDER BY account_id;

-- Record the pre-transfer total for comparison with the post-transfer total.
SELECT SUM(balance) AS total_before_transfer
FROM bank_accounts;

-- Debit account 1 only when it has enough funds to cover the transfer.
UPDATE bank_accounts
SET balance = balance - 100.00
WHERE account_id = 1
  AND balance >= 100.00;

-- Credit account 2 by the same amount.
UPDATE bank_accounts
SET balance = balance + 100.00
WHERE account_id = 2;

-- Make the debit and credit durable as one successful transfer.
COMMIT;

-- Show the participating balances after the committed transfer (expected: 900.00 and 600.00).
SELECT account_id, account_holder, balance
FROM bank_accounts
WHERE account_id IN (1, 2)
ORDER BY account_id;

-- Compare with the pre-transfer total; both totals should be 1750.00.
SELECT SUM(balance) AS total_after_transfer
FROM bank_accounts;

-- SECTION 3: FORCED CHECK-CONSTRAINT FAILURE AND EXPLICIT ROLLBACK
-- At this point account 1 is 900.00 and account 2 is 600.00 after Section 2.
-- Start a transaction whose first debit is valid but must not be kept.
START TRANSACTION;

-- Make a valid provisional debit; it remains uncommitted inside this transaction.
UPDATE bank_accounts
SET balance = balance - 25.00
WHERE account_id = 1;

-- INTENTIONAL FAILURE: -1.00 violates chk_bank_accounts_balance_nonnegative.
-- MySQL should reject this statement. Do not remove or suppress this failure.
UPDATE bank_accounts
SET balance = -1.00
WHERE account_id = 1;

-- After the expected error, execute this explicitly in the SAME connection if the client
-- stopped the script at the failed statement. This discards the provisional 25.00 debit.
ROLLBACK;

-- Verify that rollback restored the post-transfer state: account 1 = 900.00, account 2 = 600.00.
SELECT account_id, account_holder, balance
FROM bank_accounts
WHERE account_id IN (1, 2)
ORDER BY account_id;

-- Verify that no partial debit remains; the total should still be 1750.00.
SELECT SUM(balance) AS total_after_rollback
FROM bank_accounts;

-- SECTION 4: TWO-SESSION LOST UPDATE DEMONSTRATION
-- Run the following statements manually in two independent client connections.
-- Follow the exact interleaving in README.md; do not run the Session A and B blocks at once.
-- First reset account 1 manually outside either demonstration transaction:
-- UPDATE bank_accounts SET balance = 1000.00 WHERE account_id = 1;

-- SESSION A, step 1: begin A's transaction.
-- START TRANSACTION;
-- SESSION A, step 2: read 1000.00 before either session writes.
-- SELECT balance FROM bank_accounts WHERE account_id = 1;
-- SESSION B, step 1: begin B's transaction.
-- START TRANSACTION;
-- SESSION B, step 2: read the same 1000.00 before either session writes.
-- SELECT balance FROM bank_accounts WHERE account_id = 1;
-- SESSION A, step 3: based on A's read, write the absolute result of its 100.00 withdrawal.
-- UPDATE bank_accounts SET balance = 900.00 WHERE account_id = 1;
-- SESSION A, step 4: commit A's withdrawal.
-- COMMIT;
-- SESSION B, step 3: using its stale 1000.00 read, write its absolute 200.00 withdrawal result.
-- UPDATE bank_accounts SET balance = 800.00 WHERE account_id = 1;
-- SESSION B, step 4: commit B's write.
-- COMMIT;
-- Verify in either session: account 1 is 800.00, although sequential withdrawals should yield 700.00.
-- SELECT account_id, balance FROM bank_accounts WHERE account_id = 1;

-- SECTION 5: PREVENT THE LOST UPDATE WITH SELECT ... FOR UPDATE
-- Reset account 1 outside the demonstration transactions before following this procedure.
-- UPDATE bank_accounts SET balance = 1000.00 WHERE account_id = 1;
--
-- SESSION A, step 1: lock account 1 and read its current balance (1000.00).
-- START TRANSACTION;
-- SELECT balance FROM bank_accounts WHERE account_id = 1 FOR UPDATE;
-- SESSION B, step 1: begin B's transaction, then attempt the same locking read.
-- START TRANSACTION;
-- SELECT balance FROM bank_accounts WHERE account_id = 1 FOR UPDATE;
-- This SELECT in B waits while A holds the row lock.
--
-- SESSION A, step 2: withdraw 100.00 while holding the lock, then commit to release it.
-- UPDATE bank_accounts
-- SET balance = balance - 100.00
-- WHERE account_id = 1 AND balance >= 100.00;
-- COMMIT;
--
-- SESSION B's waiting SELECT ... FOR UPDATE now completes and returns the committed 900.00.
-- SESSION B, step 2: withdraw 200.00 from that current balance, then commit.
-- UPDATE bank_accounts
-- SET balance = balance - 200.00
-- WHERE account_id = 1 AND balance >= 200.00;
-- COMMIT;
-- Verify in either session: the final balance is 700.00.
-- SELECT account_id, balance FROM bank_accounts WHERE account_id = 1;
