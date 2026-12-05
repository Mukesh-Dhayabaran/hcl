-- College Registration System
-- MySQL 8.0 schema based on the final 3NF design in Normalization-Workshop.md.
-- All sample names and values are fictional; fees and payments use generic currency units.

-- 1. Create and select the database.
CREATE DATABASE IF NOT EXISTS CollegeRegistrationDB
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE CollegeRegistrationDB;

-- 2. Create the reference tables first so dependent tables can enforce foreign keys.

-- Departments are shared by students, faculty, and courses.
CREATE TABLE Department (
    DepartmentID VARCHAR(10) NOT NULL,
    DepartmentName VARCHAR(100) NOT NULL,
    CONSTRAINT pk_department PRIMARY KEY (DepartmentID),
    CONSTRAINT uq_department_name UNIQUE (DepartmentName)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- Each student belongs to one department. Email is an alternate candidate key.
CREATE TABLE Student (
    StudentID VARCHAR(10) NOT NULL,
    StudentName VARCHAR(100) NOT NULL,
    Email VARCHAR(254) NOT NULL,
    DepartmentID VARCHAR(10) NOT NULL,
    CONSTRAINT pk_student PRIMARY KEY (StudentID),
    CONSTRAINT uq_student_email UNIQUE (Email),
    CONSTRAINT fk_student_department
        FOREIGN KEY (DepartmentID) REFERENCES Department (DepartmentID)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- Each faculty member belongs to one department.
CREATE TABLE Faculty (
    FacultyID VARCHAR(10) NOT NULL,
    FacultyName VARCHAR(100) NOT NULL,
    DepartmentID VARCHAR(10) NOT NULL,
    CONSTRAINT pk_faculty PRIMARY KEY (FacultyID),
    CONSTRAINT fk_faculty_department
        FOREIGN KEY (DepartmentID) REFERENCES Department (DepartmentID)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- Each course has one home department, one assigned faculty member, and a standard fee.
-- The CHECK constraints require positive credits and a non-negative fee.
CREATE TABLE Course (
    CourseID VARCHAR(10) NOT NULL,
    CourseName VARCHAR(150) NOT NULL,
    DepartmentID VARCHAR(10) NOT NULL,
    FacultyID VARCHAR(10) NOT NULL,
    Credits SMALLINT NOT NULL,
    CourseFee DECIMAL(10,2) NOT NULL,
    CONSTRAINT pk_course PRIMARY KEY (CourseID),
    CONSTRAINT chk_course_credits CHECK (Credits > 0),
    CONSTRAINT chk_course_fee CHECK (CourseFee >= 0),
    CONSTRAINT fk_course_department
        FOREIGN KEY (DepartmentID) REFERENCES Department (DepartmentID),
    CONSTRAINT fk_course_faculty
        FOREIGN KEY (FacultyID) REFERENCES Faculty (FacultyID)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- A semester is uniquely identified by its term and academic year.
CREATE TABLE Semester (
    SemesterID VARCHAR(20) NOT NULL,
    Term VARCHAR(20) NOT NULL,
    AcademicYear SMALLINT NOT NULL,
    CONSTRAINT pk_semester PRIMARY KEY (SemesterID),
    CONSTRAINT uq_semester_term_year UNIQUE (Term, AcademicYear),
    CONSTRAINT chk_semester_academic_year CHECK (AcademicYear > 0)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- Registration links one student, course, and semester.
-- AmountPaid is the cumulative amount paid for this registration; it can be less
-- than CourseFee to represent a partial payment. No fee-equality check is imposed.
CREATE TABLE Registration (
    StudentID VARCHAR(10) NOT NULL,
    CourseID VARCHAR(10) NOT NULL,
    SemesterID VARCHAR(20) NOT NULL,
    RegistrationDate DATE NOT NULL,
    AmountPaid DECIMAL(10,2) NOT NULL,
    CONSTRAINT pk_registration PRIMARY KEY (StudentID, CourseID, SemesterID),
    CONSTRAINT chk_registration_amount_paid CHECK (AmountPaid >= 0),
    CONSTRAINT fk_registration_student
        FOREIGN KEY (StudentID) REFERENCES Student (StudentID),
    CONSTRAINT fk_registration_course
        FOREIGN KEY (CourseID) REFERENCES Course (CourseID),
    CONSTRAINT fk_registration_semester
        FOREIGN KEY (SemesterID) REFERENCES Semester (SemesterID)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- 3. Insert the fictional workshop data in foreign-key dependency order.

INSERT INTO Department (DepartmentID, DepartmentName) VALUES
    ('D10', 'Computer Science'),
    ('D20', 'Business');

INSERT INTO Student (StudentID, StudentName, Email, DepartmentID) VALUES
    ('S1001', 'Ananya Iyer', 'ananya.iyer@example.edu', 'D10'),
    ('S1002', 'Ravi Shah', 'ravi.shah@example.edu', 'D10'),
    ('S1003', 'Leela Nair', 'leela.nair@example.edu', 'D20');

INSERT INTO Faculty (FacultyID, FacultyName, DepartmentID) VALUES
    ('F201', 'Dr. Maya Rao', 'D10'),
    ('F202', 'Prof. Arjun Mehta', 'D20');

INSERT INTO Course (CourseID, CourseName, DepartmentID, FacultyID, Credits, CourseFee) VALUES
    ('CS101', 'Computer Programming', 'D10', 'F201', 4, 1200.00),
    ('DB202', 'Database Concepts', 'D10', 'F201', 3, 1500.00),
    ('MG110', 'Principles of Management', 'D20', 'F202', 3, 1100.00);

INSERT INTO Semester (SemesterID, Term, AcademicYear) VALUES
    ('2026-Fall', 'Fall', 2026);

INSERT INTO Registration
    (StudentID, CourseID, SemesterID, RegistrationDate, AmountPaid)
VALUES
    ('S1001', 'CS101', '2026-Fall', '2026-08-20', 1200.00),
    ('S1001', 'DB202', '2026-Fall', '2026-08-20', 1000.00),
    ('S1002', 'CS101', '2026-Fall', '2026-08-21', 1200.00),
    ('S1003', 'MG110', '2026-Fall', '2026-08-22', 1100.00);

-- 4. Example queries.

-- Display all students with their department names.
SELECT
    s.StudentID,
    s.StudentName,
    s.Email,
    d.DepartmentName
FROM Student AS s
JOIN Department AS d ON d.DepartmentID = s.DepartmentID
ORDER BY s.StudentID;

-- Display all courses with assigned faculty and department.
SELECT
    c.CourseID,
    c.CourseName,
    f.FacultyName,
    d.DepartmentName,
    c.Credits,
    c.CourseFee
FROM Course AS c
JOIN Faculty AS f ON f.FacultyID = c.FacultyID
JOIN Department AS d ON d.DepartmentID = c.DepartmentID
ORDER BY c.CourseID;

-- Display every registration with its student, course, and semester identifiers.
SELECT
    StudentID,
    CourseID,
    SemesterID,
    RegistrationDate,
    AmountPaid
FROM Registration
ORDER BY SemesterID, StudentID, CourseID;

-- Display one student's registrations with course and semester details.
-- Replace S1001 with another StudentID to inspect a different student.
SELECT
    s.StudentID,
    s.StudentName,
    c.CourseID,
    c.CourseName,
    sem.SemesterID,
    sem.Term,
    sem.AcademicYear,
    r.RegistrationDate
FROM Registration AS r
JOIN Student AS s ON s.StudentID = r.StudentID
JOIN Course AS c ON c.CourseID = r.CourseID
JOIN Semester AS sem ON sem.SemesterID = r.SemesterID
WHERE s.StudentID = 'S1001'
ORDER BY sem.AcademicYear, sem.Term, c.CourseID;

-- Display the number of registrations for each course, including courses with none.
SELECT
    c.CourseID,
    c.CourseName,
    COUNT(r.CourseID) AS TotalRegistrations
FROM Course AS c
LEFT JOIN Registration AS r ON r.CourseID = c.CourseID
GROUP BY c.CourseID, c.CourseName
ORDER BY c.CourseID;

-- Display course fees, amounts paid, and the remaining balance for each registration.
-- AmountPaid can be lower than CourseFee, so partial payment balances remain visible.
SELECT
    r.StudentID,
    s.StudentName,
    r.CourseID,
    c.CourseName,
    r.SemesterID,
    c.CourseFee,
    r.AmountPaid,
    c.CourseFee - r.AmountPaid AS BalanceDue
FROM Registration AS r
JOIN Student AS s ON s.StudentID = r.StudentID
JOIN Course AS c ON c.CourseID = r.CourseID
ORDER BY r.SemesterID, r.StudentID, r.CourseID;
