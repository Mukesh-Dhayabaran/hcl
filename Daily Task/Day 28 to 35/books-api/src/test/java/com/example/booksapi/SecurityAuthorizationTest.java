package com.example.booksapi;

import com.example.booksapi.controller.BookController;
import com.example.booksapi.entity.AuthorEntity;
import com.example.booksapi.entity.BookEntity;
import com.example.booksapi.entity.RoleEntity;
import com.example.booksapi.entity.UserEntity;
import com.example.booksapi.repository.AuthorRepository;
import com.example.booksapi.repository.BookRepository;
import com.example.booksapi.repository.RoleRepository;
import com.example.booksapi.repository.UserRepository;
import com.example.booksapi.service.DatabaseUserDetailsService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:books_security_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver"
})
class SecurityAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private AuthorRepository authorRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private DatabaseUserDetailsService userDetailsService;

    @Autowired
    private BookController bookController;

    private String readerUsername;
    private String readerPassword;
    private String adminUsername;
    private String adminPassword;
    private Long authorId;
    private Long bookId;

    @BeforeEach
    void createUsersAndFixtures() {
        readerUsername = "reader-" + UUID.randomUUID();
        readerPassword = "reader-test-" + UUID.randomUUID();
        adminUsername = "admin-" + UUID.randomUUID();
        adminPassword = "admin-test-" + UUID.randomUUID();
        createUser(readerUsername, readerPassword, "ROLE_USER");
        createUser(adminUsername, adminPassword, "ROLE_ADMIN");

        AuthorEntity author = authorRepository.saveAndFlush(
                new AuthorEntity("Security test author " + UUID.randomUUID(), "Test"));
        authorId = author.getId();
        BookEntity book = bookRepository.saveAndFlush(new BookEntity(
                author, validIsbn(), "Security test book", "Security test author", "Test", 3));
        bookId = book.getId();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void unauthenticatedApiRequestReturnsCustom401Json() throws Exception {
        mockMvc.perform(get("/api/v1/books"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.type").value("https://api.books.example.com/errors/unauthorized"))
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").exists())
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void invalidBasicCredentialsReturnCustom401Json() throws Exception {
        mockMvc.perform(get("/api/v1/books").with(httpBasic(readerUsername, "wrong-password")))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Basic realm=\"Books API\""))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").value("Authentication is required to access this resource."));
    }

    @Test
    void swaggerUiAndOpenApiRemainPublicAndDescribeBasicAuthentication() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.httpBasic.scheme").value("basic"))
                .andExpect(jsonPath("$.paths['/api/v1/books'].get.responses['401'].content['application/json'].schema.$ref")
                        .value("#/components/schemas/SecurityErrorResponse"));
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    void userCanListAndRetrieveBooksAndAuthors() throws Exception {
        mockMvc.perform(get("/api/v1/books").with(readerAuth()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/books/{id}", bookId).with(readerAuth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(bookId));
        mockMvc.perform(get("/api/v1/authors").with(readerAuth()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/authors/{id}", authorId).with(readerAuth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(authorId));
        mockMvc.perform(get("/api/v1/authors/{id}/books", authorId).with(readerAuth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(bookId));
    }

    @Test
    void userCanBorrowBooks() throws Exception {
        mockMvc.perform(post("/api/v1/books/{id}/borrow", bookId)
                        .with(readerAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableCopies").value(2));
    }

    @Test
    void userIsDeniedEveryAdministrativeBookOperation() throws Exception {
        expectForbidden(post("/api/v1/books").with(readerAuth())
                .contentType(MediaType.APPLICATION_JSON).content("{}"));
        expectForbidden(put("/api/v1/books/{id}", bookId).with(readerAuth())
                .contentType(MediaType.APPLICATION_JSON).content("{}"));
        expectForbidden(patch("/api/v1/books/{id}", bookId).with(readerAuth())
                .contentType(MediaType.APPLICATION_JSON).content("{}"));
        expectForbidden(delete("/api/v1/books/{id}", bookId).with(readerAuth()));
    }

    @Test
    void userIsDeniedEveryAdministrativeAuthorOperation() throws Exception {
        expectForbidden(post("/api/v1/authors").with(readerAuth())
                .contentType(MediaType.APPLICATION_JSON).content("{}"));
        expectForbidden(put("/api/v1/authors/{id}", authorId).with(readerAuth())
                .contentType(MediaType.APPLICATION_JSON).content("{}"));
        expectForbidden(delete("/api/v1/authors/{id}", authorId).with(readerAuth()));
        expectForbidden(post("/api/v1/authors/{id}/books", authorId).with(readerAuth())
                .contentType(MediaType.APPLICATION_JSON).content("{}"));
    }

    @Test
    void adminCanPerformAdministrativeBookAndAuthorOperations() throws Exception {
        MvcResult authorCreated = mockMvc.perform(post("/api/v1/authors").with(adminAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Admin test author\",\"country\":\"Test\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long createdAuthorId = responseId(authorCreated);

        mockMvc.perform(put("/api/v1/authors/{id}", createdAuthorId).with(adminAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Updated admin author\",\"country\":\"Test\"}"))
                .andExpect(status().isOk());

        String createBookBody = bookJson(validIsbn(), "Admin test book");
        MvcResult bookCreated = mockMvc.perform(post("/api/v1/books").with(adminAuth())
                        .contentType(MediaType.APPLICATION_JSON).content(createBookBody))
                .andExpect(status().isCreated())
                .andReturn();
        Long createdBookId = responseId(bookCreated);

        mockMvc.perform(put("/api/v1/books/{id}", createdBookId).with(adminAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookJson(validIsbn(), "Updated admin book")))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/v1/books/{id}", createdBookId).with(adminAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"availableCopies\":7}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableCopies").value(7));

        mockMvc.perform(post("/api/v1/authors/{id}/books", createdAuthorId).with(adminAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookJson(validIsbn(), "Nested admin book")))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/v1/books/{id}", createdBookId).with(adminAuth()))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/v1/authors/{id}", createdAuthorId).with(adminAuth()))
                .andExpect(status().isNoContent());
    }

    @Test
    void databaseUserDetailsLoadRolesAndBcryptVerifiesStoredHash() {
        var details = userDetailsService.loadUserByUsername(readerUsername);
        UserEntity stored = userRepository.findByUsername(readerUsername).orElseThrow();

        assertEquals(readerUsername, details.getUsername());
        assertTrue(details.getAuthorities().contains(
                new SimpleGrantedAuthority("ROLE_USER")));
        assertNotEquals(readerPassword, stored.getPasswordHash());
        assertTrue(passwordEncoder.matches(readerPassword, stored.getPasswordHash()));
        assertTrue(passwordEncoder.matches(readerPassword, details.getPassword()));
    }

    @Test
    void methodLevelAuthorizationRejectsUserEvenOutsideUrlFilterRules() {
        var authentication = new UsernamePasswordAuthenticationToken(
                readerUsername, "not-used", java.util.List.of(new SimpleGrantedAuthority("ROLE_USER")));
        SecurityContextHolder.getContext().setAuthentication(authentication);

        assertThrows(AccessDeniedException.class, () -> bookController.deleteBook(bookId));
    }

    private void createUser(String username, String rawPassword, String roleName) {
        RoleEntity role = roleRepository.findByName(roleName).orElseThrow();
        UserEntity user = new UserEntity(username, passwordEncoder.encode(rawPassword), true);
        user.addRole(role);
        userRepository.saveAndFlush(user);
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor readerAuth() {
        return httpBasic(readerUsername, readerPassword);
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor adminAuth() {
        return httpBasic(adminUsername, adminPassword);
    }

    private void expectForbidden(MockHttpServletRequestBuilder request) throws Exception {
        mockMvc.perform(request)
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.type").value("https://api.books.example.com/errors/forbidden"))
                .andExpect(jsonPath("$.title").value("Forbidden"))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.detail").exists())
                .andExpect(jsonPath("$.timestamp").exists());
    }

    private Long responseId(MvcResult result) throws Exception {
        return new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(result.getResponse().getContentAsString())
                .get("id").asLong();
    }

    private String bookJson(String isbn, String title) {
        return """
                {
                  "isbn": "%s",
                  "title": "%s",
                  "author": "Security test author",
                  "category": "Test",
                  "availableCopies": 4
                }
                """.formatted(isbn, title);
    }

    private String validIsbn() {
        String base = "978" + "%09d".formatted(ThreadLocalRandom.current().nextInt(1_000_000_000));
        int weightedSum = 0;
        for (int index = 0; index < base.length(); index++) {
            weightedSum += Character.digit(base.charAt(index), 10) * (index % 2 == 0 ? 1 : 3);
        }
        return base + ((10 - weightedSum % 10) % 10);
    }
}
