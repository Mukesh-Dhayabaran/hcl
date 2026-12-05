package org.example;

import java.util.List;

public class ScoreAnalyzer {

    public int calculateTotal(List<Student> students) {
        return students.stream()
                .mapToInt(Student::marks)
                .sum();
    }

    public double calculateAverage(List<Student> students) {

        if (students == null || students.isEmpty()) {
            throw new IllegalArgumentException("Student list cannot be empty.");
        }

        int total = calculateTotal(students);
        int count = students.size();

        // Intentional logical defect: integer division.
        double average = (double) total / count;

        return average;
    }
}
