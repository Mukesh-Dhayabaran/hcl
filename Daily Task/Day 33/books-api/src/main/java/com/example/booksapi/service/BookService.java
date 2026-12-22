package com.example.booksapi.service;

import com.example.booksapi.entity.AuthorEntity;
import com.example.booksapi.entity.BookEntity;
import com.example.booksapi.exception.AuthorNotFoundException;
import com.example.booksapi.exception.BookNotFoundException;
import com.example.booksapi.exception.InsufficientCopiesException;
import com.example.booksapi.model.Author;
import com.example.booksapi.model.Book;
import com.example.booksapi.model.BookPageResponse;
import com.example.booksapi.model.BookPatchRequest;
import com.example.booksapi.model.BookRequest;
import com.example.booksapi.repository.AuthorRepository;
import com.example.booksapi.repository.BookRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class BookService {

    private final BookRepository bookRepository;
    private final AuthorRepository authorRepository;

    public BookService(BookRepository bookRepository, AuthorRepository authorRepository) {
        this.bookRepository = bookRepository;
        this.authorRepository = authorRepository;
    }

    public List<Author> getAllAuthors() {
        return authorRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(this::toAuthorDto)
                .toList();
    }

    public Author getAuthorById(Long authorId) {
        AuthorEntity entity = authorRepository.findById(authorId)
                .orElseThrow(() -> new AuthorNotFoundException(authorId));
        return toAuthorDto(entity);
    }

    public List<Book> getBooksByAuthorId(Long authorId) {
        if (!authorRepository.existsById(authorId)) {
            throw new AuthorNotFoundException(authorId);
        }
        return bookRepository.findByAuthorEntityIdOrderByIdAsc(authorId)
                .stream()
                .map(this::toBookDto)
                .toList();
    }

    @Transactional
    public Book createBookForAuthor(Long authorId, BookRequest request) {
        AuthorEntity authorEntity = authorRepository.findById(authorId)
                .orElseThrow(() -> new AuthorNotFoundException(authorId));

        String normalizedIsbn = request.isbn().trim();
        if (bookRepository.existsByIsbn(normalizedIsbn)) {
            throw new IllegalArgumentException("Book with ISBN '" + normalizedIsbn + "' already exists");
        }

        BookEntity entity = new BookEntity(
                authorEntity,
                normalizedIsbn,
                request.title().trim(),
                authorEntity.getName(),
                request.category().trim(),
                request.availableCopies()
        );
        return toBookDto(bookRepository.save(entity));
    }

    public BookPageResponse searchBooks(
            String title,
            String author,
            String category,
            Boolean available,
            int page,
            int size,
            String sortBy,
            String direction
    ) {
        String cleanTitle = (title == null || title.isBlank()) ? null : title.trim();
        String cleanAuthor = (author == null || author.isBlank()) ? null : author.trim();
        String cleanCategory = (category == null || category.isBlank()) ? null : category.trim();

        String property = switch (sortBy) {
            case "id", "title", "author", "category" -> sortBy;
            case "availableCopies" -> "availableCopies";
            default -> throw new IllegalArgumentException("Unsupported sortBy field: " + sortBy);
        };
        Sort.Direction sortDirection = Sort.Direction.fromString(direction);
        Sort sort = Sort.by(sortDirection, property);
        if (!"id".equals(property)) {
            sort = sort.and(Sort.by(Sort.Direction.ASC, "id"));
        }
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<BookEntity> results = bookRepository.searchBooksWithAuthor(
                cleanTitle, cleanAuthor, cleanCategory, available, pageable);
        return new BookPageResponse(
                results.getContent().stream().map(this::toBookDto).toList(),
                results.getNumber(),
                results.getSize(),
                results.getTotalElements(),
                results.getTotalPages(),
                results.isFirst(),
                results.isLast()
        );
    }

    public Book getById(Long id) {
        BookEntity entity = bookRepository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
        return toBookDto(entity);
    }

    @Transactional
    public Book create(BookRequest request) {
        AuthorEntity authorEntity = null;
        if (request.authorId() != null) {
            authorEntity = authorRepository.findById(request.authorId())
                    .orElseThrow(() -> new AuthorNotFoundException(request.authorId()));
        }

        String normalizedIsbn = request.isbn().trim();
        if (bookRepository.existsByIsbn(normalizedIsbn)) {
            throw new IllegalArgumentException("Book with ISBN '" + normalizedIsbn + "' already exists");
        }

        BookEntity entity = new BookEntity(
                authorEntity,
                normalizedIsbn,
                request.title().trim(),
                request.author().trim(),
                request.category().trim(),
                request.availableCopies()
        );
        return toBookDto(bookRepository.save(entity));
    }

    @Transactional
    public Book update(Long id, BookRequest request) {
        BookEntity existing = bookRepository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));

        if (request.authorId() != null) {
            AuthorEntity authorEntity = authorRepository.findById(request.authorId())
                    .orElseThrow(() -> new AuthorNotFoundException(request.authorId()));
            existing.setAuthorEntity(authorEntity);
        }

        String normalizedIsbn = request.isbn().trim();
        if (bookRepository.existsByIsbnAndIdNot(normalizedIsbn, id)) {
            throw new IllegalArgumentException("Book with ISBN '" + normalizedIsbn + "' already exists");
        }

        existing.setIsbn(normalizedIsbn);
        existing.setTitle(request.title().trim());
        existing.setAuthor(request.author().trim());
        existing.setCategory(request.category().trim());
        existing.setAvailableCopies(request.availableCopies());

        return toBookDto(bookRepository.save(existing));
    }

    @Transactional
    public Book patch(Long id, BookPatchRequest patchRequest) {
        BookEntity existing = bookRepository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));

        if (patchRequest.authorId() != null) {
            AuthorEntity authorEntity = authorRepository.findById(patchRequest.authorId())
                    .orElseThrow(() -> new AuthorNotFoundException(patchRequest.authorId()));
            existing.setAuthorEntity(authorEntity);
        }
        if (patchRequest.isbn() != null && !patchRequest.isbn().isBlank()) {
            String normalizedIsbn = patchRequest.isbn().trim();
            if (bookRepository.existsByIsbnAndIdNot(normalizedIsbn, id)) {
                throw new IllegalArgumentException("Book with ISBN '" + normalizedIsbn + "' already exists");
            }
            existing.setIsbn(normalizedIsbn);
        }
        if (patchRequest.title() != null && !patchRequest.title().isBlank()) {
            existing.setTitle(patchRequest.title().trim());
        }
        if (patchRequest.author() != null && !patchRequest.author().isBlank()) {
            existing.setAuthor(patchRequest.author().trim());
        }
        if (patchRequest.category() != null && !patchRequest.category().isBlank()) {
            existing.setCategory(patchRequest.category().trim());
        }
        if (patchRequest.availableCopies() != null) {
            existing.setAvailableCopies(patchRequest.availableCopies());
        }

        return toBookDto(bookRepository.save(existing));
    }

    @Transactional
    public Book borrow(Long id, int quantity) {
        BookEntity book = bookRepository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
        if (book.getAvailableCopies() < quantity) {
            throw new InsufficientCopiesException(id, quantity, book.getAvailableCopies());
        }
        book.setAvailableCopies(book.getAvailableCopies() - quantity);
        return toBookDto(book);
    }

    @Transactional
    public void delete(Long id) {
        if (!bookRepository.existsById(id)) {
            throw new BookNotFoundException(id);
        }
        bookRepository.deleteById(id);
    }

    private Book toBookDto(BookEntity entity) {
        Long authorId = entity.getAuthorEntity() != null ? entity.getAuthorEntity().getId() : null;
        return new Book(
                entity.getId(),
                authorId,
                entity.getIsbn(),
                entity.getTitle(),
                entity.getAuthor(),
                entity.getCategory(),
                entity.getAvailableCopies()
        );
    }

    private Author toAuthorDto(AuthorEntity entity) {
        return new Author(
                entity.getId(),
                entity.getName(),
                entity.getCountry()
        );
    }
}