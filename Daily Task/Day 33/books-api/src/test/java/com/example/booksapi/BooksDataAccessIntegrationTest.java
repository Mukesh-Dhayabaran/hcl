package com.example.booksapi;

import com.example.booksapi.entity.AuthorEntity;
import com.example.booksapi.entity.BookEntity;
import com.example.booksapi.exception.InsufficientCopiesException;
import com.example.booksapi.model.BookPageResponse;
import com.example.booksapi.repository.AuthorRepository;
import com.example.booksapi.repository.BookRepository;
import com.example.booksapi.service.BookService;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.ArrayList;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@TestPropertySource(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
class BooksDataAccessIntegrationTest {

    @Autowired
    private BookService bookService;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private AuthorRepository authorRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private jakarta.persistence.EntityManagerFactory entityManagerFactory;

    private TransactionTemplate transactions;
    private Long authorId;
    private List<Long> bookIds;
    private List<Long> authorIds;
    private String marker;

    @BeforeEach
    void createFixtures() {
        transactions = new TransactionTemplate(transactionManager);
        marker = UUID.randomUUID().toString();
        authorIds = new ArrayList<>();
        Fixture fixture = transactions.execute(status -> {
            AuthorEntity author = authorRepository.save(new AuthorEntity("Author " + marker, "Test"));
            List<BookEntity> books = List.of(
                    newBook(author, "A", 4),
                    newBook(author, "B", 4),
                    newBook(author, "C", 2)
            );
            List<Long> ids = books.stream().map(bookRepository::saveAndFlush).map(BookEntity::getId).toList();
            return new Fixture(author.getId(), ids);
        });
        authorId = fixture.authorId();
        bookIds = fixture.bookIds();
        authorIds.add(authorId);
    }

    @AfterEach
    void removeFixtures() {
        if (bookIds == null || authorIds == null) {
            return;
        }
        transactions.executeWithoutResult(status -> {
            bookRepository.deleteAllById(bookIds);
            authorRepository.deleteAllById(authorIds);
        });
    }

    @Test
    void borrowDecreasesAvailableCopies() {
        var result = bookService.borrow(bookIds.get(0), 2);

        assertEquals(2, result.availableCopies());
        assertEquals(2, availableCopies(bookIds.get(0)));
    }

    @Test
    void insufficientCopiesDoNotChangeStock() {
        int before = availableCopies(bookIds.get(0));

        assertThrows(InsufficientCopiesException.class, () -> bookService.borrow(bookIds.get(0), before + 1));

        assertEquals(before, availableCopies(bookIds.get(0)));
    }

    @Test
    void enclosingTransactionCanRollBackSuccessfulBorrow() {
        int before = availableCopies(bookIds.get(0));

        assertThrows(DeliberateRollback.class, () -> transactions.execute(status -> {
            bookService.borrow(bookIds.get(0), 1);
            throw new DeliberateRollback();
        }));

        assertEquals(before, availableCopies(bookIds.get(0)));
    }

    @Test
    void staleDetachedBookCannotOverwriteCommittedUpdate() {
        BookEntity stale = transactions.execute(status -> {
            BookEntity entity = bookRepository.findById(bookIds.get(0)).orElseThrow();
            entityManager.detach(entity);
            return entity;
        });

        transactions.executeWithoutResult(status -> {
            BookEntity current = bookRepository.findById(bookIds.get(0)).orElseThrow();
            current.setAvailableCopies(current.getAvailableCopies() + 1);
            bookRepository.saveAndFlush(current);
        });

        stale.setTitle(stale.getTitle() + " stale");
        assertThrows(OptimisticLockingFailureException.class, () -> transactions.executeWithoutResult(status ->
                bookRepository.saveAndFlush(stale)));
    }

    @Test
    void paginationSortingAndFiltersReturnExpectedMetadataAndBooks() {
        BookPageResponse firstPage = bookService.searchBooks(
                marker, "Author " + marker, marker, true, 0, 2, "title", "ASC");
        BookPageResponse lastPage = bookService.searchBooks(
                marker, null, marker, null, 1, 2, "availableCopies", "DESC");

        assertEquals(3, firstPage.totalElements());
        assertEquals(2, firstPage.size());
        assertEquals(0, firstPage.page());
        assertEquals(2, firstPage.totalPages());
        assertTrue(firstPage.first());
        assertFalse(firstPage.last());
        assertTrue(firstPage.content().get(0).title().endsWith("Book A"));
        assertTrue(firstPage.content().get(1).title().endsWith("Book B"));
        assertEquals(1, lastPage.content().size());
        assertEquals(1, lastPage.page());
        assertTrue(lastPage.last());
        assertEquals(2, lastPage.content().get(0).availableCopies());
    }

    @Test
    void paginatedFetchJoinUsesOnlyContentAndCountQueries() {
        SessionFactory sessionFactory = entityManagerFactory.unwrap(SessionFactory.class);
        Statistics statistics = sessionFactory.getStatistics();
        statistics.clear();

        BookPageResponse response = bookService.searchBooks(marker, null, null, null, 0, 1, "title", "ASC");

        assertEquals(1, response.content().size());
        assertEquals(3, response.totalElements());
        assertEquals(2, statistics.getPrepareStatementCount());
    }

    @Test
    void authorAndBookRelationshipRemainsBidirectionalWhenAuthorChanges() {
        Long replacementAuthorId = transactions.execute(status ->
                authorRepository.save(new AuthorEntity("Replacement " + marker, "Test")).getId());
        authorIds.add(replacementAuthorId);
        BookEntity original = transactions.execute(status -> bookRepository.findById(bookIds.get(0)).orElseThrow());
        assertTrue(Boolean.TRUE.equals(transactions.execute(status ->
                authorRepository.findById(authorId).orElseThrow().getBooks().stream()
                        .anyMatch(book -> book.getId().equals(bookIds.get(0))))));

        transactions.executeWithoutResult(status -> {
            BookEntity book = bookRepository.findById(bookIds.get(0)).orElseThrow();
            AuthorEntity replacement = authorRepository.findById(replacementAuthorId).orElseThrow();
            book.setAuthorEntity(replacement);
        });

        assertFalse(Boolean.TRUE.equals(transactions.execute(status ->
                authorRepository.findById(authorId).orElseThrow().getBooks().stream()
                        .anyMatch(book -> book.getId().equals(original.getId())))));
        assertTrue(Boolean.TRUE.equals(transactions.execute(status ->
                authorRepository.findById(replacementAuthorId).orElseThrow().getBooks().stream()
                        .anyMatch(book -> book.getId().equals(original.getId())))));
    }

    private int availableCopies(Long id) {
        return transactions.execute(status -> bookRepository.findById(id).orElseThrow().getAvailableCopies());
    }

    private BookEntity newBook(AuthorEntity author, String suffix, int copies) {
        String isbn = "978" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        return new BookEntity(author, isbn, marker + " Book " + suffix, "Author " + marker,
                marker, copies);
    }

    private record Fixture(Long authorId, List<Long> bookIds) {
    }

    private static class DeliberateRollback extends RuntimeException {
    }
}
