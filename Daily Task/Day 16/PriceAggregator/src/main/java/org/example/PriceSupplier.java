package org.example;

public interface PriceSupplier {
    String name();

    PriceQuote fetchPrice();
}
