package analytics.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DepartmentReportTest {

    @Test
    void shouldCreateDepartmentReportWithValidDetails() {
        DepartmentReport report = new DepartmentReport(
                "CSE", 4, 83.25, 3, "Priya"
        );

        assertEquals("CSE", report.department());
        assertEquals(4, report.studentCount());
        assertEquals(83.25, report.averagePercentage());
        assertEquals(3, report.highPerformerCount());
        assertEquals("Priya", report.topperName());
    }

    @Test
    void shouldSupportEmptyDepartmentReport() {
        DepartmentReport report = new DepartmentReport(
                "IT", 0, 0.0, 0, "N/A"
        );

        assertEquals("IT", report.department());
        assertEquals(0, report.studentCount());
        assertEquals(0.0, report.averagePercentage());
        assertEquals(0, report.highPerformerCount());
        assertEquals("N/A", report.topperName());
    }

    @Test
    void shouldCompareEqualDepartmentReports() {
        DepartmentReport first = new DepartmentReport(
                "ECE", 3, 82.67, 2, "Sneha"
        );

        DepartmentReport second = new DepartmentReport(
                "ECE", 3, 82.67, 2, "Sneha"
        );

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }
}
