package com.hcl.assignment7.service;

import com.hcl.assignment7.dto.AuthResponse;
import com.hcl.assignment7.dto.LoginRequest;
import com.hcl.assignment7.dto.RegisterRequest;
import com.hcl.assignment7.dto.UserResponse;
import com.hcl.assignment7.entity.AppUser;
import com.hcl.assignment7.entity.Role;
import com.hcl.assignment7.repository.AppUserRepository;
import com.hcl.assignment7.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(AppUserRepository users, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (users.existsByUsername(request.username())) {
            throw new UserAlreadyExistsException();
        }
        AppUser user = users.save(new AppUser(
                request.username(), passwordEncoder.encode(request.password()), Role.STUDENT));
        return new UserResponse(user.getId(), user.getUsername(), user.getRole());
    }

    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));
        return new AuthResponse(jwtService.issueToken(authentication), "Bearer", jwtService.getExpirationSeconds());
    }
}

