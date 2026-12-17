package com.example.booksapi.repository;

import com.example.booksapi.entity.BookEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BookRepository extends JpaRepository<BookEntity, Long> {

    // Derived query methods
    List<BookEntity> findByAuthorContainingIgnoreCase(String author);

    List<BookEntity> findByTitleContainingIgnoreCase(String title);

    List<BookEntity> findByAuthorEntityIdOrderByIdAsc(Long authorId);

    boolean existsByIsbn(String isbn);

    boolean existsByIsbnAndIdNot(String isbn, Long id);

    // Custom JPQL @Query supporting optional multi-criteria filtering in MySQL
    @Query("""
            SELECT b FROM BookEntity b
            WHERE (:title IS NULL OR LOWER(b.title) LIKE LOWER(CONCAT('%', :title, '%')))
              AND (:author IS NULL OR LOWER(b.author) LIKE LOWER(CONCAT('%', :author, '%')))
              AND (:category IS NULL OR LOWER(b.category) = LOWER(:category))
              AND (:available IS NULL OR (:available = true AND b.availableCopies > 0) OR (:available = false AND b.availableCopies = 0))
            ORDER BY b.id ASC
            """)
    List<BookEntity> searchBooks(
            @Param("title") String title,
            @Param("author") String author,
            @Param("category") String category,
            @Param("available") Boolean available
    );
}