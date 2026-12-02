# Assignment 2 – Modern Java Features (8–21)

## Objective

This assignment demonstrates Java Stream API,
Optional, Text Blocks and Switch Expressions using
student performance records.

## Functional Interfaces

### Predicate<Student>

Checks whether a student has scored 50 or above.
It is used with the filter() operation to identify
passed students.

### Function<Student, String>

Converts a Student object into a formatted report
row containing the student ID, name, marks and grade.

## Stream Operations

- stream(): Creates a stream from the student collection.
- filter(): Selects students who scored 50 or above.
- count(): Counts the number of passed students.
- mapToDouble(): Converts student marks into a double stream.
- summaryStatistics(): Calculates count, sum, minimum,
  maximum and average values.
- map(): Converts student objects into report rows.
- collect(): Combines the report rows into a single string.
- findFirst(): Retrieves the first matching student.

## Optional

Optional represents a value that may or may not exist.

The student search returns an Optional<Student>.
The ifPresentOrElse() method handles both successful
searches and missing students without directly
accessing a potentially null result.

## Modern Java Features

### Text Blocks

Text Blocks, introduced in Java 15, allow multiline
strings using triple quotation marks. They make
the performance report easier to format and read.

### Switch Expressions

Switch Expressions, finalized in Java 14, return
a value directly. They are used to map student
marks to grades from A to F.

## Conclusion

This assignment demonstrates how modern Java
features improve collection processing, null safety,
report generation and code readability.
