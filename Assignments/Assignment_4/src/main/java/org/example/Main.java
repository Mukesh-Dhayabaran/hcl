package org.example;

import java.util.List;

public class Main {

    public static void main(String[] args) {

        List<Student> students = List.of(
                new Student("Arun", 80),
                new Student("Bala", 70),
                new Student("Charan", 91),
                new Student("Deepak", 65)
        );

        ScoreAnalyzer analyzer = new ScoreAnalyzer();

        System.out.println("===== STUDENT MARKS ANALYZER =====");

        for (Student student : students) {
            System.out.println(
                    student.name() + " : " + student.marks()
            );
        }

        System.out.println("Total Marks: "
                + analyzer.calculateTotal(students));

        System.out.printf("Average Marks: %.2f%n",
                analyzer.calculateAverage(students));
    }
}
