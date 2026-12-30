package com.example.booksapi.controller;

import com.example.booksapi.config.SecurityConfiguration;
import com.example.booksapi.config.JsonAccessDeniedHandler;
import com.example.booksapi.config.JsonAuthenticationEntryPoint;
import com.example.booksapi.exception.BookNotFoundException;
import com.example.booksapi.exception.InsufficientCopiesException;
import com.example.booksapi.model.Book;
import com.example.booksapi.model.BookRequest;
import com.example.booksapi.service.BookService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookController.class)
@Import({SecurityConfiguration.class, JsonAuthenticationEntryPoint.class, JsonAccessDeniedHandler.class})
@WithMockUser(roles = "ADMIN")
class BookControllerValidationTest {

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookService bookService;

    @Test
    void postValidRequestReturnsCreatedBook() throws Exception {
        Book created = new Book(42L, null, "9780132350884", "Clean Code", "Robert C. Martin",
                "Software Engineering", 5);
        when(bookService.create(any(BookRequest.class))).thenReturn(created);

        mockMvc.perform(post("/api/v1/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "isbn": "9780132350884",
                                  "title": "Clean Code",
                                  "author": "Robert C. Martin",
                                  "category": "Software Engineering",
                                  "availableCopies": 5
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/books/42"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.isbn").value("9780132350884"))
                .andExpect(jsonPath("$.title").value("Clean Code"))
                .andExpect(jsonPath("$.author").value("Robert C. Martin"))
                .andExpect(jsonPath("$.category").value("Software Engineering"))
                .andExpect(jsonPath("$.availableCopies").value(5));

        verify(bookService).create(any(BookRequest.class));
    }

    @Test
    void postBlankTitleReturnsProblemDetailWithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "isbn": "9780132350884",
                                  "title": "",
                                  "author": "Robert C. Martin",
                                  "category": "Software Engineering",
                                  "availableCopies": 5
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://api.books.example.com/errors/validation-failed"))
                .andExpect(jsonPath("$.title").value("Validation Failed"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Request validation failed for 2 field(s)"))
                .andExpect(jsonPath("$.instance").value("/api/v1/books"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.errors[*].field", hasItem("title")))
                .andExpect(jsonPath("$.errors[*].rejectedValue", hasItem("")));
    }

    @Test
    void postInvalidIsbnChecksumReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "isbn": "0132350884",
                                  "title": "Clean Code",
                                  "author": "Robert C. Martin",
                                  "category": "Software Engineering",
                                  "availableCopies": 5
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postNegativeAvailableCopiesReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "isbn": "0132350882",
                                  "title": "Clean Code",
                                  "author": "Robert C. Martin",
                                  "category": "Software Engineering",
                                  "availableCopies": -1
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postMalformedJsonReturnsMalformedPayloadProblemDetail() throws Exception {
        mockMvc.perform(post("/api/v1/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://api.books.example.com/errors/malformed-payload"))
                .andExpect(jsonPath("$.title").value("Malformed Request Payload"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Malformed request body or invalid field data type"))
                .andExpect(jsonPath("$.instance").value("/api/v1/books"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.errors[0].field").value("body"))
                .andExpect(jsonPath("$.errors[0].rejectedValue").doesNotExist())
                .andExpect(jsonPath("$.errors[0].message").value("Could not parse request JSON/XML payload"));
    }

    @Test
    void missingBookReturnsNotFoundProblemDetail() throws Exception {
        when(bookService.getById(99L)).thenThrow(new BookNotFoundException(99L));

        mockMvc.perform(get("/api/v1/books/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://api.books.example.com/errors/not-found"))
                .andExpect(jsonPath("$.title").value("Resource Not Found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Book not found with ID: 99"))
                .andExpect(jsonPath("$.instance").value("/api/v1/books/99"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void bookListingRejectsPageSizeAboveMaximum() throws Exception {
        mockMvc.perform(get("/api/v1/books").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Validation Failed"));
    }

    @Test
    void borrowRejectsNonPositiveQuantity() throws Exception {
        mockMvc.perform(post("/api/v1/books/1/borrow")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Validation Failed"));
    }

    @Test
    void borrowWithInsufficientStockReturnsConflictProblemDetail() throws Exception {
        when(bookService.borrow(1L, 2)).thenThrow(new InsufficientCopiesException(1L, 2, 1));

        mockMvc.perform(post("/api/v1/books/1/borrow")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 2}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://api.books.example.com/errors/conflict"))
                .andExpect(jsonPath("$.status").value(409));
    }
}
