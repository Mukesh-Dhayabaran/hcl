package com.iams.exception;

public class AssignmentConflictException extends RuntimeException {

    public AssignmentConflictException(String message) {
        super(message);
    }

    public AssignmentConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
