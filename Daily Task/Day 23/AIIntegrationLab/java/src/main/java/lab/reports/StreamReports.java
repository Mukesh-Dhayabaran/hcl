package lab.reports;

import lab.model.Customer;
import lab.model.Order;
import lab.model.OrderItem;
import lab.model.Product;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

public class StreamReports {

    // AI-generated pipeline 1: Completed revenue grouped by category.
    public static Map<String, BigDecimal> totalRevenueByCategory(
            Collection<Order> orders,
            Collection<OrderItem> orderItems,
            Collection<Product> products) {

        // Lookup maps avoid repeated scans; IDs are assumed unique and references valid.
        var ordersById = orders.stream()
                .collect(Collectors.toMap(Order::orderId, order -> order));

        var productsById = products.stream()
                .collect(Collectors.toMap(Product::productId, product -> product));

        record CategoryRevenue(String category, BigDecimal amount) {}

        return orderItems.stream()
                .filter(item -> {
                    Order order = ordersById.get(item.orderId());
                    return order != null && "COMPLETED".equals(order.status());
                })
                .map(item -> {
                    Product product = productsById.get(item.productId());
                    BigDecimal revenue = product.unitPrice()
                            .multiply(BigDecimal.valueOf(item.quantity()));
                    return new CategoryRevenue(product.category(), revenue);
                })
                .collect(Collectors.groupingBy(
                        CategoryRevenue::category,
                        LinkedHashMap::new,
                        Collectors.reducing(
                                BigDecimal.ZERO,
                                CategoryRevenue::amount,
                                BigDecimal::add)));
    }

    // AI-generated pipeline 2: Customer-wise completed order summaries.
    public record CustomerSummary(
            int customerId,
            String customerName,
            long completedOrderCount,
            BigDecimal totalSpending) {
    }

    private record OrderTotals(long count, BigDecimal spending) {

        private static final OrderTotals ZERO =
                new OrderTotals(0, BigDecimal.ZERO);

        private OrderTotals plus(OrderTotals other) {
            return new OrderTotals(
                    count + other.count,
                    spending.add(other.spending));
        }
    }

    public static List<CustomerSummary> summarizeCustomers(
            Collection<Customer> customers,
            Collection<Order> orders,
            Collection<OrderItem> orderItems,
            Collection<Product> products) {

        Map<Integer, Product> productById = products.stream()
                .collect(Collectors.toMap(
                        Product::productId,
                        Function.identity()));

        Map<Integer, BigDecimal> spendingByOrder = orderItems.stream()
                .collect(Collectors.groupingBy(
                        OrderItem::orderId,
                        Collectors.mapping(item -> {
                            Product product = Objects.requireNonNull(
                                    productById.get(item.productId()),
                                    "No product found for ID: " + item.productId());

                            return product.unitPrice()
                                    .multiply(BigDecimal.valueOf(item.quantity()));
                        }, Collectors.reducing(
                                BigDecimal.ZERO,
                                BigDecimal::add))));

        Map<Integer, OrderTotals> totalsByCustomer = orders.stream()
                .filter(order -> "COMPLETED".equals(order.status()))
                .collect(Collectors.groupingBy(
                        Order::customerId,
                        Collectors.mapping(
                                order -> new OrderTotals(
                                        1,
                                        spendingByOrder.getOrDefault(
                                                order.orderId(),
                                                BigDecimal.ZERO)),
                                Collectors.reducing(
                                        OrderTotals.ZERO,
                                        OrderTotals::plus))));

        return customers.stream()
                .map(customer -> {
                    OrderTotals totals = totalsByCustomer.getOrDefault(
                            customer.customerId(),
                            OrderTotals.ZERO);

                    return new CustomerSummary(
                            customer.customerId(),
                            customer.customerName(),
                            totals.count(),
                            totals.spending());
                })
                .toList();
    }

    public static Map<String, List<Product>> findLowStockByCategory(
            Collection<Product> products) {

        Comparator<Product> stockThenName =
                Comparator.comparingInt(Product::stockQuantity)
                        .thenComparing(Product::productName);

        return products.stream()
                .filter(product -> product.stockQuantity() <= 2)
                .collect(Collectors.groupingBy(
                        Product::category,
                        Collectors.collectingAndThen(
                                Collectors.toList(),
                                matchingProducts -> matchingProducts.stream()
                                        .sorted(stockThenName)
                                        .toList()
                        )
                ));
    }
}
