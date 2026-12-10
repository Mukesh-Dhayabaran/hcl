USE online_course_analytics;

INSERT INTO Student VALUES
(1, 'Arun Kumar', 'IT', 'arun@example.com', '2025-01-10'),
(2, 'Priya Sharma', 'CSE', 'priya@example.com', '2025-01-12'),
(3, 'Karthik Raj', 'IT', 'karthik@example.com', '2025-02-05'),
(4, 'Divya S', 'ECE', 'divya@example.com', '2025-02-10'),
(5, 'Rahul M', 'CSE', 'rahul@example.com', '2025-03-01'),
(6, 'Sneha R', 'ECE', 'sneha@example.com', '2025-03-15'),
(7, 'Vijay P', 'IT', 'vijay@example.com', '2025-04-01'),
(8, 'Meena K', 'CSE', 'meena@example.com', '2025-04-10'),
(9, 'Ajay T', 'ECE', 'ajay@example.com', '2025-05-01'),
(10, 'Nithya V', 'CSE', 'nithya@example.com', '2025-05-15');

INSERT INTO Course VALUES
(101, 'Java Programming', 'Programming', 5000.00),
(102, 'Database Management', 'Database', 4500.00),
(103, 'Web Development', 'Development', 6000.00),
(104, 'Python Programming', 'Programming', 5500.00),
(105, 'Data Analytics', 'Analytics', 7000.00);

INSERT INTO Enrollment VALUES
(1001, 1, 101, '2025-06-01', 'ENROLLED'),
(1002, 2, 101, '2025-06-02', 'COMPLETED'),
(1003, 3, 101, '2025-06-03', 'ENROLLED'),
(1004, 4, 101, '2025-06-04', 'COMPLETED'),
(1005, 5, 102, '2025-06-05', 'ENROLLED'),
(1006, 6, 102, '2025-06-06', 'COMPLETED'),
(1007, 7, 102, '2025-06-07', 'ENROLLED'),
(1008, 8, 103, '2025-06-08', 'COMPLETED'),
(1009, 9, 103, '2025-06-09', 'ENROLLED'),
(1010, 10, 103, '2025-06-10', 'COMPLETED'),
(1011, 1, 104, '2025-06-11', 'ENROLLED'),
(1012, 2, 104, '2025-06-12', 'COMPLETED'),
(1013, 3, 105, '2025-06-13', 'ENROLLED'),
(1014, 4, 105, '2025-06-14', 'COMPLETED'),
(1015, 5, 105, '2025-06-15', 'ENROLLED');

INSERT INTO Payment VALUES
(2001, 1001, 5000.00, '2025-06-01', 'PAID'),
(2002, 1002, 5000.00, '2025-06-02', 'PAID'),
(2003, 1003, 2500.00, '2025-06-03', 'PENDING'),
(2004, 1004, 5000.00, '2025-06-04', 'PAID'),
(2005, 1005, 4500.00, '2025-06-05', 'PAID'),
(2006, 1006, 4500.00, '2025-06-06', 'PAID'),
(2007, 1007, 0.00, '2025-06-07', 'FAILED'),
(2008, 1008, 6000.00, '2025-06-08', 'PAID'),
(2009, 1009, 3000.00, '2025-06-09', 'PENDING'),
(2010, 1010, 6000.00, '2025-06-10', 'PAID'),
(2011, 1011, 5500.00, '2025-06-11', 'PAID'),
(2012, 1012, 5500.00, '2025-06-12', 'PAID'),
(2013, 1013, 3500.00, '2025-06-13', 'PENDING'),
(2014, 1014, 7000.00, '2025-06-14', 'PAID'),
(2015, 1015, 0.00, '2025-06-15', 'FAILED');