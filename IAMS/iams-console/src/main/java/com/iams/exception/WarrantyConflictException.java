package com.iams.exception;

public class WarrantyConflictException extends RuntimeException {

    public WarrantyConflictException(String message) {
        super(message);
    }

    public WarrantyConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
