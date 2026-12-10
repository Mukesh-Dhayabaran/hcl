USE online_course_analytics;

-- Index for student enrollment searches ordered by date
CREATE INDEX idx_enrollment_student_date
ON Enrollment(student_id, enrollment_date);

-- Reporting view for student enrollment and payment details
CREATE OR REPLACE VIEW vw_student_enrollment_report AS
SELECT
    s.student_id,
    s.student_name,
    s.department,
    c.course_name,
    e.enrollment_id,
    e.enrollment_date,
    e.status AS enrollment_status,
    p.amount AS payment_amount,
    p.payment_status
FROM Student s
INNER JOIN Enrollment e
    ON s.student_id = e.student_id
INNER JOIN Course c
    ON e.course_id = c.course_id
LEFT JOIN Payment p
    ON e.enrollment_id = p.enrollment_id;