import java.util.List;
import java.util.Scanner;

public class StudentRecordApp {

    public static void main(String[] args) {

        List<Student> students = List.of(
                new Student(101, "Arun", "Information Technology"),
                new Student(102, "Bala", "Computer Science"),
                new Student(103, "Charan", "Electronics"),
                new Student(104, "Deepak", "Information Technology")
        );

        System.out.println("===== STUDENT RECORDS =====");

        for (Student student : students) {
            System.out.println(
                    "ID: " + student.id()
                            + " | Name: " + student.name()
                            + " | Course: " + student.course()
            );
        }

        searchStudent(students);
    }

    // Search student by ID
    private static void searchStudent(List<Student> students) {

        Scanner scanner = new Scanner(System.in);

        System.out.print("\nEnter Student ID to search: ");
        int searchId = scanner.nextInt();

        Student result = students.stream()
                .filter(student -> student.id() == searchId)
                .findFirst()
                .orElse(null);

        if (result != null) {
            System.out.println("\nStudent Found:");
            System.out.println("ID: " + result.id());
            System.out.println("Name: " + result.name());
            System.out.println("Course: " + result.course());
        } else {
            System.out.println("Student not found.");
        }
    }
}