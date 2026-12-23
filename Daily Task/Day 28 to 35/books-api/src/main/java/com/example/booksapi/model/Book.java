package com.example.booksapi.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import io.swagger.v3.oas.annotations.media.Schema;

@JacksonXmlRootElement(localName = "book")
@Schema(description = "Represents a book resource in the library catalog")
public record Book(
        @Schema(description = "Unique book identifier", example = "1")
        Long id,

        @Schema(description = "Associated author identifier", example = "1")
        Long authorId,

        @Schema(description = "Valid 10-digit or 13-digit ISBN", example = "978-0132350884")
        String isbn,

        @Schema(description = "Title of the book", example = "Clean Code")
        String title,

        @Schema(description = "Full name of the author", example = "Robert C. Martin")
        String author,

        @Schema(description = "Book category or genre", example = "Software Engineering")
        String category,

        @Schema(description = "Number of copies currently available", example = "5")
        int availableCopies
) {
}