package lab.model;

public record OrderItem(
        int orderItemId,
        int orderId,
        int productId,
        int quantity
) {
}
