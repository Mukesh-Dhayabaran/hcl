USE online_course_analytics;

-- 1. Filter students by department
SELECT * FROM Student
WHERE department = 'IT';

-- 2. Filter enrollments within a date range
SELECT * FROM Enrollment
WHERE enrollment_date BETWEEN '2025-06-01' AND '2025-06-10';

-- 3. INNER JOIN: students and their enrolled courses
SELECT s.student_name, c.course_name, e.enrollment_date, e.status
FROM Student s
INNER JOIN Enrollment e ON s.student_id = e.student_id
INNER JOIN Course c ON e.course_id = c.course_id;

-- 4. LEFT JOIN: show all students and their enrollments
SELECT s.student_name, e.enrollment_id, e.status
FROM Student s
LEFT JOIN Enrollment e ON s.student_id = e.student_id
ORDER BY s.student_id;

-- 5. GROUP BY and COUNT: number of enrollments per course
SELECT c.course_name, COUNT(e.enrollment_id) AS total_enrollments
FROM Course c
LEFT JOIN Enrollment e ON c.course_id = e.course_id
GROUP BY c.course_id, c.course_name;

-- 6. HAVING: courses with more than 3 enrollments
SELECT c.course_name, COUNT(e.enrollment_id) AS total_enrollments
FROM Course c
INNER JOIN Enrollment e ON c.course_id = e.course_id
GROUP BY c.course_id, c.course_name
HAVING COUNT(e.enrollment_id) > 3;

-- 7. SUM: total successful payment amount
SELECT SUM(amount) AS total_successful_payments
FROM Payment
WHERE payment_status = 'PAID';

-- 8. Students with incomplete payments
SELECT s.student_name, c.course_name, e.enrollment_id,
       p.amount, p.payment_status
FROM Student s
INNER JOIN Enrollment e ON s.student_id = e.student_id
INNER JOIN Course c ON e.course_id = c.course_id
LEFT JOIN Payment p ON e.enrollment_id = p.enrollment_id
WHERE p.payment_id IS NULL
   OR p.payment_status <> 'PAID'
ORDER BY s.student_id;