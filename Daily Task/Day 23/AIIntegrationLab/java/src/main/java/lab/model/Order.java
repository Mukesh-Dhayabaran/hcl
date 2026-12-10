package lab.model;

import java.time.LocalDate;

public record Order(
        int orderId,
        int customerId,
        LocalDate orderDate,
        String status
) {
}
