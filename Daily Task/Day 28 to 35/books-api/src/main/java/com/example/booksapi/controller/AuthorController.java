package com.example.booksapi.controller;

import com.example.booksapi.config.OpenApiConfig;
import com.example.booksapi.model.Author;
import com.example.booksapi.model.AuthorPageResponse;
import com.example.booksapi.model.AuthorRequest;
import com.example.booksapi.model.Book;
import com.example.booksapi.model.BookRequest;
import com.example.booksapi.service.AuthorService;
import com.example.booksapi.service.BookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@Validated
@RequestMapping(
        value = "/api/v1/authors",
        produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE}
)
@Tag(name = "Authors", description = "Author CRUD, pagination, and nested /authors/{id}/books endpoints")
@SecurityRequirement(name = "httpBasic")
public class AuthorController {

    private final AuthorService authorService;
    private final BookService bookService;

    public AuthorController(AuthorService authorService, BookService bookService) {
        this.authorService = authorService;
        this.bookService = bookService;
    }

    @Operation(summary = "List authors", description = "Returns a bounded, sorted page of authors.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Authors retrieved successfully",
                    content = {
                            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    schema = @Schema(implementation = AuthorPageResponse.class),
                                    examples = @ExampleObject(value = """
                                            {
                                              "content": [{"id": 1, "name": "Robert C. Martin", "country": "USA"}],
                                              "page": 0,
                                              "size": 10,
                                              "totalElements": 1,
                                              "totalPages": 1,
                                              "first": true,
                                              "last": true
                                            }
                                            """)),
                            @Content(mediaType = MediaType.APPLICATION_XML_VALUE,
                                    schema = @Schema(implementation = AuthorPageResponse.class))
                    }),
            @ApiResponse(responseCode = "400", description = "Invalid page, size, sort field, or direction",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = OpenApiConfig.ApiProblemDetail.class)))
    })
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping
    public ResponseEntity<AuthorPageResponse> getAllAuthors(
            @Parameter(description = "Zero-based page index", example = "0")
            @Min(value = 0, message = "Page must be zero or greater")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of results per page (maximum 100)", example = "10")
            @Min(value = 1, message = "Size must be at least 1")
            @Max(value = 100, message = "Size cannot exceed 100")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Allowlisted sort field", example = "name",
                    schema = @Schema(allowableValues = {"id", "name", "country"}))
            @Pattern(regexp = "id|name|country", message = "sortBy must be one of id, name, country")
            @RequestParam(defaultValue = "id") String sortBy,
            @Parameter(description = "Sort direction", example = "ASC",
                    schema = @Schema(allowableValues = {"ASC", "DESC"}))
            @Pattern(regexp = "(?i)ASC|DESC", message = "direction must be ASC or DESC")
            @RequestParam(defaultValue = "ASC") String direction
    ) {
        return ResponseEntity.ok(authorService.getAuthors(page, size, sortBy, direction));
    }

    @Operation(summary = "Get an author by ID", description = "Retrieves a single author by ID.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Author found",
                    content = {
                            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    schema = @Schema(implementation = Author.class),
                                    examples = @ExampleObject(value = """
                                            {
                                              "id": 1,
                                              "name": "Robert C. Martin",
                                              "country": "USA"
                                            }
                                            """)),
                            @Content(mediaType = MediaType.APPLICATION_XML_VALUE,
                                    schema = @Schema(implementation = Author.class))
                    }
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid author ID format",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = OpenApiConfig.ApiProblemDetail.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "type": "https://api.books.example.com/errors/type-mismatch",
                                      "title": "Invalid Parameter Type",
                                      "status": 400,
                                      "detail": "Invalid value 'abc' for parameter 'id'",
                                      "instance": "/api/v1/authors/abc",
                                      "timestamp": "2026-12-22T08:30:00Z",
                                      "errors": [
                                        {
                                          "field": "id",
                                          "rejectedValue": "abc",
                                          "message": "Expected type: Long"
                                        }
                                      ]
                                    }
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Author not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = OpenApiConfig.ApiProblemDetail.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "type": "https://api.books.example.com/errors/not-found",
                                      "title": "Resource Not Found",
                                      "status": 404,
                                      "detail": "Author not found with ID: 99",
                                      "instance": "/api/v1/authors/99",
                                      "timestamp": "2026-12-22T08:30:00Z"
                                    }
                                    """)
                    )
            )
    })
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<Author> getAuthorById(
            @Parameter(description = "Author ID", example = "1") @PathVariable Long id
    ) {
        return ResponseEntity.ok(authorService.getAuthorById(id));
    }

    @Operation(summary = "Create an author", description = "Creates an author and returns its resource URI in the Location header.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Author created successfully",
                    headers = @Header(name = "Location", description = "URI of the created author",
                            schema = @Schema(type = "string", example = "http://localhost:8081/api/v1/authors/5")),
                    content = {
                            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    schema = @Schema(implementation = Author.class),
                                    examples = @ExampleObject(value = """
                                            {"id": 5, "name": "Ursula K. Le Guin", "country": "USA"}
                                            """)),
                            @Content(mediaType = MediaType.APPLICATION_XML_VALUE,
                                    schema = @Schema(implementation = Author.class))
                    }),
            @ApiResponse(responseCode = "400", description = "Malformed or invalid author request",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = OpenApiConfig.ApiProblemDetail.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "type": "https://api.books.example.com/errors/validation-failed",
                                      "title": "Validation Failed",
                                      "status": 400,
                                      "detail": "Request validation failed for 1 field(s)",
                                      "instance": "/api/v1/authors",
                                      "timestamp": "2026-12-22T08:30:00Z",
                                      "errors": [{"field": "name", "rejectedValue": "", "message": "must not be blank"}]
                                    }
                                    """)))
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    public ResponseEntity<Author> createAuthor(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Author details", required = true,
                    content = {
                            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    examples = @ExampleObject(value = """
                                            {"name": "Ursula K. Le Guin", "country": "USA"}
                                            """)),
                            @Content(mediaType = MediaType.APPLICATION_XML_VALUE,
                                    examples = @ExampleObject(value = """
                                            <author><name>Ursula K. Le Guin</name><country>USA</country></author>
                                            """))
                    })
            @Valid @org.springframework.web.bind.annotation.RequestBody AuthorRequest request
    ) {
        Author created = authorService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Replace an author", description = "Replaces the name and country of an existing author.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Author updated successfully",
                    content = {
                            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    schema = @Schema(implementation = Author.class),
                                    examples = @ExampleObject(value = """
                                            {"id": 1, "name": "Robert Martin", "country": "United States"}
                                            """)),
                            @Content(mediaType = MediaType.APPLICATION_XML_VALUE,
                                    schema = @Schema(implementation = Author.class))
                    }),
            @ApiResponse(responseCode = "400", description = "Malformed or invalid author request",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = OpenApiConfig.ApiProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Author not found",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = OpenApiConfig.ApiProblemDetail.class)))
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping(value = "/{id}", consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    public ResponseEntity<Author> updateAuthor(
            @Parameter(description = "Author ID", example = "1") @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Complete replacement author details", required = true,
                    content = {
                            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    examples = @ExampleObject(value = """
                                            {"name": "Robert Martin", "country": "United States"}
                                            """)),
                            @Content(mediaType = MediaType.APPLICATION_XML_VALUE,
                                    examples = @ExampleObject(value = """
                                            <author><name>Robert Martin</name><country>United States</country></author>
                                            """))
                    })
            @Valid @org.springframework.web.bind.annotation.RequestBody AuthorRequest request
    ) {
        return ResponseEntity.ok(authorService.update(id, request));
    }

    @Operation(summary = "Delete an author", description = "Deletes an author; associated books are retained without an author.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Author deleted; no response body"),
            @ApiResponse(responseCode = "404", description = "Author not found",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = OpenApiConfig.ApiProblemDetail.class)))
    })
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAuthor(
            @Parameter(description = "Author ID", example = "1") @PathVariable Long id
    ) {
        authorService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "List all books by a specific author", description = "Nested resource endpoint returning all books written by the given author.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Books for author retrieved",
                    content = {
                            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    schema = @Schema(type = "array", implementation = Book.class),
                                    examples = @ExampleObject(value = """
                                            [
                                              {
                                                "id": 1,
                                                "authorId": 1,
                                                "isbn": "978-0132350884",
                                                "title": "Clean Code",
                                                "author": "Robert C. Martin",
                                                "category": "Software Engineering",
                                                "availableCopies": 5
                                              }
                                            ]
                                            """)),
                            @Content(mediaType = MediaType.APPLICATION_XML_VALUE,
                                    schema = @Schema(type = "array", implementation = Book.class))
                    }
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid author ID format",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = OpenApiConfig.ApiProblemDetail.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "type": "https://api.books.example.com/errors/type-mismatch",
                                      "title": "Invalid Parameter Type",
                                      "status": 400,
                                      "detail": "Invalid value 'abc' for parameter 'id'",
                                      "instance": "/api/v1/authors/abc/books",
                                      "timestamp": "2026-12-22T08:30:00Z",
                                      "errors": [
                                        {
                                          "field": "id",
                                          "rejectedValue": "abc",
                                          "message": "Expected type: Long"
                                        }
                                      ]
                                    }
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Author not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = OpenApiConfig.ApiProblemDetail.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "type": "https://api.books.example.com/errors/not-found",
                                      "title": "Resource Not Found",
                                      "status": 404,
                                      "detail": "Author not found with ID: 99",
                                      "instance": "/api/v1/authors/99/books",
                                      "timestamp": "2026-12-22T08:30:00Z"
                                    }
                                    """)
                    )
            )
    })
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping("/{id}/books")
    public ResponseEntity<List<Book>> getBooksByAuthor(
            @Parameter(description = "Author ID", example = "1") @PathVariable Long id
    ) {
        return ResponseEntity.ok(bookService.getBooksByAuthorId(id));
    }

    @Operation(summary = "Create a book under a specific author", description = "Creates a new book linked to the given author ID and returns 201 Created.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Book created under author",
                    headers = @Header(
                            name = "Location",
                            description = "URI of the created book",
                            schema = @Schema(type = "string", example = "http://localhost:8081/api/v1/books/6")
                    ),
                    content = {
                            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    schema = @Schema(implementation = Book.class),
                                    examples = @ExampleObject(value = """
                                            {
                                              "id": 6,
                                              "authorId": 2,
                                              "isbn": "978-0321349606",
                                              "title": "Java Concurrency in Practice",
                                              "author": "Joshua Bloch",
                                              "category": "Java",
                                              "availableCopies": 5
                                            }
                                            """)),
                            @Content(mediaType = MediaType.APPLICATION_XML_VALUE, schema = @Schema(implementation = Book.class))
                    }
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Validation failed, malformed payload, invalid parameter type, or duplicate ISBN",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = OpenApiConfig.ApiProblemDetail.class),
                            examples = {
                                    @ExampleObject(name = "validation-error", value = """
                                            {
                                              "type": "https://api.books.example.com/errors/validation-failed",
                                              "title": "Validation Failed",
                                              "status": 400,
                                              "detail": "Request validation failed for 1 field(s)",
                                              "instance": "/api/v1/authors/2/books",
                                              "timestamp": "2026-12-22T08:30:00Z",
                                              "errors": [
                                                {
                                                  "field": "isbn",
                                                  "rejectedValue": "12345",
                                                  "message": "Invalid ISBN format. Must be a valid 10-digit or 13-digit ISBN (e.g., 978-0132350884)"
                                                }
                                              ]
                                            }
                                            """),
                                    @ExampleObject(name = "invalid-author-id", value = """
                                            {
                                              "type": "https://api.books.example.com/errors/type-mismatch",
                                              "title": "Invalid Parameter Type",
                                              "status": 400,
                                              "detail": "Invalid value 'abc' for parameter 'id'",
                                              "instance": "/api/v1/authors/abc/books",
                                              "timestamp": "2026-12-22T08:30:00Z",
                                              "errors": [
                                                {
                                                  "field": "id",
                                                  "rejectedValue": "abc",
                                                  "message": "Expected type: Long"
                                                }
                                              ]
                                            }
                                            """)
                            }
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Author not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = OpenApiConfig.ApiProblemDetail.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "type": "https://api.books.example.com/errors/not-found",
                                      "title": "Resource Not Found",
                                      "status": 404,
                                      "detail": "Author not found with ID: 99",
                                      "instance": "/api/v1/authors/99/books",
                                      "timestamp": "2026-12-22T08:30:00Z"
                                    }
                                    """)
                    )
            )
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(value = "/{id}/books", consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    public ResponseEntity<Book> addBookForAuthor(
            @Parameter(description = "Author ID", example = "2") @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Book details to add for this author",
                    required = true,
                    content = @Content(examples = @ExampleObject(value = """
                            {
                              "isbn": "978-0321349606",
                              "title": "Java Concurrency in Practice",
                              "author": "Joshua Bloch",
                              "category": "Java",
                              "availableCopies": 5
                            }
                            """))
            )
            @Valid @RequestBody BookRequest request
    ) {
        Book created = bookService.createBookForAuthor(id, request);
        URI location = ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .path("/api/v1/books/{bookId}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }
}