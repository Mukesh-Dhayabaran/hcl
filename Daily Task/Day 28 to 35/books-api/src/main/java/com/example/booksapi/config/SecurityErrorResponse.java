package com.example.booksapi.config;

import java.time.Instant;

public record SecurityErrorResponse(
        String type,
        String title,
        int status,
        String detail,
        Instant timestamp
) {
}
