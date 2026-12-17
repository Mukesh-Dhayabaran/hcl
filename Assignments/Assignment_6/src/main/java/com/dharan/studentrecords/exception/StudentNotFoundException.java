package com.dharan.studentrecords.exception;

public class StudentNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public StudentNotFoundException(int id) {
        super("No student with id " + id);
    }
}
