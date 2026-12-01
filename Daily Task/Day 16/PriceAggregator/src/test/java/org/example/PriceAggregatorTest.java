package org.example;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

class PriceAggregatorTest {
    private static final BigDecimal EXPECTED_TOTAL = new BigDecimal("61.73");

    @Test
    void simulatedSupplierReturnsConfiguredPrice() {
        PriceQuote quote = supplier("Alpha", "10.25", false).fetchPrice();

        assertEquals("Alpha", quote.supplierName());
        assertEquals(new BigDecimal("10.25"), quote.price());
        assertFalse(quote.fallback());
    }

    @Test
    void simulatedSupplierReportsConfiguredFailure() {
        SupplierException exception = assertThrows(
                SupplierException.class,
                () -> supplier("Unavailable", "10.00", true).fetchPrice());

        assertTrue(exception.getMessage().contains("Unavailable"));
    }

    @Test
    void sequentialAggregationCombinesAllPrices() {
        AggregationResult result = aggregator(false).aggregateSequential();

        assertResult(result);
    }

    @Test
    void executorAggregationCombinesAllPrices() {
        AggregationResult result = aggregator(false).aggregateWithExecutor();

        assertResult(result);
    }

    @Test
    void completableFutureAggregationCombinesAllPrices() {
        AggregationResult result = aggregator(false).aggregateWithCompletableFuture();

        assertResult(result);
    }

    @Test
    void completableFutureUsesVisibleFallbackWhenSupplierFails() {
        AggregationResult result = aggregator(true).aggregateWithCompletableFuture();

        assertEquals(new BigDecimal("40.24"), result.total());
        PriceQuote failedQuote = result.quotes().get(1);
        assertTrue(failedQuote.fallback());
        assertTrue(failedQuote.message().contains("Supplier failed"));
        assertTrue(failedQuote.message().contains("is unavailable"));
    }

    @Test
    void executorAggregationSurfacesSupplierFailure() {
        AggregationException exception = assertThrows(
                AggregationException.class,
                () -> aggregator(true).aggregateWithExecutor());

        assertTrue(exception.getMessage().contains("is unavailable"));
    }

    private static void assertResult(AggregationResult result) {
        assertEquals(3, result.quotes().size());
        assertEquals(EXPECTED_TOTAL, result.total());
        assertTrue(result.quotes().stream().noneMatch(PriceQuote::fallback));
    }

    private static PriceAggregator aggregator(boolean failSecond) {
        return new PriceAggregator(List.of(
                supplier("Alpha", "19.99", false),
                supplier("Beta", "21.49", failSecond),
                supplier("Gamma", "20.25", false)));
    }

    private static SimulatedSupplier supplier(String name, String price, boolean fail) {
        return new SimulatedSupplier(name, new BigDecimal(price), Duration.ZERO, fail);
    }
}
