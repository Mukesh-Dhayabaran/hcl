package com.example.booksapi.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import io.swagger.v3.oas.annotations.media.Schema;

@JacksonXmlRootElement(localName = "author")
@Schema(description = "Represents an author in the library catalog")
public record Author(
        @Schema(description = "Unique author identifier", example = "1")
        Long id,

        @Schema(description = "Author full name", example = "Robert C. Martin")
        String name,

        @Schema(description = "Country of origin", example = "USA")
        String country
) {
}