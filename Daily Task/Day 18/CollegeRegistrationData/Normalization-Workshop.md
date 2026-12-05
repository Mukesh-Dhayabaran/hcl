# Normalization Workshop: College Registrations

This workshop starts with a fictional `college_registrations` spreadsheet and progressively organizes its data into First, Second, and Third Normal Form (1NF, 2NF, and 3NF).

## 1. Scenario and assumptions

- Each registration is for one student, one course, and one semester.
- A student may register for multiple courses in a semester, but may register for a particular course only once in that semester.
- Each course has one assigned faculty member, one home department, and a standard registration fee. These details do not vary by semester.
- `AmountPaid` is the amount paid toward that particular registration.
- Department names are unique in this college. Student email addresses are unique, and a semester is uniquely identified by its term and academic year.
- All names, identifiers, dates, fees, and payments below are fictional. Fees and payments are shown in generic currency units.

## 2. The unnormalized spreadsheet (UNF)

Suppose the spreadsheet begins with one row per student and stores course registrations in a repeating group:

| StudentID | StudentName | Email | StudentDeptID | StudentDepartment | Registrations (repeating group) |
|---|---|---|---|---|---|
| S1001 | Ananya Iyer | ananya.iyer@example.edu | D10 | Computer Science | (CS101, Computer Programming, D10, F201, Dr. Maya Rao, D10, Computer Science, 4 credits, 1200 fee, 2026-Fall, 2026-08-20, 1200 paid); (DB202, Database Concepts, D10, F201, Dr. Maya Rao, D10, Computer Science, 3 credits, 1500 fee, 2026-Fall, 2026-08-20, 1000 paid) |
| S1002 | Ravi Shah | ravi.shah@example.edu | D10 | Computer Science | (CS101, Computer Programming, D10, F201, Dr. Maya Rao, D10, Computer Science, 4 credits, 1200 fee, 2026-Fall, 2026-08-21, 1200 paid) |
| S1003 | Leela Nair | leela.nair@example.edu | D20 | Business | (MG110, Principles of Management, D20, F202, Prof. Arjun Mehta, D20, Business, 3 credits, 1100 fee, 2026-Fall, 2026-08-22, 1100 paid) |

This is **UNF** because `Registrations` contains multiple course-registration values in a single cell. The repeating group makes individual registrations difficult to search, sort, update, and validate.

## 3. First Normal Form (1NF)

To reach 1NF:

- Remove repeating groups.
- Store each registration in its own row.
- Ensure every cell contains a single atomic value.

The original columns are repeated for each course registration:

| StudentID | StudentName | Email | StudentDeptID | StudentDepartment | CourseID | CourseName | CourseDeptID | CourseDepartment | FacultyID | FacultyName | FacultyDeptID | FacultyDepartment | Credits | CourseFee | SemesterID | Term | AcademicYear | RegistrationDate | AmountPaid |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---:|---:|---|---|---:|---|---:|
| S1001 | Ananya Iyer | ananya.iyer@example.edu | D10 | Computer Science | CS101 | Computer Programming | D10 | Computer Science | F201 | Dr. Maya Rao | D10 | Computer Science | 4 | 1200 | 2026-Fall | Fall | 2026 | 2026-08-20 | 1200 |
| S1001 | Ananya Iyer | ananya.iyer@example.edu | D10 | Computer Science | DB202 | Database Concepts | D10 | Computer Science | F201 | Dr. Maya Rao | D10 | Computer Science | 3 | 1500 | 2026-Fall | Fall | 2026 | 2026-08-20 | 1000 |
| S1002 | Ravi Shah | ravi.shah@example.edu | D10 | Computer Science | CS101 | Computer Programming | D10 | Computer Science | F201 | Dr. Maya Rao | D10 | Computer Science | 4 | 1200 | 2026-Fall | Fall | 2026 | 2026-08-21 | 1200 |
| S1003 | Leela Nair | leela.nair@example.edu | D20 | Business | MG110 | Principles of Management | D20 | Business | F202 | Prof. Arjun Mehta | D20 | Business | 3 | 1100 | 2026-Fall | Fall | 2026 | 2026-08-22 | 1100 |

Under the stated assumptions, the candidate key for this flat table is:

**(StudentID, CourseID, SemesterID)**

No individual column identifies a registration by itself:

- `StudentID` can appear in multiple registrations.
- `CourseID` can appear in registrations for different students.
- `SemesterID` can be shared by many registrations.

The combination uniquely identifies one registration because a student cannot register for the same course more than once in the same semester.

## 4. Functional dependencies

A functional dependency means that one attribute, or a group of attributes, determines another attribute.

For example:

`StudentID → StudentName, Email, StudentDeptID`

This means a particular student ID identifies that student's name, email, and department.

The important functional dependencies are:

| Determinant | Attributes it determines |
|---|---|
| `StudentID` | `StudentName`, `Email`, `StudentDeptID` |
| `CourseID` | `CourseName`, `CourseDeptID`, `FacultyID`, `Credits`, `CourseFee` |
| `FacultyID` | `FacultyName`, `FacultyDeptID` |
| `DepartmentID` | `DepartmentName` |
| `SemesterID` | `Term`, `AcademicYear` |
| `(StudentID, CourseID, SemesterID)` | `RegistrationDate`, `AmountPaid` |

The composite registration key also determines the registration's student, course, and semester identifiers.

These dependencies reveal two important problems:

- **Partial dependencies:** A non-key attribute depends on only part of the composite registration key.
- **Transitive dependencies:** A non-key attribute depends on the key through another non-key attribute.

These problems are addressed during the 2NF and 3NF stages.

## 5. Second Normal Form (2NF)

2NF requires:

1. The table must already satisfy 1NF.
2. Every non-key attribute must depend on the whole candidate key, not just part of it.

In the flat 1NF table, some attributes depend on only part of the composite key:

- `StudentID` determines student details.
- `CourseID` determines course details.
- `SemesterID` determines semester details.

These are **partial dependencies** because only part of the composite registration key is needed to determine those attributes.

For example, Ananya's name and email appear in both of her registration rows. This creates unnecessary duplication.

To remove these partial dependencies, separate the data into the following tables:

| Table | Columns (primary key in bold) |
|---|---|
| `Student_2NF` | **StudentID**, StudentName, Email, StudentDeptID, StudentDepartment |
| `Course_2NF` | **CourseID**, CourseName, CourseDeptID, CourseDepartment, FacultyID, FacultyName, FacultyDeptID, FacultyDepartment, Credits, CourseFee |
| `Semester_2NF` | **SemesterID**, Term, AcademicYear |
| `Registration_2NF` | **StudentID**, **CourseID**, **SemesterID**, RegistrationDate, AmountPaid |

The `Registration_2NF` table has a composite primary key:

`(StudentID, CourseID, SemesterID)`

Its three key columns are also foreign keys referencing the corresponding entity tables.

The other tables use their respective single-column primary keys.

The decomposed tables contain:

- Three students.
- Three courses.
- One semester.
- Four registrations.

### Remaining transitive dependencies in 2NF

2NF removes partial dependencies, but it does not necessarily remove transitive dependencies.

The `Student_2NF` table still contains:

`StudentID → StudentDeptID → StudentDepartment`

The `Course_2NF` table still contains:

`CourseID → FacultyID → FacultyName`

`CourseID → CourseDeptID → CourseDepartment`

Similarly, faculty department details follow:

`FacultyID → FacultyDeptID → FacultyDepartment`

These are transitive dependencies because descriptive attributes depend on another non-key attribute rather than directly on the table's key.

For example, if a department name changes, the same department name may need to be updated in multiple student or course records.

These remaining dependencies are resolved in 3NF.

## 6. Third Normal Form (3NF)

3NF requires:

1. The table must already satisfy 2NF.
2. Non-key attributes must not depend transitively on a candidate key through another non-key attribute.

To remove the remaining transitive dependencies, store each department and faculty member once and reference them using their IDs.

The final relational schema is:

| Table | Attributes and keys |
|---|---|
| `Department` | **DepartmentID (PK)**, DepartmentName (unique candidate key) |
| `Student` | **StudentID (PK)**, StudentName, Email (unique candidate key), DepartmentID (FK) |
| `Faculty` | **FacultyID (PK)**, FacultyName, DepartmentID (FK) |
| `Course` | **CourseID (PK)**, CourseName, DepartmentID (FK), FacultyID (FK), Credits, CourseFee |
| `Semester` | **SemesterID (PK)**, Term, AcademicYear; `(Term, AcademicYear)` is a candidate key |
| `Registration` | **StudentID (PK, FK)**, **CourseID (PK, FK)**, **SemesterID (PK, FK)**, RegistrationDate, AmountPaid |

`PK` means Primary Key, and `FK` means Foreign Key.

The three bold columns in `Registration` together form its composite primary key.

### Candidate keys and uniqueness

A candidate key is a minimal set of attributes that uniquely identifies a row.

The final schema has these candidate keys:

| Table | Candidate keys | Selected primary key |
|---|---|---|
| Department | DepartmentID, DepartmentName | DepartmentID |
| Student | StudentID, Email | StudentID |
| Faculty | FacultyID | FacultyID |
| Course | CourseID | CourseID |
| Semester | SemesterID, (Term, AcademicYear) | SemesterID |
| Registration | (StudentID, CourseID, SemesterID) | (StudentID, CourseID, SemesterID) |

The candidate keys other than the selected primary keys are alternate candidate keys. Their uniqueness should also be enforced.

### Example rows after decomposition

The reference tables hold each fact once.

**Department**

| DepartmentID | DepartmentName |
|---|---|
| D10 | Computer Science |
| D20 | Business |

**Student**

| StudentID | StudentName | Email | DepartmentID |
|---|---|---|---|
| S1001 | Ananya Iyer | ananya.iyer@example.edu | D10 |
| S1002 | Ravi Shah | ravi.shah@example.edu | D10 |
| S1003 | Leela Nair | leela.nair@example.edu | D20 |

**Faculty**

| FacultyID | FacultyName | DepartmentID |
|---|---|---|
| F201 | Dr. Maya Rao | D10 |
| F202 | Prof. Arjun Mehta | D20 |

**Course**

| CourseID | CourseName | DepartmentID | FacultyID | Credits | CourseFee |
|---|---|---|---|---:|---:|
| CS101 | Computer Programming | D10 | F201 | 4 | 1200 |
| DB202 | Database Concepts | D10 | F201 | 3 | 1500 |
| MG110 | Principles of Management | D20 | F202 | 3 | 1100 |

**Semester**

| SemesterID | Term | AcademicYear |
|---|---|---:|
| 2026-Fall | Fall | 2026 |

**Registration**

| StudentID | CourseID | SemesterID | RegistrationDate | AmountPaid |
|---|---|---|---|---:|
| S1001 | CS101 | 2026-Fall | 2026-08-20 | 1200 |
| S1001 | DB202 | 2026-Fall | 2026-08-20 | 1000 |
| S1002 | CS101 | 2026-Fall | 2026-08-21 | 1200 |
| S1003 | MG110 | 2026-Fall | 2026-08-22 | 1100 |

## 7. Relationships and cardinalities

The final schema contains the following relationships:

- One department can have many students; each student belongs to one department.
- One department can have many faculty members; each faculty member belongs to one department.
- One department can have many courses; each course belongs to one department.
- One faculty member can be assigned to many courses; each course has one assigned faculty member.
- One student can have many registrations; each registration refers to exactly one student.
- One course can appear in many registrations; each registration refers to exactly one course.
- One semester can have many registrations; each registration refers to exactly one semester.

### ER-style relationship summary

```text
Department 1 ───────< Student
Department 1 ───────< Faculty
Department 1 ───────< Course
Faculty    1 ───────< Course

Student    1 ───────< Registration
Course     1 ───────< Registration
Semester   1 ───────< Registration
```

Here, `1` represents the one side and `<` represents the many side.

`Registration` is the linking table that models the many-to-many relationship between students and courses over semesters.

## 8. Why the final design satisfies 3NF

The final relational schema satisfies 3NF for the stated functional dependencies:

- **1NF:** Every table contains atomic values, with no repeating groups or multi-valued cells.
- **2NF:** Every non-key attribute depends on the whole candidate key. In `Registration`, `RegistrationDate` and `AmountPaid` depend on the complete composite key. The other tables use single-column primary keys.
- **3NF:** Department names are stored only in `Department`, and faculty names and department references are stored only in `Faculty`. Student, faculty, and course records refer to departments using `DepartmentID`. This removes the identified transitive dependencies.
- **Referential integrity:** Foreign keys ensure that related records refer to existing departments, students, faculty members, courses, and semesters.
- **Uniqueness:** Primary keys and alternate candidate-key constraints prevent duplicate student emails, department names, and semester term/year combinations.

This structure reduces duplicated data, helps prevent inconsistent updates, and preserves the original four registration records and their fee/payment information.

## 9. Conclusion

The normalization process transforms a flat spreadsheet into six related tables:

1. Department
2. Student
3. Faculty
4. Course
5. Semester
6. Registration

Each table stores a specific type of information, and relationships are maintained through primary and foreign keys.

The final design is in Third Normal Form under the stated assumptions and provides a structured foundation for a college registration database.