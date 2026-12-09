-- Employee and Department Database: Sample Data
-- Sample Data: 5 Departments + 25 Employees = 30 Rows

USE employee_department_db;

-- Insert Departments
INSERT INTO departments (department_name, location)
VALUES
    ('IT', 'Chennai'),
    ('HR', 'Coimbatore'),
    ('Finance', 'Bangalore'),
    ('Marketing', 'Hyderabad'),
    ('Operations', 'Mumbai');

-- Insert Employees
INSERT INTO employees
(first_name, last_name, email, salary, hire_date, is_active, department_id)
VALUES
    ('Arun', 'Kumar', 'arun.kumar@example.com', 55000.00, '2022-01-15', TRUE, 1),
    ('Anitha', 'Ravi', 'anitha.ravi@example.com', 62000.00, '2021-06-10', TRUE, 1),
    ('Ajay', 'Prakash', 'ajay.prakash@example.com', 48000.00, '2023-03-20', TRUE, 1),
    ('Bala', 'Murugan', 'bala.murugan@example.com', 45000.00, '2022-08-12', TRUE, 1),
    ('Ashwin', 'Raj', 'ashwin.raj@example.com', 72000.00, '2020-11-05', TRUE, 1),

    ('Divya', 'Shankar', 'divya.shankar@example.com', 50000.00, '2022-04-18', TRUE, 2),
    ('Kavya', 'Devi', 'kavya.devi@example.com', 58000.00, '2021-09-22', TRUE, 2),
    ('Arunima', 'Das', 'arunima.das@example.com', 42000.00, '2023-07-01', TRUE, 2),
    ('Gokul', 'Nathan', 'gokul.nathan@example.com', 39000.00, '2024-01-10', TRUE, 2),
    ('Harini', 'Mohan', 'harini.mohan@example.com', 65000.00, '2020-05-14', FALSE, 2),

    ('Karthik', 'Suresh', 'karthik.suresh@example.com', 68000.00, '2021-02-11', TRUE, 3),
    ('Lakshmi', 'Narayanan', 'lakshmi.narayanan@example.com', 75000.00, '2019-12-03', TRUE, 3),
    ('Manoj', 'Kumar', 'manoj.kumar@example.com', 52000.00, '2022-10-25', TRUE, 3),
    ('Naveen', 'Raj', 'naveen.raj@example.com', 46000.00, '2023-05-16', TRUE, 3),
    ('Priya', 'Balan', 'priya.balan@example.com', 81000.00, '2019-04-08', TRUE, 3),

    ('Rahul', 'Verma', 'rahul.verma@example.com', 47000.00, '2022-07-19', TRUE, 4),
    ('Sneha', 'Reddy', 'sneha.reddy@example.com', 59000.00, '2021-03-12', TRUE, 4),
    ('Tarun', 'Kumar', 'tarun.kumar@example.com', 43000.00, '2023-09-04', TRUE, 4),
    ('Uma', 'Devi', 'uma.devi@example.com', 54000.00, '2022-02-28', FALSE, 4),
    ('Vijay', 'Anand', 'vijay.anand@example.com', 70000.00, '2020-08-17', TRUE, 4),

    ('Akash', 'Mehta', 'akash.mehta@example.com', 49000.00, '2023-01-09', TRUE, 5),
    ('Bhavya', 'Sharma', 'bhavya.sharma@example.com', 63000.00, '2021-11-21', TRUE, 5),
    ('Chandru', 'Sekar', 'chandru.sekar@example.com', 41000.00, '2024-02-15', TRUE, 5),
    ('Deepak', 'Rao', 'deepak.rao@example.com', 56000.00, '2022-06-06', TRUE, 5),
    ('Ezhil', 'Arasan', 'ezhil.arasan@example.com', 66000.00, '2020-10-30', TRUE, 5);
