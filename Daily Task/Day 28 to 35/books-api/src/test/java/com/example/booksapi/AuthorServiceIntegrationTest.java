package com.example.booksapi;

import com.example.booksapi.entity.AuthorEntity;
import com.example.booksapi.entity.BookEntity;
import com.example.booksapi.exception.AuthorNotFoundException;
import com.example.booksapi.model.AuthorRequest;
import com.example.booksapi.repository.AuthorRepository;
import com.example.booksapi.repository.BookRepository;
import com.example.booksapi.service.AuthorService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@TestPropertySource(properties = "spring.jpa.hibernate.ddl-auto=validate")
class AuthorServiceIntegrationTest {

    @Autowired
    private AuthorService authorService;

    @Autowired
    private AuthorRepository authorRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private Long authorId;
    private Long bookId;

    @AfterEach
    void removeFixtures() {
        if (authorId == null && bookId == null) {
            return;
        }
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            if (bookId != null) {
                bookRepository.deleteById(bookId);
            }
            if (authorId != null && authorRepository.existsById(authorId)) {
                authorRepository.deleteById(authorId);
            }
        });
    }

    @Test
    void createRetrieveAndUpdateAuthorPersistsTrimmedFields() {
        var created = authorService.create(new AuthorRequest("  Ursula K. Le Guin  ", " USA "));
        authorId = created.id();

        assertEquals("Ursula K. Le Guin", created.name());
        assertEquals("USA", created.country());
        assertEquals(created, authorService.getAuthorById(authorId));

        var updated = authorService.update(authorId, new AuthorRequest("  Ursula Le Guin ", " United States "));
        assertEquals("Ursula Le Guin", updated.name());
        assertEquals("United States", updated.country());
    }

    @Test
    void deleteAuthorPreservesBooksAndSetsTheirAuthorToNull() {
        AuthorEntity author = authorRepository.saveAndFlush(new AuthorEntity("Test Author", "Test"));
        authorId = author.getId();
        BookEntity book = bookRepository.saveAndFlush(new BookEntity(author,
                "978" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 10),
                "Retained Book", "Test Author", "Test", 1));
        bookId = book.getId();

        authorService.delete(authorId);

        BookEntity retained = bookRepository.findById(bookId).orElseThrow();
        assertNull(retained.getAuthorEntity());
        assertEquals("Retained Book", retained.getTitle());
        assertThrows(AuthorNotFoundException.class, () -> authorService.getAuthorById(authorId));
    }

    @Test
    void updateAndDeleteMissingAuthorsReturnNotFound() {
        assertThrows(AuthorNotFoundException.class,
                () -> authorService.update(Long.MAX_VALUE, new AuthorRequest("Missing", "Nowhere")));
        assertThrows(AuthorNotFoundException.class, () -> authorService.delete(Long.MAX_VALUE));
    }
}
