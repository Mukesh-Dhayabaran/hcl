-- ============================================================
-- Employee and Department Database: CRUD Queries
-- Employee and Department Database
-- File: queries.sql
-- ============================================================

USE employee_department_db;

-- ============================================================
-- PART 1: FILTERING AND SORTING (12 QUESTIONS)
-- ============================================================

-- Q1. Display all employees earning between 45,000 and 65,000.
SELECT *
FROM employees
WHERE salary BETWEEN 45000 AND 65000;


-- Q2. Display employees whose first names start with 'A'.
SELECT *
FROM employees
WHERE first_name LIKE 'A%';


-- Q3. Display employees belonging to IT, Finance, or HR departments.
SELECT e.employee_id, e.first_name, e.last_name,
       d.department_name
FROM employees e
JOIN departments d
    ON e.department_id = d.department_id
WHERE d.department_name IN ('IT', 'Finance', 'HR');


-- Q4. Display employees hired between January 2021 and December 2022.
SELECT *
FROM employees
WHERE hire_date BETWEEN '2021-01-01' AND '2022-12-31';


-- Q5. Display employees whose last names contain 'an'.
SELECT *
FROM employees
WHERE last_name LIKE '%an%';


-- Q6. Display employees who do not belong to any department.
SELECT *
FROM employees
WHERE department_id IS NULL;


-- Q7. Display all active employees ordered by salary (highest first).
SELECT *
FROM employees
WHERE is_active = TRUE
ORDER BY salary DESC;


-- Q8. Display the five highest-paid employees.
SELECT *
FROM employees
ORDER BY salary DESC
LIMIT 5;


-- Q9. Display employees earning more than 50,000
-- and belonging to the IT department.
SELECT e.employee_id, e.first_name, e.last_name,
       e.salary, d.department_name
FROM employees e
JOIN departments d
    ON e.department_id = d.department_id
WHERE e.salary > 50000
  AND d.department_name = 'IT';


-- Q10. Display inactive employees.
SELECT *
FROM employees
WHERE is_active = FALSE;


-- Q11. Display employees whose first names start with
-- A, D, or K.
SELECT *
FROM employees
WHERE first_name LIKE 'A%'
   OR first_name LIKE 'D%'
   OR first_name LIKE 'K%';


-- Q12. Display the three most recently hired employees.
SELECT *
FROM employees
ORDER BY hire_date DESC
LIMIT 3;


-- ============================================================
-- PART 2: SAFE UPDATE USING TRANSACTION
-- ============================================================

-- Example: Temporarily increase employee 1's salary.
START TRANSACTION;

UPDATE employees
SET salary = salary + 5000
WHERE employee_id = 1;

-- Verify the change before deciding.
SELECT employee_id, first_name, last_name, salary
FROM employees
WHERE employee_id = 1;

-- Undo the change for demonstration.
ROLLBACK;

-- Verify that the original salary is restored.
SELECT employee_id, first_name, last_name, salary
FROM employees
WHERE employee_id = 1;


-- ============================================================
-- PART 3: SAFE DELETE USING TRANSACTION
-- ============================================================

-- Example: Temporarily delete employee 25.
START TRANSACTION;

DELETE FROM employees
WHERE employee_id = 25;

-- Verify the deletion inside the transaction.
SELECT *
FROM employees
WHERE employee_id = 25;

-- Restore the deleted record.
ROLLBACK;

-- Verify that employee 25 exists again.
SELECT *
FROM employees
WHERE employee_id = 25;


-- ============================================================
-- END OF EMPLOYEE AND DEPARTMENT QUERIES
-- ============================================================
