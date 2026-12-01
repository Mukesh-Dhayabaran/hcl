package org.example;

import java.util.Objects;
import java.util.function.Supplier;

public final class Timing {
    private Timing() {
    }

    public static <T> TimedResult<T> measure(Supplier<T> operation) {
        Objects.requireNonNull(operation, "operation");
        long start = System.nanoTime();
        T value = operation.get();
        return new TimedResult<>(value, System.nanoTime() - start);
    }
}
