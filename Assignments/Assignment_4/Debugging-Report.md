# Debugging Report

## 1. Objective

To identify and correct a logical error in a Java application using IntelliJ IDEA debugging tools and understand how to analyse Java exception stack traces.

## 2. Issue Identified

An incorrect average calculation was observed in the Student Marks Analyzer application.

The original statement was:

```java
double average = total / count;
```

Since both operands were integers, Java performed integer division and discarded the fractional part of the result.

## 3. Debugging Process

- Set a breakpoint at the average calculation statement in `ScoreAnalyzer.java`.
- Executed the application in Debug mode using IntelliJ IDEA.
- Inspected the local variables in the debugger.
- Observed that `total = 306` and `count = 4`.
- Stepped over the calculation and found that the resulting average was `76.0` instead of `76.5`.
- Identified integer division as the root cause.

## 4. Corrective Action

Modified the calculation by explicitly converting the total to a `double`:

```java
double average = (double) total / count;
```

This ensures floating-point division and preserves the fractional part of the result.

## 5. Stack Trace Analysis

A `NumberFormatException` can occur when attempting to convert a non-numeric string into an integer using `Integer.parseInt()`.

**Cause:** Invalid numeric input.

**Debugging approach:** Inspect the input value before conversion and validate it to ensure that it contains a valid integer.

## 6. Result

The logical error was identified and corrected successfully. IntelliJ IDEA breakpoints and variable inspection helped locate the issue. Stack trace analysis provided an understanding of identifying exception types and tracing their possible source.

## 7. Verification Results

The project was verified using Maven commands.

| Command | Result |
|---|---|
| `mvn clean test` | BUILD SUCCESS |
| `mvn package` | BUILD SUCCESS |

**JUnit Test Summary:**
- Tests executed: 3
- Passed: 3
- Failed: 0
- Errors: 0
- Skipped: 0

The application compiled successfully, all unit tests passed, and the executable JAR artifact was generated successfully.