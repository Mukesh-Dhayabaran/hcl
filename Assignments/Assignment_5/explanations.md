# Assignment 5 — SQL and Database

## Schema and relationships

The database contains three InnoDB tables:

- `Student` stores each student's name, department, unique email address, and admission date. `student_id` is its primary key.
- `Course` stores each course's name, category, and non-negative fee. `course_id` is its primary key.
- `Enrollment` associates students with courses and stores each enrollment date, status, and score. `enrollment_id` is its primary key; `student_id` and `course_id` are foreign keys to `Student` and `Course`.

Each student and each course can be associated with multiple enrollment rows. The unique constraint on `(student_id, course_id)` prevents the same student from being enrolled in the same course more than once. Checks constrain course fees to non-negative values, scores to 0–100, and enrollment statuses to the supported values. See `schema_diagram.png` for the table relationships and columns.

## Normalization

Student attributes and course attributes are stored once in their respective tables rather than repeated in each enrollment. Enrollment contains the two foreign keys and attributes specific to that student-course relationship. This separates independent entities, uses atomic column values, and avoids update anomalies from duplicating student or course details. The surrogate primary keys identify each row, and the unique student-course constraint enforces the intended relationship rule.

## Queries

The SQL script inserts 10 students, 5 courses, and 15 initial enrollments, then demonstrates:

- `WHERE`, `IN`, `BETWEEN`, and `LIKE` filters.
- An `INNER JOIN` to show student-course information for matching enrollments.
- A `LEFT JOIN` starting from `Student`, preserving students without enrollments if such rows exist.
- A course-wise report grouped by course, with `COUNT(enrollment_id)`, `AVG(score)`, and `HAVING` to show courses with at least two enrollments.

The report rounds the displayed average to two decimal places. For the initial sample data, the enrollment counts are 4 for Java Programming, 3 for Database Systems, 3 for Web Development, 2 for Python Programming, and 3 for Data Analytics.

## Representative query outputs

The initial count query returns 10 students, 5 courses, and 15 enrollments. `WHERE department = 'IT'` returns Arun Kumar, Divya, and Gokul; `LIKE 'A%'` returns Arun Kumar. The inclusive date-range query returns enrollment IDs 1001–1005. The `IN` query returns Java Programming, Python Programming, and Data Analytics.

The course-wise report returns:

| Course | Enrollment count | Average score |
|---|---:|---:|
| Java Programming | 4 | 84.25 |
| Database Systems | 3 | 82.00 |
| Web Development | 3 | 84.33 |
| Python Programming | 2 | 83.00 |
| Data Analytics | 3 | 88.67 |

Both join queries return 15 initial student-course rows for this sample data. The LEFT JOIN also retains any student without an enrollment, should the data include one.

## Transactions

All tables use InnoDB. The script creates the dedicated `assignment5_student_course` database if needed and drops/recreates its assignment tables before loading sample data. This makes the complete demonstration repeatable, but rerunning it resets those tables; use the script only with this assignment database.

The first transaction inserts enrollment `1090` and commits it. The second inserts enrollment `1091` and rolls it back. The verification query returns only `1090`, and the final enrollment count is 16: 15 initial rows plus one committed row. A rollback removes the uncommitted insert, while a commit makes its insert persist for the current database state.
