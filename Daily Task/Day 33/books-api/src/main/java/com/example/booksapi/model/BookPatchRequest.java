package com.example.booksapi.model;

import com.example.booksapi.validation.ValidIsbn;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(description = "Payload for partially updating one or more fields of an existing book")
public record BookPatchRequest(
        @Schema(description = "Updated author ID", example = "2")
        @Positive(message = "Author ID must be a positive number")
        Long authorId,

        @Schema(description = "Updated valid ISBN-10 or ISBN-13", example = "978-0134685991")
        @ValidIsbn
        String isbn,

        @Schema(description = "Updated book title", example = "Effective Java (3rd Edition)")
        @Size(min = 2, max = 150, message = "Title must be between 2 and 150 characters")
        @Pattern(regexp = ".*\\S.*", message = "Title cannot be blank")
        String title,

        @Schema(description = "Updated author name", example = "Joshua Bloch")
        @Size(min = 2, max = 100, message = "Author name must be between 2 and 100 characters")
        @Pattern(regexp = ".*\\S.*", message = "Author name cannot be blank")
        String author,

        @Schema(description = "Updated category", example = "Java")
        @Size(min = 2, max = 60, message = "Category must be between 2 and 60 characters")
        @Pattern(regexp = ".*\\S.*", message = "Category cannot be blank")
        String category,

        @Schema(description = "Updated available copy count", example = "9")
        @Min(value = 0, message = "Available copies cannot be negative")
        @Max(value = 1000, message = "Available copies cannot exceed 1000")
        Integer availableCopies
) {
}