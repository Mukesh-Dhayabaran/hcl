package com.example.springbootfundamentals;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class GreetingControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void greetingEndpointReturnsProfileConfiguredGreeting() throws Exception {
        mockMvc.perform(get("/api/greetings").param("name", "Spring Boot"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationName")
                        .value("Spring Boot Fundamentals (Development)"))
                .andExpect(jsonPath("$.message").value("Hello from development, Spring Boot!"))
                .andExpect(jsonPath("$.recipient").value("Spring Boot"));
    }

    @Test
    void featureEndpointReportsEnabledInDev() throws Exception {
        mockMvc.perform(get("/api/feature"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.message").value("Conditional feature is enabled"));
    }
}
