
package analytics;

import analytics.model.Student;
import analytics.model.DepartmentReport;
import analytics.service.StudentAnalytics;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class Main {

    public static void main(String[] args) {

        // Create at least 10 student records
        List<Student> students = List.of(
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

        StudentAnalytics analytics = new StudentAnalytics();

        // 1. Display all student details
        System.out.println("\n========== ALL STUDENT DETAILS ==========");
        System.out.println("Total students: " + students.size());

        students.forEach(System.out::println);

        // 2. Filter students scoring above 75%
        System.out.println("\n========== HIGH PERFORMERS (>75%) ==========");

        analytics.filterHighPerformers(students)
                .forEach(System.out::println);

        // 3. Calculate overall average percentage
        System.out.println("\n========== OVERALL AVERAGE PERCENTAGE ==========");

        analytics.calculateAveragePercentage(students)
                .ifPresentOrElse(
                        average -> System.out.printf(
                                "Average Percentage: %.2f%%%n", average),
                        () -> System.out.println("No student records available.")
                );

        // 4. Find student with highest total marks
        System.out.println("\n========== TOPPER ==========");

        analytics.findTopper(students)
                .ifPresentOrElse(
                        topper -> System.out.println(
                                topper.studentName() + " - " + topper.totalMarks()),
                        () -> System.out.println("No students available.")
                );

        // 5. Sort students by total marks in descending order
        System.out.println("\n========== STUDENT RANKING ==========");

        List<Student> sortedStudents =
                analytics.sortByTotalMarksDescending(students);

        sortedStudents.forEach(student ->
                System.out.printf("%s - Total Marks: %.2f%n",
                        student.studentName(), student.totalMarks())
        );

        // 6. Find a student by ID using Optional
        System.out.println("\n========== STUDENT SEARCH ==========");

        int searchId = 105;

        Optional<Student> searchResult =
                analytics.findStudentById(students, searchId);

        searchResult.ifPresentOrElse(
                System.out::println,
                () -> System.out.println("Student with ID " + searchId + " not found.")
        );

        System.out.println("\n========== MISSING STUDENT SEARCH ==========");

        analytics.findStudentById(students, 999)
                .ifPresentOrElse(
                        System.out::println,
                        () -> System.out.println("Student with ID 999 not found.")
                );

        // 7. Group students by department
        System.out.println("\n========== DEPARTMENT-WISE GROUPING ==========");

        analytics.groupByDepartment(students)
                .forEach((department, departmentStudents) -> {
                    System.out.println("\nDepartment: " + department);
                    departmentStudents.forEach(System.out::println);
                });

        // 8. Generate department-wise performance report
        System.out.println("\n========== DEPARTMENT PERFORMANCE REPORT ==========");

        List<DepartmentReport> reports =
                analytics.generateDepartmentReport(students);

        reports.forEach(report ->
                System.out.printf(
                        "Department: %s | Students: %d | Average: %.2f%% | High Performers: %d | Topper: %s%n",
                        report.department(),
                        report.studentCount(),
                        report.averagePercentage(),
                        report.highPerformerCount(),
                        report.topperName()
                )
        );

        // 9. Generate department report asynchronously
        System.out.println("\n========== ASYNCHRONOUS PERFORMANCE REPORT ==========");

        CompletableFuture<Void> reportTask =
                CompletableFuture.supplyAsync(() -> {
                    System.out.println(
                            "Generating report on: " +
                                    Thread.currentThread().getName()
                    );

                    return analytics.generateDepartmentReport(students);

                }).thenAccept(asyncReports -> {

                    asyncReports.forEach(report ->
                            System.out.printf(
                                    "Department: %s | Students: %d | Average: %.2f%% | High Performers: %d | Topper: %s%n",
                                    report.department(),
                                    report.studentCount(),
                                    report.averagePercentage(),
                                    report.highPerformerCount(),
                                    report.topperName()
                            )
                    );
                });

        reportTask.join();
    }
}
