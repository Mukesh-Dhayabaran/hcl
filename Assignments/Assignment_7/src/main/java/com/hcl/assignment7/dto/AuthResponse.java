package com.hcl.assignment7.dto;

public record AuthResponse(String accessToken, String tokenType, long expiresInSeconds) {
}

