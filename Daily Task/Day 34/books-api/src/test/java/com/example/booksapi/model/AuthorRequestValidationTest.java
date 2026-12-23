package com.example.booksapi.model;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthorRequestValidationTest {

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
    void acceptsValidAuthorRequest() {
        assertTrue(validator.validate(new AuthorRequest("Ursula K. Le Guin", "USA")).isEmpty());
    }

    @Test
    void rejectsBlankNameAndCountry() {
        var violations = validator.validate(new AuthorRequest(" ", ""));

        assertTrue(violations.stream().anyMatch(violation -> violation.getPropertyPath().toString().equals("name")));
        assertTrue(violations.stream().anyMatch(violation -> violation.getPropertyPath().toString().equals("country")));
    }

    @Test
    void rejectsNameAndCountryAboveTheirMaximumLengths() {
        assertViolation(new AuthorRequest("a".repeat(101), "USA"), "name");
        assertViolation(new AuthorRequest("Author", "a".repeat(81)), "country");
    }

    private static void assertViolation(AuthorRequest request, String property) {
        assertFalse(validator.validate(request).stream()
                .noneMatch(violation -> violation.getPropertyPath().toString().equals(property)));
    }
}
