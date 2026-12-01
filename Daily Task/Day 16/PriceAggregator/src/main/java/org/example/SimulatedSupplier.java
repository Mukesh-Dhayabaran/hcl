package org.example;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

public final class SimulatedSupplier implements PriceSupplier {
    private final String name;
    private final BigDecimal price;
    private final Duration delay;
    private final boolean shouldFail;

    public SimulatedSupplier(String name, BigDecimal price, Duration delay, boolean shouldFail) {
        this.name = Objects.requireNonNull(name, "name");
        this.price = Objects.requireNonNull(price, "price");
        this.delay = Objects.requireNonNull(delay, "delay");
        this.shouldFail = shouldFail;
        if (name.isBlank()) {
            throw new IllegalArgumentException("Supplier name cannot be blank");
        }
        if (price.signum() < 0) {
            throw new IllegalArgumentException("Price cannot be negative");
        }
        if (delay.isNegative()) {
            throw new IllegalArgumentException("Delay cannot be negative");
        }
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public PriceQuote fetchPrice() {
        try {
            TimeUnit.NANOSECONDS.sleep(delay.toNanos());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new SupplierException("Fetching from " + name + " was interrupted", exception);
        }

        if (shouldFail) {
            throw new SupplierException("Supplier " + name + " is unavailable");
        }

        return new PriceQuote(name, price, false, "");
    }
}
