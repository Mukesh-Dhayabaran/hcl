package com.hcl.assignment10.registration;

import com.hcl.assignment10.model.User;
import com.hcl.assignment10.notification.EmailSender;
import com.hcl.assignment10.repository.UserRepository;
import com.hcl.assignment10.validation.UserValidator;

import java.util.Objects;

public final class UserRegistrationService {
    private final UserValidator userValidator;
    private final UserRepository userRepository;
    private final EmailSender emailSender;

    public UserRegistrationService(
            UserValidator userValidator,
            UserRepository userRepository,
            EmailSender emailSender) {
        this.userValidator = Objects.requireNonNull(userValidator, "userValidator");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository");
        this.emailSender = Objects.requireNonNull(emailSender, "emailSender");
    }

    public User register(User user) {
        userValidator.validate(user);
        userRepository.save(user);
        emailSender.sendRegistrationEmail(user);
        return user;
    }
}
