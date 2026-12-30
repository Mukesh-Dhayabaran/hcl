package com.hcl.assignment10.repository;

import com.hcl.assignment10.model.User;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class InMemoryUserRepository implements UserRepository {
    private final Map<String, User> usersByEmail = new HashMap<>();

    @Override
    public void save(User user) {
        String key = emailKey(user.email());
        if (usersByEmail.containsKey(key)) {
            throw new DuplicateEmailException(user.email());
        }
        usersByEmail.put(key, user);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return Optional.ofNullable(usersByEmail.get(emailKey(email)));
    }

    private String emailKey(String email) {
        return email.toLowerCase(java.util.Locale.ROOT);
    }
}
