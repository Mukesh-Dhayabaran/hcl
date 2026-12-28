package com.hcl.assignment7.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.hcl.assignment7.dto.AuthResponse;
import com.hcl.assignment7.dto.LoginRequest;
import com.hcl.assignment7.dto.RegisterRequest;
import com.hcl.assignment7.dto.UserResponse;
import com.hcl.assignment7.entity.AppUser;
import com.hcl.assignment7.entity.Role;
import com.hcl.assignment7.repository.AppUserRepository;
import com.hcl.assignment7.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private AppUserRepository users;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void registersStudentWithEncodedPasswordBeforeSaving() {
        RegisterRequest request = new RegisterRequest("student1", "student-password-123");
        when(users.existsByUsername(request.username())).thenReturn(false);
        when(passwordEncoder.encode(request.password())).thenReturn("encoded-password");
        when(users.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ArgumentCaptor<AppUser> savedUser = ArgumentCaptor.forClass(AppUser.class);

        UserResponse response = authService.register(request);

        InOrder order = inOrder(passwordEncoder, users);
        order.verify(passwordEncoder).encode(request.password());
        order.verify(users).save(savedUser.capture());
        assertEquals("encoded-password", savedUser.getValue().getPasswordHash());
        assertEquals(Role.STUDENT, savedUser.getValue().getRole());
        assertEquals("student1", response.username());
        assertEquals(Role.STUDENT, response.role());
    }

    @Test
    void rejectsDuplicateUsernameWithoutSaving() {
        when(users.existsByUsername("student1")).thenReturn(true);

        assertThrows(UserAlreadyExistsException.class,
                () -> authService.register(new RegisterRequest("student1", "student-password-123")));

        verify(users, never()).save(any(AppUser.class));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void logsInAndIssuesJwtForAuthenticatedUser() {
        LoginRequest request = new LoginRequest("student1", "student-password-123");
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                request.username(), null, java.util.List.of());
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(jwtService.issueToken(authentication)).thenReturn("signed-jwt");
        when(jwtService.getExpirationSeconds()).thenReturn(3600L);

        AuthResponse response = authService.login(request);

        assertEquals(new AuthResponse("signed-jwt", "Bearer", 3600L), response);
        ArgumentCaptor<UsernamePasswordAuthenticationToken> token =
                ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);
        verify(authenticationManager).authenticate(token.capture());
        assertEquals(request.username(), token.getValue().getName());
        assertEquals(request.password(), token.getValue().getCredentials());
        verify(jwtService).issueToken(authentication);
        verify(jwtService).getExpirationSeconds();
    }

    @Test
    void propagatesLoginAuthenticationFailure() {
        LoginRequest request = new LoginRequest("student1", "wrong-password");
        BadCredentialsException failure = new BadCredentialsException("Invalid credentials");
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(failure);

        assertSame(failure, assertThrows(BadCredentialsException.class, () -> authService.login(request)));

        verifyNoInteractions(jwtService);
    }
}
