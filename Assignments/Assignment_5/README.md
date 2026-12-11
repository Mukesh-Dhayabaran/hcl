# Assignment 5 — SQL and Database

## 1. Project Files

The assignment contains the following files:

- **`assignment5.sql`** — Creates the database and tables, inserts sample records, executes the required SQL queries, and demonstrates transaction handling.
- **`schema_diagram.png`** — Illustrates the relationships between the Student, Course, and Enrollment tables.
- **`explanations.md`** — Documents the database design, normalization, SQL operations, and transaction behavior.

## 2. Database Schema and Relationships

The database consists of three tables:

### Student
Stores student information.

- `student_id` — Primary Key
- `student_name` — Student's name
- `department` — Student's department
- `email` — Unique email address
- `admission_date` — Date of admission

### Course
Stores available course information.

- `course_id` — Primary Key
- `course_name` — Name of the course
- `category` — Course category
- `course_fee` — Course fee

### Enrollment
Stores student course enrollment details.

- `enrollment_id` — Primary Key
- `student_id` — Foreign Key referencing `Student(student_id)`
- `course_id` — Foreign Key referencing `Course(course_id)`
- `enrollment_date` — Date of enrollment
- `status` — Enrollment status
- `score` — Student's score in the course

### Relationships

- One student can have multiple enrollments.
- One course can have multiple enrollments.
- The Enrollment table acts as an associative table between Student and Course.
- Therefore, Student and Course have a many-to-many relationship through Enrollment.

Refer to `schema_diagram.png` for the database relationship diagram.

## 3. Normalization

Normalization is the process of organizing database tables to reduce data redundancy and prevent insertion, update, and deletion anomalies.

The database follows these normalization principles:

- **First Normal Form (1NF):** Each column contains atomic values, and there are no repeating groups.
- **Second Normal Form (2NF):** Non-key attributes depend on the entire primary key.
- **Third Normal Form (3NF):** Non-key attributes depend only on the primary key and not on other non-key attributes.

Student information, course information, and enrollment details are maintained separately to avoid unnecessary duplication and improve data consistency.

## 4. SQL Queries and Operations

The assignment demonstrates the following SQL concepts:

### Filtering Operations

- **WHERE:** Filters records based on specified conditions.
- **IN:** Retrieves records matching any value from a specified list.
- **BETWEEN:** Retrieves records within an inclusive range of values.
- **LIKE:** Performs pattern matching. For example, `A%` retrieves names beginning with the letter A.

### Join Operations

- **INNER JOIN:** Retrieves records with matching values in both joined tables.
- **LEFT JOIN:** Retrieves all records from the left table, including unmatched records from the right table. Unmatched right-side columns contain NULL values.

These joins are used to display student and course enrollment information.

### Aggregate and Reporting Operations

- **GROUP BY:** Groups records based on a specified column.
- **COUNT():** Counts the number of records in each group.
- **AVG():** Calculates the average student score for each course.
- **HAVING:** Filters grouped results based on aggregate conditions.

These operations are used to generate a course-wise enrollment and performance report.

## 5. Transaction Management

The assignment demonstrates transaction handling using the InnoDB storage engine in a dedicated test database.

Two transactions are demonstrated:

### COMMIT

- A new enrollment record with ID `1090` is inserted.
- The transaction is committed using `COMMIT`.
- The inserted record is permanently saved.

### ROLLBACK

- Another enrollment record with ID `1091` is inserted.
- The transaction is cancelled using `ROLLBACK`.
- The inserted record is removed from the transaction, and the database returns to its previous state.

The final verification confirms that enrollment `1090` exists, while enrollment `1091` does not.

### ACID Properties

Transaction management follows the ACID properties:

- **Atomicity:** A transaction is completed entirely or rolled back.
- **Consistency:** Transactions maintain database constraints and integrity.
- **Isolation:** Concurrent transactions are isolated from one another according to the isolation level.
- **Durability:** Committed changes remain permanently stored.

## 6. Expected Results

| Description | Expected Result |
|---|---:|
| Total students | 10 |
| Total courses | 5 |
| Initial enrollments | 15 |
| Java Programming enrollments | 4 |
| Database Systems enrollments | 3 |
| Web Development enrollments | 3 |
| Python Programming enrollments | 2 |
| Data Analytics enrollments | 3 |
| Enrollments after transaction demonstration | 16 |

The final enrollment count is 16 because one record is committed and the second record is rolled back.

## 7. Conclusion

The Student Course Enrollment Database demonstrates relational database design, primary and foreign key constraints, normalization, SQL filtering, joins, aggregate functions, and transaction management.

The implementation provides a structured way to manage student information, course details, and enrollment records while maintaining data integrity and demonstrating reliable transaction behavior.