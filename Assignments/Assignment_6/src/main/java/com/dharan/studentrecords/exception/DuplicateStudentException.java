package com.dharan.studentrecords.exception;

public class DuplicateStudentException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DuplicateStudentException(String field, String value) {
        super("A student with " + field + " " + value + " already exists");
    }
}
