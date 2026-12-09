-- Employee and Department Database: Schema
-- Employee and Department Database

CREATE DATABASE IF NOT EXISTS employee_department_db;

USE employee_department_db;

-- Remove existing tables so the script can run from scratch
DROP TABLE IF EXISTS employees;
DROP TABLE IF EXISTS departments;

-- Departments table
CREATE TABLE departments (
                             department_id INT PRIMARY KEY AUTO_INCREMENT,
                             department_name VARCHAR(100) NOT NULL,
                             location VARCHAR(100) NOT NULL
) ENGINE=InnoDB;

-- Employees table
CREATE TABLE employees (
                           employee_id INT PRIMARY KEY AUTO_INCREMENT,
                           first_name VARCHAR(50) NOT NULL,
                           last_name VARCHAR(50) NOT NULL,
                           email VARCHAR(100) NOT NULL UNIQUE,
                           salary DECIMAL(10, 2) NOT NULL,
                           hire_date DATE NOT NULL,
                           is_active BOOLEAN NOT NULL DEFAULT TRUE,
                           department_id INT,
                           CONSTRAINT fk_employee_department
                               FOREIGN KEY (department_id)
                                   REFERENCES departments(department_id)
                                   ON DELETE SET NULL
) ENGINE=InnoDB;

