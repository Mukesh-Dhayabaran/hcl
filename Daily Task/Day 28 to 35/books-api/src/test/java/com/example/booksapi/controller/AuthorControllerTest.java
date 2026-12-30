package com.example.booksapi.controller;

import com.example.booksapi.config.SecurityConfiguration;
import com.example.booksapi.config.JsonAccessDeniedHandler;
import com.example.booksapi.config.JsonAuthenticationEntryPoint;
import com.example.booksapi.exception.AuthorNotFoundException;
import com.example.booksapi.model.Author;
import com.example.booksapi.model.AuthorPageResponse;
import com.example.booksapi.model.AuthorRequest;
import com.example.booksapi.model.Book;
import com.example.booksapi.model.BookRequest;
import com.example.booksapi.service.AuthorService;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthorController.class)
@Import({SecurityConfiguration.class, JsonAuthenticationEntryPoint.class, JsonAccessDeniedHandler.class})
@WithMockUser(roles = "ADMIN")
class AuthorControllerTest {

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthorService authorService;

    @MockitoBean
    private BookService bookService;

    @Test
    void listAuthorsReturnsPageAndPassesPaginationAndSortOptions() throws Exception {
        when(authorService.getAuthors(1, 5, "name", "DESC"))
                .thenReturn(new AuthorPageResponse(List.of(new Author(8L, "Ursula K. Le Guin", "USA")),
                        1, 5, 6, 2, false, true));

        mockMvc.perform(get("/api/v1/authors")
                        .param("page", "1")
                        .param("size", "5")
                        .param("sortBy", "name")
                        .param("direction", "DESC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(8))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.totalElements").value(6))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        verify(authorService).getAuthors(1, 5, "name", "DESC");
    }

    @Test
    void listAuthorsUsesDocumentedDefaults() throws Exception {
        when(authorService.getAuthors(0, 10, "id", "ASC"))
                .thenReturn(new AuthorPageResponse(List.of(), 0, 10, 0, 0, true, true));

        mockMvc.perform(get("/api/v1/authors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10));

        verify(authorService).getAuthors(0, 10, "id", "ASC");
    }

    @Test
    void listAuthorsRejectsInvalidPaginationSortingAndDirection() throws Exception {
        mockMvc.perform(get("/api/v1/authors").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mockMvc.perform(get("/api/v1/authors").param("size", "0"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/authors").param("size", "101"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/authors").param("sortBy", "books"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/authors").param("direction", "sideways"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createAuthorReturnsCreatedWithLocation() throws Exception {
        when(authorService.create(any(AuthorRequest.class))).thenReturn(new Author(42L, "Ursula", "USA"));

        mockMvc.perform(post("/api/v1/authors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": " Ursula ", "country": " USA "}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/authors/42"))
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.name").value("Ursula"));

        verify(authorService).create(any(AuthorRequest.class));
    }

    @Test
    void getAuthorReturnsOk() throws Exception {
        when(authorService.getAuthorById(1L)).thenReturn(new Author(1L, "Robert C. Martin", "USA"));

        mockMvc.perform(get("/api/v1/authors/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.country").value("USA"));
    }

    @Test
    void updateAuthorReturnsOk() throws Exception {
        when(authorService.update(org.mockito.ArgumentMatchers.eq(1L), any(AuthorRequest.class)))
                .thenReturn(new Author(1L, "Robert Martin", "United States"));

        mockMvc.perform(put("/api/v1/authors/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Robert Martin", "country": "United States"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Robert Martin"));

        verify(authorService).update(org.mockito.ArgumentMatchers.eq(1L), any(AuthorRequest.class));
    }

    @Test
    void deleteAuthorReturnsNoContentWithoutBody() throws Exception {
        mockMvc.perform(delete("/api/v1/authors/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(authorService).delete(1L);
    }

    @Test
    void missingAuthorReturnsProblemDetail() throws Exception {
        when(authorService.getAuthorById(99L)).thenThrow(new AuthorNotFoundException(99L));

        mockMvc.perform(get("/api/v1/authors/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Resource Not Found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Author not found with ID: 99"));
    }

    @Test
    void invalidAuthorRequestReturnsValidationProblemDetail() throws Exception {
        mockMvc.perform(post("/api/v1/authors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": " ", "country": "USA"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Validation Failed"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors[0].field").value("name"));
    }

    @Test
    void nestedAuthorBookEndpointsContinueToUseBookService() throws Exception {
        when(bookService.getBooksByAuthorId(1L)).thenReturn(List.of(
                new Book(3L, 1L, "978-0132350884", "Clean Code", "Robert C. Martin",
                        "Software Engineering", 5)));
        when(bookService.createBookForAuthor(org.mockito.ArgumentMatchers.eq(1L), any(BookRequest.class)))
                .thenReturn(new Book(4L, 1L, "978-0321349606", "Java Concurrency",
                        "Joshua Bloch", "Java", 5));

        mockMvc.perform(get("/api/v1/authors/1/books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(3));
        mockMvc.perform(post("/api/v1/authors/1/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "isbn": "978-0321349606",
                                  "title": "Java Concurrency",
                                  "author": "Joshua Bloch",
                                  "category": "Java",
                                  "availableCopies": 5
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/books/4"));

        verify(bookService).getBooksByAuthorId(1L);
        verify(bookService).createBookForAuthor(org.mockito.ArgumentMatchers.eq(1L), any(BookRequest.class));
    }
}
