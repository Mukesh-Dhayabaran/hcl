package com.hcl.assignment7.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class GradeCalculatorTest {
    private final GradeCalculator calculator = new GradeCalculator();

    @ParameterizedTest
    @CsvSource({
            "0, FAIL",
            "49, FAIL",
            "50, PASS",
            "74, PASS",
            "75, PASS",
            "100, PASS"
    })
    void calculatesGradeForBoundaryExamples(int marks, GradeCalculator.Result expected) {
        assertEquals(expected, calculator.calculate(marks));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 101})
    void rejectsMarksOutsideSupportedRange(int marks) {
        assertThrows(IllegalArgumentException.class, () -> calculator.calculate(marks));
    }
}
