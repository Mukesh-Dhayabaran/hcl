package com.hcl.assignment10.validation;

import com.hcl.assignment10.model.User;

import java.util.regex.Pattern;

public final class DefaultUserValidator implements UserValidator {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    @Override
    public void validate(User user) {
        if (user == null) {
            throw new InvalidUserException("User is required");
        }
        if (user.name() == null || user.name().isBlank()) {
            throw new InvalidUserException("Name is required");
        }
        if (user.email() == null || !EMAIL_PATTERN.matcher(user.email()).matches()) {
            throw new InvalidUserException("A valid email address is required");
        }
    }
}
