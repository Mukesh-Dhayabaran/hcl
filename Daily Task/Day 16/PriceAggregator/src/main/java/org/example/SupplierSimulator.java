package org.example;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

public final class SupplierSimulator {
    private SupplierSimulator() {
    }

    public static List<PriceSupplier> createSuppliers(boolean failSecondSupplier) {
        return List.of(
                new SimulatedSupplier("Northstar Electronics", new BigDecimal("19.99"),
                        Duration.ofMillis(1100), false),
                new SimulatedSupplier("Cedar Market", new BigDecimal("21.49"),
                        Duration.ofMillis(1500), failSecondSupplier),
                new SimulatedSupplier("Summit Goods", new BigDecimal("20.25"),
                        Duration.ofMillis(1900), false));
    }
}
