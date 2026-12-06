# College Registration System ER Diagram

```mermaid
erDiagram
    Department {
        VARCHAR(10) DepartmentID PK
        VARCHAR(100) DepartmentName
    }

    Student {
        VARCHAR(10) StudentID PK
        VARCHAR(100) StudentName
        VARCHAR(254) Email
        VARCHAR(10) DepartmentID FK
    }

    Faculty {
        VARCHAR(10) FacultyID PK
        VARCHAR(100) FacultyName
        VARCHAR(10) DepartmentID FK
    }

    Course {
        VARCHAR(10) CourseID PK
        VARCHAR(150) CourseName
        VARCHAR(10) DepartmentID FK
        VARCHAR(10) FacultyID FK
        SMALLINT Credits
        DECIMAL(10,2) CourseFee
    }

    Semester {
        VARCHAR(20) SemesterID PK
        VARCHAR(20) Term
        SMALLINT AcademicYear
    }

    Registration {
        VARCHAR(10) StudentID PK, FK
        VARCHAR(10) CourseID PK, FK
        VARCHAR(20) SemesterID PK, FK
        DATE RegistrationDate
        DECIMAL(10,2) AmountPaid
    }

    Department ||--o{ Student : "has students"
    Department ||--o{ Faculty : "has faculty"
    Department ||--o{ Course : "offers courses"
    Faculty ||--o{ Course : "teaches courses"
    Student ||--o{ Registration : "makes registrations"
    Course ||--o{ Registration : "is selected in"
    Semester ||--o{ Registration : "contains registrations"
```

`Department` groups students, faculty, and courses; each of those records references exactly one department. Each course references exactly one faculty member. `Registration` connects one student, one course, and one semester; a student, course, or semester can have zero or more registrations. Its composite primary key is `(StudentID, CourseID, SemesterID)`, and each of those columns is also a foreign key.
