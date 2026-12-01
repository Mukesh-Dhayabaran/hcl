package org.example;

import java.math.RoundingMode;

public final class ResultReporter {
    private ResultReporter() {
    }

    public static void print(String label, TimedResult<AggregationResult> timedResult) {
        System.out.println(label + ":");
        for (PriceQuote quote : timedResult.value().quotes()) {
            String description = quote.supplierName() + ": $" + quote.price().setScale(2, RoundingMode.HALF_UP);
            if (quote.fallback()) {
                description += " (" + quote.message() + ")";
            }
            System.out.println("  " + description);
        }
        System.out.println("  Combined total: $" + timedResult.value().total().setScale(2, RoundingMode.HALF_UP));
        if (timedResult.elapsedNanos() > 0) {
            System.out.printf("  Elapsed: %.3f ms%n", timedResult.elapsedNanos() / 1_000_000.0);
        }
    }
}
