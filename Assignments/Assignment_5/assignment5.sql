-- Assignment 5: SQL and Database
-- Tested for MySQL 8.x. Run this entire script in MySQL Workbench or with SOURCE.
-- Uses a dedicated test database so transaction demonstrations do not affect other data.

CREATE DATABASE IF NOT EXISTS assignment5_student_course;
USE assignment5_student_course;

DROP TABLE IF EXISTS Enrollment;
DROP TABLE IF EXISTS Course;
DROP TABLE IF EXISTS Student;

CREATE TABLE Student (
                         student_id INT PRIMARY KEY,
                         student_name VARCHAR(100) NOT NULL,
                         department VARCHAR(50) NOT NULL,
                         email VARCHAR(120) NOT NULL UNIQUE,
                         admission_date DATE NOT NULL
) ENGINE=InnoDB;

CREATE TABLE Course (
                        course_id INT PRIMARY KEY,
                        course_name VARCHAR(100) NOT NULL,
                        category VARCHAR(50) NOT NULL,
                        course_fee DECIMAL(10,2) NOT NULL CHECK (course_fee >= 0)
) ENGINE=InnoDB;

CREATE TABLE Enrollment (
                            enrollment_id INT PRIMARY KEY,
                            student_id INT NOT NULL,
                            course_id INT NOT NULL,
                            enrollment_date DATE NOT NULL,
                            status VARCHAR(20) NOT NULL,
                            score DECIMAL(5,2) NOT NULL CHECK (score BETWEEN 0 AND 100),
                            CONSTRAINT fk_enrollment_student FOREIGN KEY (student_id)
                                REFERENCES Student(student_id),
                            CONSTRAINT fk_enrollment_course FOREIGN KEY (course_id)
                                REFERENCES Course(course_id),
                            CONSTRAINT chk_enrollment_status CHECK (status IN ('ENROLLED', 'COMPLETED', 'CANCELLED')),
                            CONSTRAINT uq_student_course UNIQUE (student_id, course_id)
) ENGINE=InnoDB;

INSERT INTO Student (student_id, student_name, department, email, admission_date) VALUES
                                                                                      (1, 'Arun Kumar', 'IT', 'arun@example.com', '2024-06-10'),
                                                                                      (2, 'Bala', 'CSE', 'bala@example.com', '2024-06-11'),
                                                                                      (3, 'Charan', 'ECE', 'charan@example.com', '2024-06-12'),
                                                                                      (4, 'Divya', 'IT', 'divya@example.com', '2024-06-13'),
                                                                                      (5, 'Ezhil', 'CSE', 'ezhil@example.com', '2024-06-14'),
                                                                                      (6, 'Farah', 'EEE', 'farah@example.com', '2024-06-15'),
                                                                                      (7, 'Gokul', 'IT', 'gokul@example.com', '2024-06-16'),
                                                                                      (8, 'Harini', 'ECE', 'harini@example.com', '2024-06-17'),
                                                                                      (9, 'Irfan', 'CSE', 'irfan@example.com', '2024-06-18'),
                                                                                      (10, 'Janani', 'EEE', 'janani@example.com', '2024-06-19');

INSERT INTO Course (course_id, course_name, category, course_fee) VALUES
                                                                      (101, 'Java Programming', 'Programming', 5000.00),
                                                                      (102, 'Database Systems', 'Database', 4500.00),
                                                                      (103, 'Web Development', 'Development', 4000.00),
                                                                      (104, 'Python Programming', 'Programming', 4800.00),
                                                                      (105, 'Data Analytics', 'Analytics', 5500.00);

INSERT INTO Enrollment (enrollment_id, student_id, course_id, enrollment_date, status, score) VALUES
                                                                                                  (1001, 1, 101, '2025-06-01', 'COMPLETED', 88),
                                                                                                  (1002, 2, 101, '2025-06-02', 'ENROLLED', 76),
                                                                                                  (1003, 3, 101, '2025-06-03', 'COMPLETED', 91),
                                                                                                  (1004, 4, 101, '2025-06-04', 'ENROLLED', 82),
                                                                                                  (1005, 5, 102, '2025-06-05', 'COMPLETED', 85),
                                                                                                  (1006, 6, 102, '2025-06-06', 'ENROLLED', 72),
                                                                                                  (1007, 7, 102, '2025-06-07', 'COMPLETED', 89),
                                                                                                  (1008, 8, 103, '2025-06-08', 'ENROLLED', 78),
                                                                                                  (1009, 9, 103, '2025-06-09', 'COMPLETED', 94),
                                                                                                  (1010, 10, 103, '2025-06-10', 'ENROLLED', 81),
                                                                                                  (1011, 1, 104, '2025-06-11', 'COMPLETED', 87),
                                                                                                  (1012, 2, 104, '2025-06-12', 'ENROLLED', 79),
                                                                                                  (1013, 3, 105, '2025-06-13', 'COMPLETED', 92),
                                                                                                  (1014, 4, 105, '2025-06-14', 'ENROLLED', 84),
                                                                                                  (1015, 5, 105, '2025-06-15', 'COMPLETED', 90);

-- Requirement 2: verify minimum data counts.
SELECT 'Student' AS table_name, COUNT(*) AS total_records FROM Student
UNION ALL
SELECT 'Course', COUNT(*) FROM Course
UNION ALL
SELECT 'Enrollment', COUNT(*) FROM Enrollment;

-- Requirement 3: WHERE
SELECT student_id, student_name, department
FROM Student
WHERE department = 'IT';

-- IN
SELECT course_id, course_name, category
FROM Course
WHERE category IN ('Programming', 'Analytics');

-- BETWEEN (inclusive date range)
SELECT enrollment_id, student_id, course_id, enrollment_date
FROM Enrollment
WHERE enrollment_date BETWEEN '2025-06-01' AND '2025-06-05';

-- LIKE
SELECT student_id, student_name, email
FROM Student
WHERE student_name LIKE 'A%';

-- Requirement 4: display matching student-course enrollments.
SELECT s.student_id, s.student_name, c.course_id, c.course_name,
       e.enrollment_date, e.status, e.score
FROM Student AS s
INNER JOIN Enrollment AS e ON e.student_id = s.student_id
INNER JOIN Course AS c ON c.course_id = e.course_id
ORDER BY s.student_id, c.course_id;

-- Keep every student in the result, even if they have no enrollment.
SELECT s.student_id, s.student_name, c.course_id, c.course_name,
       e.enrollment_date, e.status, e.score
FROM Student AS s
LEFT JOIN Enrollment AS e ON e.student_id = s.student_id
LEFT JOIN Course AS c ON c.course_id = e.course_id
ORDER BY s.student_id, c.course_id;

-- Requirement 5: course-wise enrollment and score report.
SELECT c.course_id,
       c.course_name,
       COUNT(e.enrollment_id) AS enrollment_count,
       ROUND(AVG(e.score), 2) AS average_score
FROM Course AS c
LEFT JOIN Enrollment AS e ON e.course_id = c.course_id
GROUP BY c.course_id, c.course_name
HAVING COUNT(e.enrollment_id) >= 2
ORDER BY c.course_id;

-- Requirement 6: COMMIT a test enrollment. The script recreates this
-- dedicated assignment database on each run, so the IDs remain repeatable.
START TRANSACTION;
INSERT INTO Enrollment
    (enrollment_id, student_id, course_id, enrollment_date, status, score)
VALUES
    (1090, 6, 104, '2025-06-16', 'COMPLETED', 86.50);
COMMIT;

SELECT enrollment_id, student_id, course_id, status, score
FROM Enrollment
WHERE enrollment_id = 1090;

-- ROLLBACK a second test enrollment.
START TRANSACTION;
INSERT INTO Enrollment
    (enrollment_id, student_id, course_id, enrollment_date, status, score)
VALUES
    (1091, 7, 105, '2025-06-17', 'ENROLLED', 91.25);
ROLLBACK;

-- Only the committed enrollment should be present.
SELECT enrollment_id, student_id, course_id, status, score
FROM Enrollment
WHERE enrollment_id IN (1090, 1091)
ORDER BY enrollment_id;

SELECT COUNT(*) AS enrollments_after_transactions
FROM Enrollment;