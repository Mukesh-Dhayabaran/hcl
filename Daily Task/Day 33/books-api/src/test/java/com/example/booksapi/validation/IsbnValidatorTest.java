package com.example.booksapi.validation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IsbnValidatorTest {

    private final IsbnValidator validator = new IsbnValidator();

    @Test
    void acceptsValidIsbn10() {
        assertTrue(validator.isValid("0132350882", null));
    }

    @Test
    void acceptsValidIsbn10WithXCheckDigit() {
        assertTrue(validator.isValid("080442957X", null));
    }

    @Test
    void acceptsValidIsbn13() {
        assertTrue(validator.isValid("9780132350884", null));
    }

    @Test
    void acceptsValidIsbn13WithHyphens() {
        assertTrue(validator.isValid("978-0132350884", null));
    }

    @Test
    void rejectsInvalidChecksum() {
        assertFalse(validator.isValid("0132350884", null));
    }

    @Test
    void rejectsInvalidLength() {
        assertFalse(validator.isValid("013235088", null));
    }

    @Test
    void rejectsInvalidCharacters() {
        assertFalse(validator.isValid("97801323508A4", null));
    }

    @Test
    void rejectsNonAsciiDigits() {
        assertFalse(validator.isValid("978\u0B66132350884", null));
    }

    @Test
    void acceptsNullForSeparateRequiredFieldValidation() {
        assertTrue(validator.isValid(null, null));
    }

    @Test
    void acceptsBlankForSeparateRequiredFieldValidation() {
        assertTrue(validator.isValid("", null));
        assertTrue(validator.isValid("   ", null));
    }
}
