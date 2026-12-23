package com.example.booksapi.exception;

public class InsufficientCopiesException extends RuntimeException {

    public InsufficientCopiesException(Long bookId, int requested, int available) {
        super("Cannot borrow " + requested + " copies of book " + bookId + "; only " + available + " available");
    }
}
