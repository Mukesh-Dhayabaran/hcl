package com.hcl.assignment7.service;

public class UserAlreadyExistsException extends RuntimeException {
    public UserAlreadyExistsException() {
        super("Username is already registered");
    }
}

