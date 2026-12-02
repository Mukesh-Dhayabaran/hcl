package com.hcl.training.assignment2;

import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class Assignment2 {

    public static void main(String[] args) {

        List<Student> students = List.of(
                new Student(101, "Arun", 85.5),
                new Student(102, "Bala", 42.0),
                new Student(103, "Charan", 76.0),
                new Student(104, "Deepak", 35.5),
                new Student(105, "Ezhil", 91.0),
                new Student(106, "Gokul", 68.5),
                new Student(107, "Hari", 49.0),
                new Student(108, "Karthik", 55.0),
                new Student(109, "Manoj", 88.0),
                new Student(110, "Naveen", 30.0)
        );

        // Predicate: Identify passed students
        Predicate<Student> passedStudent =
                student -> student.marks() >= 50;

        // Count passed students
        long passedCount = students.stream()
                .filter(passedStudent)
                .count();

        // Calculate highest mark and average mark
        DoubleSummaryStatistics statistics = students.stream()
                .mapToDouble(Student::marks)
                .summaryStatistics();

        double highestMark = statistics.getMax();
        double averageMark = statistics.getAverage();

        // Function: Convert each student into a report row
        Function<Student, String> studentRow = student ->
                String.format(
                        "%-6d %-12s %-8.2f %s",
                        student.studentId(),
                        student.name(),
                        student.marks(),
                        calculateGrade(student.marks())
                );

        String studentDetails = students.stream()
                .map(studentRow)
                .collect(Collectors.joining("\n"));

        // Java Text Block: Generate the report
        String report = """
                ==============================================
                       STUDENT PERFORMANCE REPORT
                ==============================================

                Total Students : %d
                Passed Students: %d
                Highest Marks  : %.2f
                Average Marks  : %.2f

                STUDENT DETAILS
                ----------------------------------------------
                ID     Name         Marks    Grade
                ----------------------------------------------
                %s
                ==============================================
                """.formatted(
                students.size(),
                passedCount,
                highestMark,
                averageMark,
                studentDetails
        );

        System.out.println(report);

        // Demonstrate Optional student search
        System.out.println("STUDENT SEARCH");
        searchStudent(students, 105);
        searchStudent(students, 999);
    }

    // Switch expression: Map marks to grades
    private static String calculateGrade(double marks) {

        return switch ((int) marks / 10) {
            case 10, 9 -> "A";
            case 8 -> "B";
            case 7 -> "C";
            case 6 -> "D";
            case 5 -> "E";
            default -> "F";
        };
    }

    // Optional: Safely handle student search
    private static void searchStudent(
            List<Student> students, int studentId) {

        Optional<Student> result = students.stream()
                .filter(student -> student.studentId() == studentId)
                .findFirst();

        result.ifPresentOrElse(
                student -> System.out.println(
                        "Found: " + student.name()
                                + " | Marks: " + student.marks()
                ),
                () -> System.out.println(
                        "Student with ID " + studentId + " not found."
                )
        );
    }
}