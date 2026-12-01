package org.example;

import java.time.LocalDate;
import java.time.Period;
import java.util.Objects;

public record Subscription(String id, LocalDate startDate, Period duration, int gracePeriodDays) {
    public Subscription {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Subscription ID must not be blank");
        }
        Objects.requireNonNull(startDate, "Start date must not be null");
        Objects.requireNonNull(duration, "Duration must not be null");
        if (duration.isNegative()) {
            throw new IllegalArgumentException("Subscription duration must not be negative");
        }
        if (gracePeriodDays < 0) {
            throw new IllegalArgumentException("Grace period must not be negative");
        }
    }

    public LocalDate expiryDate() {
        return startDate.plus(duration);
    }
}
