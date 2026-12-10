package lab.model;

import java.math.BigDecimal;

public record Product(
        int productId,
        String productName,
        String category,
        BigDecimal unitPrice,
        int stockQuantity
) {
}
