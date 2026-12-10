package analytics.model;

public record Student(
        int studentId,
        String studentName,
        String department,
        int semester,
        double subject1,
        double subject2,
        double subject3
) {

    public Student {
        if (studentId <= 0) {
            throw new IllegalArgumentException("Student ID must be positive.");
        }

        if (studentName == null || studentName.isBlank()) {
            throw new IllegalArgumentException("Student name cannot be empty.");
        }

        if (department == null || department.isBlank()) {
            throw new IllegalArgumentException("Department cannot be empty.");
        }

        if (semester < 1 || semester > 8) {
            throw new IllegalArgumentException("Semester must be between 1 and 8.");
        }

        if (!isValidMark(subject1) || !isValidMark(subject2) || !isValidMark(subject3)) {
            throw new IllegalArgumentException("Marks must be between 0 and 100.");
        }
    }

    private static boolean isValidMark(double mark) {
        return Double.isFinite(mark) && mark >= 0 && mark <= 100;
    }

    public double totalMarks() {
        return subject1 + subject2 + subject3;
    }

    public double percentage() {
        return totalMarks() / 3.0;
    }
}