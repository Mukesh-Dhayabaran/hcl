package org.example;

import java.math.BigDecimal;
import java.util.Objects;

public record PriceQuote(String supplierName, BigDecimal price, boolean fallback, String message) {
    public PriceQuote {
        Objects.requireNonNull(supplierName, "supplierName");
        Objects.requireNonNull(price, "price");
        Objects.requireNonNull(message, "message");
        if (price.signum() < 0) {
            throw new IllegalArgumentException("Price cannot be negative");
        }
    }
}
