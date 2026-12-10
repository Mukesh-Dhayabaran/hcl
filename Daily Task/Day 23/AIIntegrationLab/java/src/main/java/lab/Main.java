package lab;

import lab.model.Customer;
import lab.model.Order;
import lab.model.OrderItem;
import lab.model.Product;
import lab.reports.StreamReports;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class Main {

    public static void main(String[] args) {

        List<Customer> customers = List.of(
                new Customer(1, "Alice"),
                new Customer(2, "Bob"),
                new Customer(3, "Carol"),
                new Customer(4, "David")
        );

        List<Product> products = List.of(
                new Product(101, "Laptop", "Electronics", new BigDecimal("1000.00"), 5),
                new Product(102, "Mouse", "Electronics", new BigDecimal("25.00"), 2),
                new Product(103, "Desk", "Furniture", new BigDecimal("200.00"), 1),
                new Product(104, "Chair", "Furniture", new BigDecimal("100.00"), 10)
        );

        List<Order> orders = List.of(
                new Order(1001, 1, LocalDate.parse("2026-01-05"), "COMPLETED"),
                new Order(1002, 1, LocalDate.parse("2026-01-20"), "PENDING"),
                new Order(1003, 2, LocalDate.parse("2026-02-03"), "COMPLETED"),
                new Order(1004, 3, LocalDate.parse("2026-02-10"), "CANCELLED"),
                new Order(1005, 2, LocalDate.parse("2026-02-15"), "COMPLETED")
        );

        List<OrderItem> orderItems = List.of(
                new OrderItem(1, 1001, 101, 1),
                new OrderItem(2, 1001, 102, 2),
                new OrderItem(3, 1002, 103, 1),
                new OrderItem(4, 1003, 102, 1),
                new OrderItem(5, 1003, 104, 2),
                new OrderItem(6, 1004, 103, 1),
                new OrderItem(7, 1005, 104, 1)
        );

        // Pipeline 1 validation.
        Map<String, BigDecimal> actualRevenue =
                StreamReports.totalRevenueByCategory(orders, orderItems, products);

        Map<String, BigDecimal> expectedRevenue = Map.of(
                "Electronics", new BigDecimal("1075.00"),
                "Furniture", new BigDecimal("300.00")
        );

        System.out.println("Pipeline 1: Category-wise completed revenue");

        actualRevenue.forEach((category, revenue) ->
                System.out.println(category + " = " + revenue));

        for (String category : expectedRevenue.keySet()) {
            if (actualRevenue.get(category) == null
                    || actualRevenue.get(category).compareTo(expectedRevenue.get(category)) != 0) {
                throw new AssertionError("Revenue mismatch for " + category);
            }
        }

        if (!actualRevenue.keySet().equals(expectedRevenue.keySet())) {
            throw new AssertionError("Category mismatch");
        }

        System.out.println("PASS: Pipeline 1 results match expected values.");

        // Pipeline 2 validation.
        List<StreamReports.CustomerSummary> actualSummaries =
                StreamReports.summarizeCustomers(customers, orders, orderItems, products);

        Map<Integer, StreamReports.CustomerSummary> summariesById =
                actualSummaries.stream()
                        .collect(Collectors.toMap(
                                StreamReports.CustomerSummary::customerId,
                                summary -> summary));

        Map<Integer, StreamReports.CustomerSummary> expectedSummaries = Map.of(
                1, new StreamReports.CustomerSummary(
                        1, "Alice", 1, new BigDecimal("1050.00")),
                2, new StreamReports.CustomerSummary(
                        2, "Bob", 2, new BigDecimal("325.00")),
                3, new StreamReports.CustomerSummary(
                        3, "Carol", 0, BigDecimal.ZERO),
                4, new StreamReports.CustomerSummary(
                        4, "David", 0, BigDecimal.ZERO)
        );

        System.out.println("\nPipeline 2: Customer-wise completed order summaries");

        for (Map.Entry<Integer, StreamReports.CustomerSummary> entry
                : expectedSummaries.entrySet()) {
            StreamReports.CustomerSummary expected = entry.getValue();
            StreamReports.CustomerSummary actual = summariesById.get(entry.getKey());

            if (actual == null
                    || !actual.customerName().equals(expected.customerName())
                    || actual.completedOrderCount() != expected.completedOrderCount()
                    || actual.totalSpending().compareTo(expected.totalSpending()) != 0) {
                throw new AssertionError("Customer summary mismatch for "
                        + expected.customerName()
                        + ". Expected count=" + expected.completedOrderCount()
                        + ", spending=" + expected.totalSpending()
                        + "; Actual=" + actual);
            }

            System.out.println(actual.customerName()
                    + " | Orders: " + actual.completedOrderCount()
                    + " | Spending: " + actual.totalSpending());
        }

        if (!summariesById.keySet().equals(expectedSummaries.keySet())) {
            throw new AssertionError("Missing or unexpected customer summaries.");
        }

        System.out.println("PASS: Pipeline 2 results match all expected customer values.");

        // Pipeline 3 validation, including a mutable input to check for side effects.
        List<Product> lowStockInput = new ArrayList<>(products);
        List<Product> lowStockInputBefore = List.copyOf(lowStockInput);
        Map<String, List<Product>> actualLowStock =
                StreamReports.findLowStockByCategory(lowStockInput);
        Map<String, List<Product>> expectedLowStock = Map.of(
                "Electronics", List.of(products.get(1)),
                "Furniture", List.of(products.get(2))
        );

        System.out.println("\nPipeline 3: Low-stock products by category");

        if (!actualLowStock.equals(expectedLowStock)) {
            throw new AssertionError("Low-stock products differ from expected categories, "
                    + "products, or ordering. Actual=" + actualLowStock);
        }
        if (!lowStockInput.equals(lowStockInputBefore)) {
            throw new AssertionError("Pipeline 3 modified its input collection.");
        }

        actualLowStock.forEach((category, matchingProducts) ->
                matchingProducts.forEach(product ->
                        System.out.println(category + " | " + product.productName()
                                + " | Stock: " + product.stockQuantity())));

        List<Product> tieCaseInput = new ArrayList<>(List.of(
                new Product(201, "Zulu", "Test", new BigDecimal("1.00"), 1),
                new Product(202, "Alpha", "Test", new BigDecimal("1.00"), 1),
                new Product(203, "Beta", "Test", new BigDecimal("1.00"), 2),
                new Product(204, "Ignored", "Test", new BigDecimal("1.00"), 3)
        ));
        List<Product> tieCaseInputBefore = List.copyOf(tieCaseInput);
        List<String> tieCaseNames = StreamReports.findLowStockByCategory(tieCaseInput)
                .get("Test")
                .stream()
                .map(Product::productName)
                .toList();

        if (!tieCaseNames.equals(List.of("Alpha", "Zulu", "Beta"))) {
            throw new AssertionError("Pipeline 3 tie-case ordering mismatch: " + tieCaseNames);
        }
        if (!tieCaseInput.equals(tieCaseInputBefore)) {
            throw new AssertionError("Pipeline 3 modified its tie-case input collection.");
        }

        System.out.println("PASS: Pipeline 3 filters, groups, sorts (including name ties), "
                + "and preserves its input.");
    }
}
