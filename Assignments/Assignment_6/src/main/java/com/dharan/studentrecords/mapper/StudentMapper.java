package com.dharan.studentrecords.mapper;

import com.dharan.studentrecords.dto.StudentRequest;
import com.dharan.studentrecords.dto.StudentResponse;
import com.dharan.studentrecords.entity.Student;

public final class StudentMapper {

    private StudentMapper() {
    }

    public static Student toEntity(StudentRequest request) {
        return new Student(request.rollNumber(), request.name(), request.email(), request.department(),
                request.yearOfStudy(), request.cgpa(), request.dateOfBirth());
    }

    public static StudentResponse toResponse(Student student) {
        return new StudentResponse(student.getId(), student.getRollNumber(), student.getName(), student.getEmail(),
                student.getDepartment(), student.getYearOfStudy(), student.getCgpa(), student.getDateOfBirth());
    }
}
