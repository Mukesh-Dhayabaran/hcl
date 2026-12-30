package com.hcl.assignment10.registration.before;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Intentionally problematic BEFORE-refactoring example: this class validates users,
 * persists them in memory, and simulates sending their registration emails.
 * Do not use it in the application.
 */
public final class ProblematicRegistrationManager {
    private final Map<String, String> storedUsers = new HashMap<>();
    private final List<String> simulatedEmailOutbox = new ArrayList<>();

    public void register(String name, String email) {
        validateUser(name, email);
        String emailKey = email.toLowerCase(Locale.ROOT);
        if (storedUsers.containsKey(emailKey)) {
            throw new IllegalArgumentException("Duplicate email");
        }
        persistUser(emailKey, name);
        sendRegistrationEmail(email);
    }

    private void validateUser(String name, String email) {
        if (name == null || name.isBlank() || email == null || !email.contains("@")) {
            throw new IllegalArgumentException("Invalid user information");
        }
    }

    private void persistUser(String emailKey, String name) {
        storedUsers.put(emailKey, name);
    }

    private void sendRegistrationEmail(String email) {
        simulatedEmailOutbox.add(email);
        System.out.printf("Simulated registration email sent to %s%n", email);
    }
}
