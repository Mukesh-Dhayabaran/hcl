package com.example.booksapi.controller;

import com.example.booksapi.config.OpenApiConfig;
import com.example.booksapi.model.Book;
import com.example.booksapi.model.BookPatchRequest;
import com.example.booksapi.model.BookRequest;
import com.example.booksapi.service.BookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping(
        value = "/api/v1/books",
        produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE}
)
@Tag(name = "Books", description = "CRUD, search, and partial-update endpoints for library books")
public class BookController {

    private static final String VALIDATION_ERROR_EXAMPLE = """
            {
              "type": "https://api.books.example.com/errors/validation-failed",
              "title": "Validation Failed",
              "status": 400,
              "detail": "Request validation failed for 1 field(s)",
              "instance": "/api/v1/books",
              "timestamp": "2026-12-22T08:30:00Z",
              "errors": [
                {
                  "field": "isbn",
                  "rejectedValue": "12345",
                  "message": "Invalid ISBN format. Must be a valid 10-digit or 13-digit ISBN (e.g., 978-0132350884)"
                }
              ]
            }
            """;

    private static final String BOOK_NOT_FOUND_EXAMPLE = """
            {
              "type": "https://api.books.example.com/errors/not-found",
              "title": "Resource Not Found",
              "status": 404,
              "detail": "Book not found with ID: 99",
              "instance": "/api/v1/books/99",
              "timestamp": "2026-12-22T08:30:00Z"
            }
            """;

    private static final String INVALID_ID_EXAMPLE = """
            {
              "type": "https://api.books.example.com/errors/type-mismatch",
              "title": "Invalid Parameter Type",
              "status": 400,
              "detail": "Invalid value 'abc' for parameter 'id'",
              "instance": "/api/v1/books/abc",
              "timestamp": "2026-12-22T08:30:00Z",
              "errors": [
                {
                  "field": "id",
                  "rejectedValue": "abc",
                  "message": "Expected type: Long"
                }
              ]
            }
            """;

    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @Operation(
            summary = "Search or list all books",
            description = "Retrieves all books or filters them by title, author, category, and availability. Supports JSON and XML via Accept header."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Books retrieved successfully",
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
                    description = "Invalid query parameter type",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = OpenApiConfig.ApiProblemDetail.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "type": "https://api.books.example.com/errors/type-mismatch",
                                      "title": "Invalid Parameter Type",
                                      "status": 400,
                                      "detail": "Invalid value 'sometimes' for parameter 'available'",
                                      "instance": "/api/v1/books",
                                      "timestamp": "2026-12-22T08:30:00Z",
                                      "errors": [
                                        {
                                          "field": "available",
                                          "rejectedValue": "sometimes",
                                          "message": "Expected type: Boolean"
                                        }
                                      ]
                                    }
                                    """)
                    )
            )
    })
    @GetMapping
    public ResponseEntity<List<Book>> getBooks(
            @Parameter(description = "Filter by partial case-insensitive title", example = "Clean")
            @RequestParam(required = false) String title,
            @Parameter(description = "Filter by partial case-insensitive author name", example = "Martin")
            @RequestParam(required = false) String author,
            @Parameter(description = "Filter by exact category", example = "Java")
            @RequestParam(required = false) String category,
            @Parameter(description = "Filter by stock availability (true = availableCopies > 0)", example = "true")
            @RequestParam(required = false) Boolean available
    ) {
        return ResponseEntity.ok(bookService.searchBooks(title, author, category, available));
    }

    @Operation(summary = "Get a book by ID", description = "Returns a single book by its unique identifier.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Book found",
                    content = {
                            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    schema = @Schema(implementation = Book.class),
                                    examples = @ExampleObject(value = """
                                            {
                                              "id": 1,
                                              "authorId": 1,
                                              "isbn": "978-0132350884",
                                              "title": "Clean Code",
                                              "author": "Robert C. Martin",
                                              "category": "Software Engineering",
                                              "availableCopies": 5
                                            }
                                            """)),
                            @Content(mediaType = MediaType.APPLICATION_XML_VALUE, schema = @Schema(implementation = Book.class))
                    }
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid ID format",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = OpenApiConfig.ApiProblemDetail.class),
                            examples = @ExampleObject(value = INVALID_ID_EXAMPLE)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Book not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = OpenApiConfig.ApiProblemDetail.class),
                            examples = @ExampleObject(value = BOOK_NOT_FOUND_EXAMPLE)
                    )
            )
    })
    @GetMapping("/{id}")
    public ResponseEntity<Book> getBookById(
            @Parameter(description = "Book ID", example = "1") @PathVariable Long id
    ) {
        return ResponseEntity.ok(bookService.getById(id));
    }

    @Operation(
            summary = "Create a new book",
            description = "Validates the book payload (including @ValidIsbn checksum) and returns 201 Created with a Location header."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Book created successfully",
                    headers = @Header(name = "Location", description = "URI of the newly created book", schema = @Schema(type = "string", example = "http://localhost:8081/api/v1/books/6")),
                    content = {
                            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    schema = @Schema(implementation = Book.class),
                                    examples = @ExampleObject(value = """
                                            {
                                              "id": 6,
                                              "authorId": 1,
                                              "isbn": "978-0441172719",
                                              "title": "Dune",
                                              "author": "Frank Herbert",
                                              "category": "Sci-Fi",
                                              "availableCopies": 4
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
                            examples = @ExampleObject(value = VALIDATION_ERROR_EXAMPLE)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Referenced authorId does not exist",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = OpenApiConfig.ApiProblemDetail.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "type": "https://api.books.example.com/errors/not-found",
                                      "title": "Resource Not Found",
                                      "status": 404,
                                      "detail": "Author not found with ID: 99",
                                      "instance": "/api/v1/books",
                                      "timestamp": "2026-12-22T08:30:00Z"
                                    }
                                    """)
                    )
            )
    })
    @PostMapping(consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    public ResponseEntity<Book> createBook(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Book details to create",
                    required = true,
                    content = @Content(examples = @ExampleObject(value = """
                            {
                              "authorId": 1,
                              "isbn": "978-0441172719",
                              "title": "Dune",
                              "author": "Frank Herbert",
                              "category": "Sci-Fi",
                              "availableCopies": 4
                            }
                            """))
            )
            @Valid @RequestBody BookRequest request
    ) {
        Book created = bookService.create(request);
        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Fully replace an existing book", description = "Replaces all fields of an existing book by ID.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Book updated successfully",
                    content = {
                            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    schema = @Schema(implementation = Book.class),
                                    examples = @ExampleObject(value = """
                                            {
                                              "id": 1,
                                              "authorId": 1,
                                              "isbn": "978-0441172719",
                                              "title": "Dune",
                                              "author": "Frank Herbert",
                                              "category": "Sci-Fi",
                                              "availableCopies": 4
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
                            examples = @ExampleObject(value = """
                                    {
                                      "type": "https://api.books.example.com/errors/validation-failed",
                                      "title": "Validation Failed",
                                      "status": 400,
                                      "detail": "Request validation failed for 1 field(s)",
                                      "instance": "/api/v1/books/1",
                                      "timestamp": "2026-12-22T08:30:00Z",
                                      "errors": [
                                        {
                                          "field": "isbn",
                                          "rejectedValue": "12345",
                                          "message": "Invalid ISBN format. Must be a valid 10-digit or 13-digit ISBN (e.g., 978-0132350884)"
                                        }
                                      ]
                                    }
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Book or referenced author not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = OpenApiConfig.ApiProblemDetail.class),
                            examples = @ExampleObject(value = BOOK_NOT_FOUND_EXAMPLE)
                    )
            )
    })
    @PutMapping(value = "/{id}", consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    public ResponseEntity<Book> updateBook(
            @Parameter(description = "Book ID", example = "1") @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Complete replacement book details",
                    required = true,
                    content = @Content(examples = @ExampleObject(value = """
                            {
                              "authorId": 1,
                              "isbn": "978-0441172719",
                              "title": "Dune",
                              "author": "Frank Herbert",
                              "category": "Sci-Fi",
                              "availableCopies": 4
                            }
                            """))
            )
            @Valid @RequestBody BookRequest request
    ) {
        return ResponseEntity.ok(bookService.update(id, request));
    }

    @Operation(summary = "Partially update an existing book", description = "Updates only the non-null fields provided in the request body.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Book partially updated",
                    content = {
                            @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    schema = @Schema(implementation = Book.class),
                                    examples = @ExampleObject(value = """
                                            {
                                              "id": 1,
                                              "authorId": 1,
                                              "isbn": "978-0132350884",
                                              "title": "Clean Code",
                                              "author": "Robert C. Martin",
                                              "category": "Software Engineering",
                                              "availableCopies": 9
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
                            examples = @ExampleObject(value = """
                                    {
                                      "type": "https://api.books.example.com/errors/validation-failed",
                                      "title": "Validation Failed",
                                      "status": 400,
                                      "detail": "Request validation failed for 1 field(s)",
                                      "instance": "/api/v1/books/1",
                                      "timestamp": "2026-12-22T08:30:00Z",
                                      "errors": [
                                        {
                                          "field": "availableCopies",
                                          "rejectedValue": -1,
                                          "message": "Available copies cannot be negative"
                                        }
                                      ]
                                    }
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Book or referenced author not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = OpenApiConfig.ApiProblemDetail.class),
                            examples = @ExampleObject(value = BOOK_NOT_FOUND_EXAMPLE)
                    )
            )
    })
    @PatchMapping(value = "/{id}", consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
    public ResponseEntity<Book> patchBook(
            @Parameter(description = "Book ID", example = "1") @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Fields to partially update",
                    content = @Content(examples = @ExampleObject(value = """
                            {
                              "availableCopies": 9
                            }
                            """))
            )
            @Valid @RequestBody BookPatchRequest patchRequest
    ) {
        return ResponseEntity.ok(bookService.patch(id, patchRequest));
    }

    @Operation(summary = "Delete a book", description = "Deletes a book by ID and returns 204 No Content.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Book deleted successfully; the response has no body."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid ID format",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = OpenApiConfig.ApiProblemDetail.class),
                            examples = @ExampleObject(value = INVALID_ID_EXAMPLE)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Book not found",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = OpenApiConfig.ApiProblemDetail.class),
                            examples = @ExampleObject(value = BOOK_NOT_FOUND_EXAMPLE)
                    )
            )
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBook(
            @Parameter(description = "Book ID", example = "1") @PathVariable Long id
    ) {
        bookService.delete(id);
        return ResponseEntity.noContent().build();
    }
}