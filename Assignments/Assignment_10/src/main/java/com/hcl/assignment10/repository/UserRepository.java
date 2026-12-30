package com.hcl.assignment10.repository;

import com.hcl.assignment10.model.User;

import java.util.Optional;

public interface UserRepository {
    void save(User user);

    Optional<User> findByEmail(String email);
}
