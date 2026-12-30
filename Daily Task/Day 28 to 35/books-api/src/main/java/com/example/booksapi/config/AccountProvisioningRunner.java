package com.example.booksapi.config;

import com.example.booksapi.entity.RoleEntity;
import com.example.booksapi.entity.UserEntity;
import com.example.booksapi.repository.RoleRepository;
import com.example.booksapi.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Component
@ConditionalOnProperty(name = "app.provisioning.enabled", havingValue = "true")
public class AccountProvisioningRunner implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;
    private final String configuredRole;

    public AccountProvisioningRunner(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.provisioning.username:}") String username,
            @Value("${app.provisioning.password:}") String password,
            @Value("${app.provisioning.role:USER}") String configuredRole
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.password = password;
        this.configuredRole = configuredRole;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (username.isBlank() || password.isBlank()) {
            throw new IllegalStateException("Account provisioning requires a non-blank username and password.");
        }
        String roleName = switch (configuredRole.toUpperCase(Locale.ROOT)) {
            case "USER" -> "ROLE_USER";
            case "ADMIN" -> "ROLE_ADMIN";
            default -> throw new IllegalArgumentException("Provisioning role must be USER or ADMIN.");
        };
        if (userRepository.existsByUsername(username.trim())) {
            throw new IllegalStateException("An account with the supplied username already exists; provisioning will not modify it.");
        }

        RoleEntity role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException("Required role is missing from the database."));
        UserEntity user = new UserEntity(username.trim(), passwordEncoder.encode(password), true);
        user.addRole(role);
        userRepository.save(user);
        System.out.println("Provisioned account with role " + roleName + ".");
    }
}
