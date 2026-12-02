package com.hcl.training.assignment1;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

public class Assignment1 {

    public static void main(String[] args) {

        // Store student records in a collection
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

        // Predicate: Check whether a student has passed
        Predicate<Student> passedStudent =
                student -> student.marks() >= 50;

        // Function: Convert student details into a display string
        Function<Student, String> studentDisplay =
                student -> String.format(
                        "ID: %d | Name: %-10s | Marks: %.2f",
                        student.studentId(),
                        student.name(),
                        student.marks()
                );

        // Consumer: Print the display string
        Consumer<String> printStudent =
                System.out::println;

        System.out.println("===== PASSED STUDENTS =====");

        // Stream pipeline
        students.stream()
                .filter(passedStudent)
                .map(studentDisplay)
                .forEach(printStudent);
    }
}