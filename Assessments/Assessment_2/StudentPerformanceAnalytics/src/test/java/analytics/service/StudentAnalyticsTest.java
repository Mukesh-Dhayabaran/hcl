package analytics.service;

import analytics.model.DepartmentReport;
import analytics.model.Student;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.*;

class StudentAnalyticsTest {

    private StudentAnalytics analytics;
    private List<Student> students;

    @BeforeEach
    void setUp() {
        analytics = new StudentAnalytics();

        students = List.of(
                new Student(101, "Arun", "IT", 5, 85, 90, 80),
                new Student(102, "Priya", "CSE", 5, 95, 92, 90),
                new Student(103, "Karthik", "IT", 5, 70, 75, 80),
                new Student(104, "Divya", "ECE", 5, 88, 85, 90),
                new Student(105, "Rahul", "CSE", 5, 65, 70, 75),
                new Student(106, "Sneha", "ECE", 5, 92, 95, 94),
                new Student(107, "Vijay", "IT", 5, 75, 75, 75),
                new Student(108, "Meena", "CSE", 5, 80, 85, 82),
                new Student(109, "Ajay", "ECE", 5, 60, 68, 72),
                new Student(110, "Nithya", "CSE", 5, 88, 86, 91)
        );
    }

    @Test
    void shouldFilterHighPerformers() {
        List<Student> result =
                analytics.filterHighPerformers(students);

        assertEquals(6, result.size());
        assertTrue(result.stream()
                .allMatch(student -> student.percentage() > 75));
    }

    @Test
    void shouldExcludeStudentsScoringExactly75Percent() {
        Student vijay = students.get(6);

        List<Student> result =
                analytics.filterHighPerformers(List.of(vijay));

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldCalculateAveragePercentage() {
        OptionalDouble result =
                analytics.calculateAveragePercentage(students);

        assertTrue(result.isPresent());
        assertEquals(81.6, result.getAsDouble(), 0.01);
    }

    @Test
    void shouldReturnEmptyAverageForEmptyList() {
        OptionalDouble result =
                analytics.calculateAveragePercentage(List.of());

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldFindTopper() {
        Optional<Student> result =
                analytics.findTopper(students);

        assertTrue(result.isPresent());
        assertEquals("Sneha", result.get().studentName());
        assertEquals(281.0, result.get().totalMarks());
    }

    @Test
    void shouldReturnEmptyTopperForEmptyList() {
        assertTrue(analytics.findTopper(List.of()).isEmpty());
    }

    @Test
    void shouldSortStudentsByTotalMarksDescending() {
        List<Student> result =
                analytics.sortByTotalMarksDescending(students);

        assertEquals(10, result.size());
        assertEquals("Sneha", result.get(0).studentName());
        assertEquals("Priya", result.get(1).studentName());
        assertEquals("Ajay", result.get(9).studentName());

        for (int i = 0; i < result.size() - 1; i++) {
            assertTrue(result.get(i).totalMarks()
                    >= result.get(i + 1).totalMarks());
        }
    }

    @Test
    void shouldFindStudentById() {
        Optional<Student> result =
                analytics.findStudentById(students, 105);

        assertTrue(result.isPresent());
        assertEquals("Rahul", result.get().studentName());
    }

    @Test
    void shouldReturnEmptyWhenStudentIdDoesNotExist() {
        assertTrue(
                analytics.findStudentById(students, 999).isEmpty()
        );
    }

    @Test
    void shouldGroupStudentsByDepartment() {
        Map<String, List<Student>> result =
                analytics.groupByDepartment(students);

        assertEquals(3, result.size());
        assertEquals(4, result.get("CSE").size());
        assertEquals(3, result.get("ECE").size());
        assertEquals(3, result.get("IT").size());

        assertEquals(
                List.of("CSE", "ECE", "IT"),
                List.copyOf(result.keySet())
        );
    }

    @Test
    void shouldGenerateDepartmentPerformanceReport() {
        List<DepartmentReport> reports =
                analytics.generateDepartmentReport(students);

        assertEquals(3, reports.size());

        DepartmentReport cse = reports.get(0);
        assertEquals("CSE", cse.department());
        assertEquals(4, cse.studentCount());
        assertEquals(83.25, cse.averagePercentage(), 0.01);
        assertEquals(3, cse.highPerformerCount());
        assertEquals("Priya", cse.topperName());

        DepartmentReport ece = reports.get(1);
        assertEquals("ECE", ece.department());
        assertEquals(3, ece.studentCount());
        assertEquals(82.67, ece.averagePercentage(), 0.01);
        assertEquals(2, ece.highPerformerCount());
        assertEquals("Sneha", ece.topperName());

        DepartmentReport it = reports.get(2);
        assertEquals("IT", it.department());
        assertEquals(3, it.studentCount());
        assertEquals(78.33, it.averagePercentage(), 0.01);
        assertEquals(1, it.highPerformerCount());
        assertEquals("Arun", it.topperName());
    }

    @Test
    void shouldReturnEmptyReportForEmptyStudentList() {
        List<DepartmentReport> result =
                analytics.generateDepartmentReport(List.of());

        assertTrue(result.isEmpty());
    }
}
