package org.example;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScoreAnalyzerTest {

    private final ScoreAnalyzer analyzer = new ScoreAnalyzer();

    @Test
    void shouldCalculateTotalMarks() {

        List<Student> students = List.of(
                new Student("Arun", 80),
                new Student("Bala", 70),
                new Student("Charan", 91)
        );

        assertEquals(241, analyzer.calculateTotal(students));
    }

    @Test
    void shouldCalculateAverageMarks() {

        List<Student> students = List.of(
                new Student("Arun", 80),
                new Student("Bala", 70),
                new Student("Charan", 91)
        );

        assertEquals(241.0 / 3,
                analyzer.calculateAverage(students),
                0.001);
    }

    @Test
    void shouldRejectEmptyStudentList() {

        assertThrows(
                IllegalArgumentException.class,
                () -> analyzer.calculateAverage(List.of())
        );
    }
}