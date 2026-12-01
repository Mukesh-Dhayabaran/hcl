package org.example;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class PriceAggregator {
    private final List<PriceSupplier> suppliers;

    public PriceAggregator(List<? extends PriceSupplier> suppliers) {
        this.suppliers = List.copyOf(suppliers);
        if (this.suppliers.size() != 3) {
            throw new IllegalArgumentException("Exactly three suppliers are required");
        }
    }

    public AggregationResult aggregateSequential() {
        List<PriceQuote> quotes = new ArrayList<>(suppliers.size());
        for (PriceSupplier supplier : suppliers) {
            quotes.add(supplier.fetchPrice());
        }
        return new AggregationResult(quotes);
    }

    public AggregationResult aggregateWithExecutor() {
        try (ExecutorService executor = Executors.newFixedThreadPool(suppliers.size())) {
            List<Future<PriceQuote>> futures = new ArrayList<>(suppliers.size());
            for (PriceSupplier supplier : suppliers) {
                Callable<PriceQuote> task = supplier::fetchPrice;
                futures.add(executor.submit(task));
            }

            List<PriceQuote> quotes = new ArrayList<>(suppliers.size());
            for (Future<PriceQuote> future : futures) {
                try {
                    quotes.add(future.get());
                } catch (InterruptedException exception) {
                    futures.forEach(pending -> pending.cancel(true));
                    Thread.currentThread().interrupt();
                    throw new AggregationException("Waiting for supplier prices was interrupted", exception);
                } catch (ExecutionException exception) {
                    futures.forEach(pending -> pending.cancel(true));
                    throw aggregationFailure(exception.getCause());
                }
            }
            return new AggregationResult(quotes);
        }
    }

    public AggregationResult aggregateWithCompletableFuture() {
        try (ExecutorService executor = Executors.newFixedThreadPool(suppliers.size())) {
            List<CompletableFuture<PriceQuote>> futures = suppliers.stream()
                    .map(supplier -> CompletableFuture
                            .supplyAsync(supplier::fetchPrice, executor)
                            .exceptionally(exception -> fallbackQuote(supplier, exception)))
                    .toList();

            CompletableFuture<List<PriceQuote>> firstPair =
                    futures.get(0).thenCombine(futures.get(1), List::of);
            CompletableFuture<List<PriceQuote>> allQuotes =
                    firstPair.thenCombine(futures.get(2), (pair, third) -> {
                        List<PriceQuote> quotes = new ArrayList<>(pair);
                        quotes.add(third);
                        return List.copyOf(quotes);
                    });

            return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new))
                    .thenApply(ignored -> new AggregationResult(allQuotes.join()))
                    .join();
        }
    }

    private static PriceQuote fallbackQuote(PriceSupplier supplier, Throwable exception) {
        Throwable cause = exception;
        while ((cause instanceof java.util.concurrent.CompletionException
                || cause instanceof ExecutionException) && cause.getCause() != null) {
            cause = cause.getCause();
        }
        String reason = cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
        return new PriceQuote(
                supplier.name(),
                BigDecimal.ZERO,
                true,
                "Supplier failed; using $0.00 fallback. Cause: " + reason);
    }

    private static AggregationException aggregationFailure(Throwable cause) {
        String reason = cause == null || cause.getMessage() == null
                ? "Unknown supplier failure"
                : cause.getMessage();
        return new AggregationException("Could not retrieve all supplier prices: " + reason, cause);
    }
}
