package com.hcl.assignment7.controller;

import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DemoController {
    @GetMapping("/api/public/hello")
    public Map<String, String> publicHello() {
        return Map.of("message", "Hello! This endpoint is public.");
    }

    @GetMapping("/api/student/profile")
    public Map<String, String> studentProfile(Authentication authentication) {
        return Map.of("username", authentication.getName(), "role", "STUDENT");
    }

    @GetMapping("/api/admin/dashboard")
    public Map<String, String> adminDashboard(Authentication authentication) {
        return Map.of("username", authentication.getName(), "message", "ADMIN dashboard");
    }
}

