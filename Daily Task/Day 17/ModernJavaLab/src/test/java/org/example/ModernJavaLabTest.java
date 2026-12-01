package org.example;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModernJavaLabTest {
    @Test
    void constructsValidShapes() {
        assertEquals(2, new Circle(2).radius());
        assertEquals(3, new Rectangle(3, 4).width());
        assertEquals(5, new Triangle(3, 4, 5).sideC());
    }

    @Test
    void rejectsInvalidShapeDimensions() {
        double[] invalidDimensions = {
                0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY
        };
        for (var dimension : invalidDimensions) {
            assertThrows(IllegalArgumentException.class, () -> new Circle(dimension));
            assertThrows(IllegalArgumentException.class, () -> new Rectangle(dimension, 2));
            assertThrows(IllegalArgumentException.class, () -> new Rectangle(2, dimension));
            assertThrows(IllegalArgumentException.class, () -> new Triangle(dimension, 4, 5));
            assertThrows(IllegalArgumentException.class, () -> new Triangle(3, dimension, 5));
            assertThrows(IllegalArgumentException.class, () -> new Triangle(3, 4, dimension));
        }
        assertThrows(IllegalArgumentException.class, () -> new Triangle(1, 2, 3));
        assertThrows(IllegalArgumentException.class, () -> new Triangle(1, 2, 4));
    }

    @Test
    void calculatesAreasForEveryPermittedShape() {
        assertEquals(Math.PI * 4, ModernJavaLab.area(new Circle(2)), 1e-10);
        assertEquals(12, ModernJavaLab.area(new Rectangle(3, 4)), 1e-10);
        assertEquals(6, ModernJavaLab.area(new Triangle(3, 4, 5)), 1e-10);
    }

    @Test
    void collectionFactoriesRejectModification() {
        assertThrows(UnsupportedOperationException.class, () -> List.of("one").add("two"));
        assertThrows(UnsupportedOperationException.class, () -> Set.of("one").add("two"));
        assertThrows(UnsupportedOperationException.class, () -> Map.of("one", 1).put("two", 2));
    }

    @Test
    void detectsBlankInputAndStripsUserInput() {
        assertTrue(ModernJavaLab.isBlankInput(" \t\n"));
        assertFalse(ModernJavaLab.isBlankInput(" Java "));
        assertEquals("Jordan Lee", ModernJavaLab.cleanInput("  Jordan Lee \t"));
    }

    @Test
    void invoiceEmailIncludesExpectedDetails() {
        var email = ModernJavaLab.createInvoiceEmail(
                "Jordan Lee", "INV-42", new BigDecimal("249.95"), LocalDate.of(2026, 12, 15));

        assertTrue(email.contains("Jordan Lee"));
        assertTrue(email.contains("INV-42"));
        assertTrue(email.contains("$249.95"));
        assertTrue(email.contains("2026-12-15"));
        assertTrue(email.contains("Kind regards"));
    }
}
