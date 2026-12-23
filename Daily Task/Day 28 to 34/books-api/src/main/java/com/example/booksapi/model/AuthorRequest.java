package com.example.booksapi.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JacksonXmlRootElement(localName = "author")
@Schema(description = "Author details for creation or full replacement")
public record AuthorRequest(
        @Schema(description = "Author full name", example = "Robert C. Martin", maxLength = 100)
        @NotBlank
        @Size(max = 100)
        String name,

        @Schema(description = "Country of origin", example = "USA", maxLength = 80)
        @NotBlank
        @Size(max = 80)
        String country
) {
}
