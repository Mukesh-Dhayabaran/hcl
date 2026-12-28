package com.hcl.assignment7;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hcl.assignment7.entity.AppUser;
import com.hcl.assignment7.entity.Role;
import com.hcl.assignment7.repository.AppUserRepository;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = "app.jwt.secret=YW5vdGhlci10ZXN0LW9ubHktc2VjcmV0LWtleS1hdC1sZWFzdC0zMi1ieXRlcw==")
@AutoConfigureMockMvc
class SecurityJwtIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AppUserRepository users;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtEncoder jwtEncoder;

    @BeforeEach
    void createAdminUser() {
        users.deleteAll();
        users.save(new AppUser("admin", passwordEncoder.encode("admin-password-123"), Role.ADMIN));
    }

    @Test
    void publicEndpointIsAccessibleWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/public/hello"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void missingTokensAreUnauthorizedForBothProtectedRoles() throws Exception {
        mockMvc.perform(get("/api/student/profile"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/dashboard"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registrationAlwaysCreatesHashedStudentEvenIfAdminRoleIsSubmitted() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student1\",\"password\":\"student-password-123\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"));

        AppUser student = users.findByUsername("student1").orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(Role.STUDENT, student.getRole());
        org.junit.jupiter.api.Assertions.assertNotEquals("student-password-123", student.getPasswordHash());
        org.junit.jupiter.api.Assertions.assertTrue(passwordEncoder.matches(
                "student-password-123", student.getPasswordHash()));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student1\",\"password\":\"student-password-123\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void loginIssuesJwtThatDecoderAcceptsAndRolesAuthorizeProtectedEndpoints() throws Exception {
        registerStudent();
        String studentToken = login("student1", "student-password-123");
        mockMvc.perform(get("/api/student/profile").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("student1"));
        mockMvc.perform(get("/api/admin/dashboard").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        String adminToken = login("admin", "admin-password-123");
        mockMvc.perform(get("/api/admin/dashboard").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("ADMIN dashboard"));
    }

    @Test
    void malformedAndExpiredTokensAreUnauthorized() throws Exception {
        mockMvc.perform(get("/api/student/profile").header("Authorization", "Bearer not-a-valid-token"))
                .andExpect(status().isUnauthorized());

        registerStudent();
        String validToken = login("student1", "student-password-123");
        String signature = validToken.substring(validToken.lastIndexOf('.') + 1);
        String tamperedToken = validToken.substring(0, validToken.lastIndexOf('.') + 1)
                + (signature.charAt(0) == 'A' ? 'B' : 'A') + signature.substring(1);
        mockMvc.perform(get("/api/student/profile").header("Authorization", "Bearer " + tamperedToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/student/profile").header("Authorization", "Bearer " + expiredStudentToken()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void incorrectLoginCredentialsAreUnauthorized() throws Exception {
        registerStudent();
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.createObjectNode()
                                .put("username", "student1")
                                .put("password", "wrong-password")
                                .toString()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Invalid username or password"));
    }

    private void registerStudent() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student1\",\"password\":\"student-password-123\"}"))
                .andExpect(status().isCreated());
    }

    private String expiredStudentToken() {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("student1")
                .issuedAt(now.minusSeconds(7200))
                .expiresAt(now.minusSeconds(3600))
                .claim("roles", List.of("STUDENT"))
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.createObjectNode()
                                .put("username", username)
                                .put("password", password)
                                .toString()))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        return response.get("accessToken").asText();
    }
}

