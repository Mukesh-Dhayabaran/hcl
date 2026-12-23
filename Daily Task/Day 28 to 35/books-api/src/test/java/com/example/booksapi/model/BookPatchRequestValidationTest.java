package com.example.booksapi.model;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookPatchRequestValidationTest {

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
    void allNullFieldsHaveNoViolations() {
        assertTrue(validator.validate(new BookPatchRequest(null, null, null, null, null, null)).isEmpty());
    }

    @Test
    void validSuppliedFieldsHaveNoViolations() {
        assertTrue(validator.validate(validRequest()).isEmpty());
    }

    @Test
    void rejectsInvalidIsbnChecksum() {
        assertViolation(new BookPatchRequest(null, "0132350884", null, null, null, null), "isbn");
    }

    @Test
    void rejectsInvalidTitle() {
        assertViolation(new BookPatchRequest(null, null, "A", null, null, null), "title");
    }

    @Test
    void rejectsInvalidAuthor() {
        assertViolation(new BookPatchRequest(null, null, null, "B", null, null), "author");
    }

    @Test
    void rejectsInvalidCategory() {
        assertViolation(new BookPatchRequest(null, null, null, null, "C", null), "category");
    }

    @Test
    void rejectsNonPositiveSuppliedAuthorId() {
        assertViolation(new BookPatchRequest(0L, null, null, null, null, null), "authorId");
    }

    @Test
    void rejectsNegativeAvailableCopies() {
        assertViolation(new BookPatchRequest(null, null, null, null, null, -1), "availableCopies");
    }

    @Test
    void rejectsAvailableCopiesAboveLimit() {
        assertViolation(new BookPatchRequest(null, null, null, null, null, 1001), "availableCopies");
    }

    @Test
    void acceptsNullOptionalFieldsAlongsideSuppliedValues() {
        assertTrue(validator.validate(new BookPatchRequest(null, null, null, "Frank Herbert", null, 0)).isEmpty());
    }

    @Test
    void blankOptionalIsbnIsAcceptedButBlankTitleAuthorAndCategoryAreRejected() {
        assertTrue(validator.validate(new BookPatchRequest(null, " ", null, null, null, null)).isEmpty());

        assertViolation(new BookPatchRequest(null, null, " ", null, null, null), "title");
        assertViolation(new BookPatchRequest(null, null, null, " ", null, null), "author");
        assertViolation(new BookPatchRequest(null, null, null, null, " ", null), "category");
    }

    private static BookPatchRequest validRequest() {
        return new BookPatchRequest(1L, "0132350882", "Dune", "Frank Herbert", "Sci-Fi", 4);
    }

    private static void assertViolation(BookPatchRequest request, String property) {
        assertFalse(validator.validate(request).stream()
                .noneMatch(violation -> violation.getPropertyPath().toString().equals(property)));
    }
}
