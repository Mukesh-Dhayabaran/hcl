package analytics.service;

import analytics.model.Student;
import analytics.model.DepartmentReport;

import java.util.List;
import java.util.OptionalDouble;
import java.util.function.Predicate;
import java.util.Comparator;
import java.util.Optional;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.TreeMap;

public class StudentAnalytics {

    private final Predicate<Student> highPerformer =
            student -> student.percentage() > 75;

    public List<Student> filterHighPerformers(List<Student> students) {
        return students.stream()
                .filter(highPerformer)
                .toList();
    }

    public OptionalDouble calculateAveragePercentage(List<Student> students) {
        return students.stream()
                .mapToDouble(Student::percentage)
                .average();
    }

    public Optional<Student> findTopper(List<Student> students) {
        return students.stream()
                .max(Comparator.comparingDouble(Student::totalMarks));
    }

    public List<Student> sortByTotalMarksDescending(List<Student> students) {
        return students.stream()
                .sorted(Comparator.comparingDouble(Student::totalMarks).reversed())
                .toList();
    }

    public Optional<Student> findStudentById(List<Student> students, int studentId) {
        return students.stream()
                .filter(student -> student.studentId() == studentId)
                .findFirst();
    }

    public Map<String, List<Student>> groupByDepartment(List<Student> students) {
        return students.stream()
                .collect(Collectors.groupingBy(
                        Student::department,
                        TreeMap::new,
                        Collectors.toList()
                ));
    }

    public List<DepartmentReport> generateDepartmentReport(List<Student> students) {

        Map<String, List<Student>> departmentGroups = groupByDepartment(students);

        return departmentGroups.entrySet()
                .stream()
                .map(entry -> {
                    String department = entry.getKey();
                    List<Student> departmentStudents = entry.getValue();

                    long studentCount = departmentStudents.size();

                    double averagePercentage = departmentStudents.stream()
                            .mapToDouble(Student::percentage)
                            .average()
                            .orElse(0.0);

                    long highPerformerCount = departmentStudents.stream()
                            .filter(highPerformer)
                            .count();

                    String topperName = departmentStudents.stream()
                            .max(Comparator.comparingDouble(Student::totalMarks))
                            .map(Student::studentName)
                            .orElse("N/A");

                    return new DepartmentReport(
                            department,
                            studentCount,
                            averagePercentage,
                            highPerformerCount,
                            topperName
                    );
                })
                .toList();
    }
}
