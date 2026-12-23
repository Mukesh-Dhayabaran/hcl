package com.example.booksapi.model;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookRequestValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidatorFactory() {
        validatorFactory.close();
    }

    @Test
    void validCompleteRequestHasNoViolations() {
        assertTrue(validator.validate(validRequest()).isEmpty());
    }

    @Test
    void rejectsBlankIsbn() {
        assertViolation(new BookRequest(1L, " ", "Dune", "Frank Herbert", "Sci-Fi", 4), "isbn");
    }

    @Test
    void rejectsInvalidIsbnChecksum() {
        assertViolation(new BookRequest(1L, "0132350884", "Dune", "Frank Herbert", "Sci-Fi", 4), "isbn");
    }

    @Test
    void rejectsBlankTitle() {
        assertViolation(new BookRequest(1L, "9780132350884", " ", "Frank Herbert", "Sci-Fi", 4), "title");
    }

    @Test
    void rejectsBlankAuthor() {
        assertViolation(new BookRequest(1L, "9780132350884", "Dune", " ", "Sci-Fi", 4), "author");
    }

    @Test
    void rejectsBlankCategory() {
        assertViolation(new BookRequest(1L, "9780132350884", "Dune", "Frank Herbert", " ", 4), "category");
    }

    @Test
    void rejectsNullAvailableCopies() {
        assertViolation(new BookRequest(1L, "9780132350884", "Dune", "Frank Herbert", "Sci-Fi", null),
                "availableCopies");
    }

    @Test
    void rejectsNegativeAvailableCopies() {
        assertViolation(new BookRequest(1L, "9780132350884", "Dune", "Frank Herbert", "Sci-Fi", -1),
                "availableCopies");
    }

    @Test
    void rejectsAvailableCopiesAboveLimit() {
        assertViolation(new BookRequest(1L, "9780132350884", "Dune", "Frank Herbert", "Sci-Fi", 1001),
                "availableCopies");
    }

    @Test
    void rejectsNonPositiveAuthorIdWhenSupplied() {
        assertViolation(new BookRequest(0L, "9780132350884", "Dune", "Frank Herbert", "Sci-Fi", 4), "authorId");
    }

    @Test
    void acceptsNullOptionalAuthorId() {
        assertTrue(validator.validate(new BookRequest(null, "0132350882", "Dune", "Frank Herbert", "Sci-Fi", 4))
                .isEmpty());
    }

    private static BookRequest validRequest() {
        return new BookRequest(1L, "9780132350884", "Dune", "Frank Herbert", "Sci-Fi", 4);
    }

    private static void assertViolation(BookRequest request, String property) {
        assertFalse(validator.validate(request).stream()
                .noneMatch(violation -> violation.getPropertyPath().toString().equals(property)));
    }
}
