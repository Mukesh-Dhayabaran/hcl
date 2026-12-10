package analytics.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StudentTest {

    @Test
    void shouldCreateStudentWithValidDetails() {
        Student student = new Student(
                101, "Arun", "IT", 5, 85, 90, 80
        );

        assertEquals(101, student.studentId());
        assertEquals("Arun", student.studentName());
        assertEquals("IT", student.department());
        assertEquals(5, student.semester());
    }

    @Test
    void shouldCalculateTotalMarks() {
        Student student = new Student(
                101, "Arun", "IT", 5, 85, 90, 80
        );

        assertEquals(255.0, student.totalMarks());
    }

    @Test
    void shouldCalculatePercentage() {
        Student student = new Student(
                101, "Arun", "IT", 5, 85, 90, 80
        );

        assertEquals(85.0, student.percentage());
    }

    @Test
    void shouldRejectNonPositiveStudentId() {
        assertThrows(IllegalArgumentException.class, () ->
                new Student(0, "Arun", "IT", 5, 85, 90, 80)
        );
    }

    @Test
    void shouldRejectEmptyStudentName() {
        assertThrows(IllegalArgumentException.class, () ->
                new Student(101, " ", "IT", 5, 85, 90, 80)
        );
    }

    @Test
    void shouldRejectNullStudentName() {
        assertThrows(IllegalArgumentException.class, () ->
                new Student(101, null, "IT", 5, 85, 90, 80)
        );
    }

    @Test
    void shouldRejectEmptyDepartment() {
        assertThrows(IllegalArgumentException.class, () ->
                new Student(101, "Arun", "", 5, 85, 90, 80)
        );
    }

    @Test
    void shouldRejectInvalidSemester() {
        assertThrows(IllegalArgumentException.class, () ->
                new Student(101, "Arun", "IT", 9, 85, 90, 80)
        );
    }

    @Test
    void shouldRejectMarksAbove100() {
        assertThrows(IllegalArgumentException.class, () ->
                new Student(101, "Arun", "IT", 5, 101, 90, 80)
        );
    }

    @Test
    void shouldRejectNegativeMarks() {
        assertThrows(IllegalArgumentException.class, () ->
                new Student(101, "Arun", "IT", 5, -1, 90, 80)
        );
    }

    @Test
    void shouldRejectNonFiniteMarks() {
        assertThrows(IllegalArgumentException.class, () ->
                new Student(101, "Arun", "IT", 5, Double.NaN, 90, 80)
        );
    }

    @Test
    void shouldAcceptZeroAndHundredMarks() {
        Student student = new Student(
                101, "Arun", "IT", 5, 0, 100, 100
        );

        assertEquals(200.0, student.totalMarks());
    }
}
