import java.util.List;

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
    }
}