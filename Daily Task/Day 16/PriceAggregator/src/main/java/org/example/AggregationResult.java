package org.example;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

public record AggregationResult(List<PriceQuote> quotes) {
    public AggregationResult {
        quotes = List.copyOf(quotes);
        if (quotes.isEmpty()) {
            throw new IllegalArgumentException("At least one price quote is required");
        }
        quotes.forEach(quote -> Objects.requireNonNull(quote, "quote"));
    }

    public BigDecimal total() {
        return quotes.stream()
                .map(PriceQuote::price)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
