package com.example.booksapi.controller;

import com.example.booksapi.config.OpenApiConfig;
import com.example.booksapi.model.Author;
import com.example.booksapi.model.Book;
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
        value = "/api/v1/authors",
        produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE}
)
@Tag(name = "Authors", description = "Author lookup and nested /authors/{id}/books endpoints")
public class AuthorController {

    private final BookService bookService;

    public AuthorController(BookService bookService) {
        this.bookService = bookService;
    }

    @Operation(summary = "List all authors", description = "Retrieves all registered authors.")
    @ApiResponse(
            responseCode = "200",
            description = "Authors retrieved successfully",
            content = {
                    @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(type = "array", implementation = Author.class),
                            examples = @ExampleObject(value = """
                                    [
                                      {
                                        "id": 1,
                                        "name": "Robert C. Martin",
                                        "country": "USA"
                                      }
                                    ]
                                    """)),
                    @Content(mediaType = MediaType.APPLICATION_XML_VALUE,
                            schema = @Schema(type = "array", implementation = Author.class))
            }
    )
    @GetMapping
    public ResponseEntity<List<Author>> getAllAuthors() {
        return ResponseEntity.ok(bookService.getAllAuthors());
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
                            @Content(mediaType = MediaType.APPLICATION_XML_VALUE, schema = @Schema(implementation = Author.class))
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
    @GetMapping("/{id}")
    public ResponseEntity<Author> getAuthorById(
            @Parameter(description = "Author ID", example = "1") @PathVariable Long id
    ) {
        return ResponseEntity.ok(bookService.getAuthorById(id));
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