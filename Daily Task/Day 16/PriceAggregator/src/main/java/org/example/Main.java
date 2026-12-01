package org.example;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        PriceAggregator aggregator = new PriceAggregator(SupplierSimulator.createSuppliers(false));

        TimedResult<AggregationResult> sequential =
                Timing.measure(aggregator::aggregateSequential);
        ResultReporter.print("Sequential", sequential);

        System.out.println();
        System.out.println("Future.get() blocks the calling thread until each submitted result is available.");
        TimedResult<AggregationResult> executor =
                Timing.measure(aggregator::aggregateWithExecutor);
        ResultReporter.print("ExecutorService + Callable + Future", executor);

        TimedResult<AggregationResult> completableFuture =
                Timing.measure(aggregator::aggregateWithCompletableFuture);
        ResultReporter.print("CompletableFuture", completableFuture);
        System.out.println("These timings compare this run on this machine; they do not prove a universal performance advantage.");

        System.out.println();
        System.out.println("CompletableFuture failure-handling demonstration:");
        PriceAggregator failingAggregator =
                new PriceAggregator(SupplierSimulator.createSuppliers(true));
        ResultReporter.print("Failure demonstration",
                new TimedResult<>(failingAggregator.aggregateWithCompletableFuture(), 0));
    }
}
