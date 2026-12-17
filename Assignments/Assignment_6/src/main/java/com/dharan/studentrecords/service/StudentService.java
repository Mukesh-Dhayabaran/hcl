package com.dharan.studentrecords.service;

import com.dharan.studentrecords.dto.StudentPatch;
import com.dharan.studentrecords.dto.StudentRequest;
import com.dharan.studentrecords.dto.StudentResponse;
import com.dharan.studentrecords.entity.Student;
import com.dharan.studentrecords.exception.DuplicateStudentException;
import com.dharan.studentrecords.exception.StudentNotFoundException;
import com.dharan.studentrecords.mapper.StudentMapper;
import com.dharan.studentrecords.repository.StudentRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class StudentService {

    private final StudentRepository repository;

    public StudentService(StudentRepository repository) {
        this.repository = repository;
    }

    public List<StudentResponse> search(String department, Integer year, String name) {
        return repository.search(department, year, name).stream().map(StudentMapper::toResponse).toList();
    }

    public StudentResponse get(int id) {
        return StudentMapper.toResponse(find(id));
    }

    @Transactional
    public StudentResponse create(StudentRequest request) {
        if (repository.existsByRollNumberIgnoreCase(request.rollNumber())) {
            throw new DuplicateStudentException("roll number", request.rollNumber());
        }
        if (repository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateStudentException("email", request.email());
        }
        return StudentMapper.toResponse(repository.save(StudentMapper.toEntity(request)));
    }

    @Transactional
    public StudentResponse update(int id, StudentRequest request) {
        Student student = find(id);
        ensureRollNumberFree(request.rollNumber(), id);
        ensureEmailFree(request.email(), id);
        student.setRollNumber(request.rollNumber());
        student.setName(request.name());
        student.setEmail(request.email());
        student.setDepartment(request.department());
        student.setYearOfStudy(request.yearOfStudy());
        student.setCgpa(request.cgpa());
        student.setDateOfBirth(request.dateOfBirth());
        return StudentMapper.toResponse(repository.save(student));
    }

    @Transactional
    public StudentResponse patch(int id, StudentPatch patch) {
        Student student = find(id);
        if (patch.rollNumber() != null) {
            ensureRollNumberFree(patch.rollNumber(), id);
            student.setRollNumber(patch.rollNumber());
        }
        if (patch.email() != null) {
            ensureEmailFree(patch.email(), id);
            student.setEmail(patch.email());
        }
        if (patch.name() != null) {
            student.setName(patch.name());
        }
        if (patch.department() != null) {
            student.setDepartment(patch.department());
        }
        if (patch.yearOfStudy() != null) {
            student.setYearOfStudy(patch.yearOfStudy());
        }
        if (patch.cgpa() != null) {
            student.setCgpa(patch.cgpa());
        }
        if (patch.dateOfBirth() != null) {
            student.setDateOfBirth(patch.dateOfBirth());
        }
        return StudentMapper.toResponse(repository.save(student));
    }

    @Transactional
    public void delete(int id) {
        repository.delete(find(id));
    }

    private Student find(int id) {
        return repository.findById(id).orElseThrow(() -> new StudentNotFoundException(id));
    }

    private void ensureRollNumberFree(String rollNumber, int id) {
        if (repository.existsByRollNumberIgnoreCaseAndIdNot(rollNumber, id)) {
            throw new DuplicateStudentException("roll number", rollNumber);
        }
    }

    private void ensureEmailFree(String email, int id) {
        if (repository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new DuplicateStudentException("email", email);
        }
    }
}
