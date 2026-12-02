# Assignment 1 – Functional Programming in Java

## Objective

The objective of this assignment is to demonstrate
Java functional interfaces and Stream API operations
using student records.

## Student Record

A Student record stores the student ID, name and marks.
Java records automatically provide a constructor,
accessor methods and commonly used object methods.

## Functional Interfaces

### 1. Predicate<Student>

Predicate represents a condition that accepts an
object and returns a boolean value.

In this assignment, it checks whether a student's
marks are greater than or equal to 50.

### 2. Function<Student, String>

Function accepts a Student object and produces
a String.

It converts student details into a formatted
display string containing ID, name and marks.

### 3. Consumer<String>

Consumer accepts a value and performs an operation
without returning a result.

Here, System.out::println is used to print each
formatted student record.

## Stream Operations

- stream(): Creates a stream from the student list.
- filter(): Selects students who scored 50 or above.
- map(): Converts Student objects into display strings.
- forEach(): Performs an action on each resulting element.

## Conclusion

This assignment demonstrates how functional
interfaces and the Stream API simplify collection
processing. It reduces unnecessary loops and
makes the code readable and maintainable.
