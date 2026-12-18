package com.iams.domain.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AssetStatusTest {

    @Test
    void acceptsAndNormalizesAllSupportedStatuses() {
        assertEquals("AVAILABLE", asset("available").getStatus());
        assertEquals("ASSIGNED", asset("aSsIgNeD").getStatus());
        assertEquals("MAINTENANCE", asset("maintenance").getStatus());
        assertEquals("DISPOSED", asset("disposed").getStatus());
    }

    @Test
    void normalizesStatusUsingLocaleRoot() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertEquals("AVAILABLE", asset("available").getStatus());
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    void constructorAndSetterRejectNullAndUnsupportedStatuses() {
        for (String invalid : List.of("UNKNOWN", "AVAILABLE ", " ")) {
            assertThrows(IllegalArgumentException.class, () -> asset(invalid));
            Asset asset = asset("AVAILABLE");
            assertThrows(
                    IllegalArgumentException.class,
                    () -> asset.setStatus(invalid)
            );
            assertEquals("AVAILABLE", asset.getStatus());
        }

        assertThrows(IllegalArgumentException.class, () -> asset(null));
        Asset asset = asset("AVAILABLE");
        assertThrows(
                IllegalArgumentException.class,
                () -> asset.setStatus(null)
        );
        assertEquals("AVAILABLE", asset.getStatus());
    }

    private static Asset asset(String status) {
        return new Asset("AST-001", "Laptop", "Laptop", status);
    }
}
