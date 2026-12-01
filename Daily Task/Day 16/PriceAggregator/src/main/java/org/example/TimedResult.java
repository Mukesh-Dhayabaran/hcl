package org.example;

public record TimedResult<T>(T value, long elapsedNanos) {
    public TimedResult {
        if (elapsedNanos < 0) {
            throw new IllegalArgumentException("Elapsed time cannot be negative");
        }
    }
}
