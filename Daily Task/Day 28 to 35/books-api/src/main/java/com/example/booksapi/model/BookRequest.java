package com.example.booksapi.model;

import com.example.booksapi.validation.ValidIsbn;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(description = "Payload for creating or fully replacing a book")
public record BookRequest(
        @Schema(description = "Optional existing author ID", example = "1")
        @Positive(message = "Author ID must be a positive number")
        Long authorId,

        @Schema(description = "Valid ISBN-10 or ISBN-13 checksum string", example = "978-0441172719")
        @NotBlank(message = "ISBN is required")
        @ValidIsbn
        String isbn,

        @Schema(description = "Book title (2 to 150 characters)", example = "Dune")
        @NotBlank(message = "Title is required")
        @Size(min = 2, max = 150, message = "Title must be between 2 and 150 characters")
        String title,

        @Schema(description = "Author full name (2 to 100 characters)", example = "Frank Herbert")
        @NotBlank(message = "Author name is required")
        @Size(min = 2, max = 100, message = "Author name must be between 2 and 100 characters")
        String author,

        @Schema(description = "Book genre/category (2 to 60 characters)", example = "Sci-Fi")
        @NotBlank(message = "Category is required")
        @Size(min = 2, max = 60, message = "Category must be between 2 and 60 characters")
        String category,

        @Schema(description = "Available inventory copies (0 to 1000)", example = "4")
        @NotNull(message = "Available copies is required")
        @Min(value = 0, message = "Available copies cannot be negative")
        @Max(value = 1000, message = "Available copies cannot exceed 1000")
        Integer availableCopies
) {
}