package analytics.model;

public record DepartmentReport(
        String department,
        long studentCount,
        double averagePercentage,
        long highPerformerCount,
        String topperName
) {
}