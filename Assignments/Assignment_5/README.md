# Assignment 5 — SQL and Database

## Files

- `assignment5.sql` — Creates and populates the database, runs the required queries, and demonstrates transactions.
- `schema_diagram.png` — Shows the tables and their relationships.
- `output.txt` — Contains the captured MySQL query results for submission evidence.

## Database design

The schema has three InnoDB tables: `Student`, `Course`, and `Enrollment`. Student and Course each have a primary key; Enrollment has its own primary key plus foreign keys to both tables. This models a many-to-many relationship: a student can take multiple courses, and a course can have multiple students. Unique email and student-course constraints, along with checks for fees, scores, and status values, help maintain valid data.

Student details, course details, and enrollment details are stored separately to avoid repeating data. Each table has atomic fields, and enrollment-only attributes (date, status, and score) belong to the relationship.

## Queries and sample results

The script loads 10 students, 5 courses, and 15 initial enrollments. It demonstrates `WHERE`, `IN`, `BETWEEN`, and `LIKE`; `INNER JOIN` and `LEFT JOIN`; and a course report using `GROUP BY`, `HAVING`, `COUNT(enrollment_id)`, and `AVG(score)`.

The report includes courses with at least two enrollments:

| Course | Enrollments | Average score |
|---|---:|---:|
| Java Programming | 4 | 84.25 |
| Database Systems | 3 | 82.00 |
| Web Development | 3 | 84.33 |
| Python Programming | 2 | 83.00 |
| Data Analytics | 3 | 88.67 |

Other sample results: the IT filter returns Arun Kumar, Divya, and Gokul; `LIKE 'A%'` returns Arun Kumar; the date range returns enrollment IDs 1001–1005; and the `IN` filter returns Java Programming, Python Programming, and Data Analytics.

## Transactions

Both transactions run against InnoDB tables. The script commits enrollment `1090` and rolls back enrollment `1091`; verification shows only `1090` remains, for 16 total enrollments.

The script recreates its tables on each run to make the sample data and transaction demonstration repeatable. **Running it resets the tables in the dedicated `assignment5_student_course` database.**