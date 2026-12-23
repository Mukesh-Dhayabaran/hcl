package com.example.booksapi.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "Quantity of copies to borrow")
public record BorrowRequest(
        @Schema(description = "Positive number of copies to borrow", example = "1")
        @NotNull(message = "Quantity is required")
        @Positive(message = "Quantity must be a positive number")
        Integer quantity
) {
}
