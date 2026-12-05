# College Registration System

## Overview

A relational database system developed using MySQL to manage college registration information. It organizes student, department, faculty, course, semester, and registration details into separate, related tables.

## Database Structure

The database contains six tables:

- **Department:** Stores department information.
- **Student:** Stores student details.
- **Faculty:** Stores faculty information.
- **Course:** Stores course details, fees, and associated faculty and department.
- **Semester:** Stores semester and academic year information.
- **Registration:** Maintains student course registrations, registration dates, and payment details.

## Features

- Maintains relationships between students, courses, faculty, and departments.
- Uses primary keys, foreign keys, and constraints to ensure data integrity.
- Prevents duplicate course registrations within the same semester.
- Supports partial payments and outstanding balance calculations.
- Provides SQL queries to retrieve student, course, registration, and payment information.

## Technologies Used

- MySQL 8.0
- SQL
- InnoDB