package org.example;

import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static java.util.stream.Collectors.averagingInt;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.joining;
import static java.util.stream.Collectors.partitioningBy;
import static java.util.stream.Collectors.summarizingDouble;
import static java.util.stream.Collectors.summingDouble;
import static java.util.stream.Collectors.toMap;

public class SalesAnalytics {
    private static final int ORDER_COUNT = 1_000;
    private static final int BENCHMARK_ITERATIONS = 10_000;

    private static final List<Customer> CUSTOMERS = List.of(
            new Customer("C001", "Avery Morgan"),
            new Customer("C002", "Blake Taylor"),
            new Customer("C003", "Casey Jordan"),
            new Customer("C004", "Drew Parker"),
            new Customer("C005", "Emery Quinn"),
            new Customer("C006", "Finley Reed"),
            new Customer("C007", "Gray Ellis"),
            new Customer("C008", "Harper Lane"),
            new Customer("C009", "Indigo Bell"),
            new Customer("C010", "Jules Carter"),
            new Customer("C011", "Kai Rivera"),
            new Customer("C012", "Logan Hayes"));

    private static final List<Product> PRODUCTS = List.of(
            new Product("Wireless Mouse", ProductCategory.ELECTRONICS, 2_499),
            new Product("USB-C Hub", ProductCategory.ELECTRONICS, 5_999),
            new Product("Bluetooth Speaker", ProductCategory.ELECTRONICS, 7_499),
            new Product("Desk Lamp", ProductCategory.HOME, 3_299),
            new Product("Ceramic Mug", ProductCategory.HOME, 1_299),
            new Product("Cotton Throw", ProductCategory.HOME, 4_599),
            new Product("Java Fundamentals", ProductCategory.BOOKS, 3_599),
            new Product("Data Science Guide", ProductCategory.BOOKS, 4_299),
            new Product("World History", ProductCategory.BOOKS, 2_799),
            new Product("Yoga Mat", ProductCategory.SPORTS, 2_899),
            new Product("Running Bottle", ProductCategory.SPORTS, 1_599),
            new Product("Resistance Bands", ProductCategory.SPORTS, 1_899));

    private SalesAnalytics() {
    }

    public static void main(String[] args) {
        List<Order> orders = createSampleOrders();
        long processedOrderCount = orders.stream().count();
        if (processedOrderCount != ORDER_COUNT) {
            throw new IllegalStateException("Expected 1,000 orders but found " + processedOrderCount);
        }

        Map<ProductCategory, Double> revenueByCategory = calculateRevenueByCategory(orders);
        DoubleSummaryStatistics lineItemRevenue = orders.stream()
                .flatMap(order -> order.items().stream())
                .map(LineItem::revenueCents)
                .collect(summarizingDouble(Long::doubleValue));
        double groupedRevenueCents = revenueByCategory.values().stream()
                .mapToDouble(Double::doubleValue)
                .sum();
        if (Math.abs(groupedRevenueCents - lineItemRevenue.getSum()) > 0.001) {
            throw new IllegalStateException("Category revenue does not match line-item revenue");
        }

        Map<Boolean, List<Order>> ordersByCompletion = partitionByCompletion(orders);
        long completionPartitionCount = ordersByCompletion.values().stream()
                .mapToLong(List::size)
                .sum();
        long filteredCompletedOrderCount = orders.stream()
                .filter(order -> order.status() == OrderStatus.COMPLETED)
                .count();
        if (completionPartitionCount != processedOrderCount
                || filteredCompletedOrderCount != ordersByCompletion.get(true).size()) {
            throw new IllegalStateException("The status partitions do not cover every order");
        }

        List<CustomerSpending> topCustomers = calculateTopCustomers(orders);
        double averageBasketSize = calculateAverageBasketSize(orders);
        String productNames = listUniqueProductNames(orders);

        if (topCustomers.size() != 3 || !orders.stream()
                .anyMatch(order -> order.status() == OrderStatus.CANCELLED)) {
            throw new IllegalStateException("Sample data is missing required customers or statuses");
        }

        BenchmarkResult sequentialResult = measureSequential(orders);
        BenchmarkResult parallelResult = measureParallel(orders);
        if (sequentialResult.checksum() != parallelResult.checksum()) {
            throw new IllegalStateException("Sequential and parallel computations differ");
        }

        System.out.println("Sales Analytics");
        System.out.println("Orders processed: " + processedOrderCount);
        System.out.println("Line items analyzed: " + lineItemRevenue.getCount());
        System.out.println("Revenue by category:");
        String categoryReport = Stream.of(ProductCategory.values())
                .map(category -> Map.entry(category, revenueByCategory.getOrDefault(category, 0.0)))
                .map(entry -> "  " + entry.getKey() + ": " + formatMoney(entry.getValue() / 100.0))
                .collect(joining(System.lineSeparator()));
        System.out.println(categoryReport);

        System.out.println("Top 3 customers by spending:");
        String customerReport = topCustomers.stream()
                .map(spending -> "  " + spending.customer().name() + " ("
                        + spending.customer().id() + "): "
                        + formatMoney(spending.totalSpendingCents() / 100.0))
                .collect(joining(System.lineSeparator()));
        System.out.println(customerReport);

        System.out.println("Orders by completion status (COMPLETED vs. all other statuses):");
        System.out.println("  Completed: " + ordersByCompletion.get(true).size());
        System.out.println("  Not completed: " + ordersByCompletion.get(false).size());
        System.out.printf(Locale.US, "Average basket size: %.2f units per order%n", averageBasketSize);
        System.out.println("Unique product names (alphabetical): " + productNames);

        System.out.println("Sequential CPU mapping: " + sequentialResult.elapsedNanos()
                + " ns (checksum " + sequentialResult.checksum() + ")");
        System.out.println("Parallel CPU mapping:   " + parallelResult.elapsedNanos()
                + " ns (checksum " + parallelResult.checksum() + ")");
        System.out.println("Timings vary with CPU, workload, JVM warm-up, and execution environment; "
                + "parallel streams are not always faster.");
        System.out.println("Stream note: intermediate operations are lazy and run when a terminal "
                + "operation (such as collect, count, or reduce) is reached.");
    }

    static List<Order> createSampleOrders() {
        Map<String, Customer> customersById = CUSTOMERS.stream()
                .collect(toMap(Customer::id, Function.identity()));

        return IntStream.range(0, ORDER_COUNT)
                .mapToObj(orderIndex -> createOrder(orderIndex, customersById))
                .toList();
    }

    private static Order createOrder(int orderIndex, Map<String, Customer> customersById) {
        int customerIndex = (orderIndex * 7 + orderIndex / 11) % CUSTOMERS.size();
        Customer customer = customersById.get(CUSTOMERS.get(customerIndex).id());
        OrderStatus status = switch (orderIndex % 10) {
            case 0, 1, 2, 3, 4, 5 -> OrderStatus.COMPLETED;
            case 6, 7 -> OrderStatus.SHIPPED;
            case 8 -> OrderStatus.PROCESSING;
            default -> OrderStatus.CANCELLED;
        };
        List<LineItem> items = IntStream.range(0, 2 + orderIndex % 3)
                .mapToObj(lineIndex -> {
                    Product product = PRODUCTS.get((orderIndex * 3 + lineIndex * 5) % PRODUCTS.size());
                    int quantity = 1 + (orderIndex + lineIndex) % 4;
                    return new LineItem(product, quantity);
                })
                .toList();

        return new Order(orderIndex + 1, customer, status, items);
    }

    static Map<ProductCategory, Double> calculateRevenueByCategory(List<Order> orders) {
        return orders.stream()
                .flatMap(order -> order.items().stream())
                .collect(groupingBy(
                        item -> item.product().category(),
                        summingDouble(item -> item.revenueCents())));
    }

    static List<CustomerSpending> calculateTopCustomers(List<Order> orders) {
        Comparator<CustomerSpending> spendingOrder = Comparator
                .comparingLong(CustomerSpending::totalSpendingCents)
                .reversed()
                .thenComparing(spending -> spending.customer().id());

        return orders.stream()
                .collect(groupingBy(
                        Order::customer,
                        summingDouble(order -> order.totalCents())))
                .entrySet()
                .stream()
                .map(entry -> new CustomerSpending(entry.getKey(), Math.round(entry.getValue())))
                .sorted(spendingOrder)
                .limit(3)
                .toList();
    }

    static Map<Boolean, List<Order>> partitionByCompletion(List<Order> orders) {
        // true means COMPLETED; false means any other status.
        return orders.stream()
                .collect(partitioningBy(
                        order -> order.status() == OrderStatus.COMPLETED,
                        Collectors.toUnmodifiableList()));
    }

    static double calculateAverageBasketSize(List<Order> orders) {
        if (orders.isEmpty()) {
            throw new IllegalArgumentException("Cannot calculate a basket average with no orders");
        }

        return orders.stream()
                .collect(averagingInt(Order::itemCount));
    }

    static String listUniqueProductNames(List<Order> orders) {
        return orders.stream()
                .flatMap(order -> order.items().stream())
                .map(item -> item.product().name())
                .distinct()
                .sorted()
                .collect(joining(", "));
    }

    private static BenchmarkResult measureSequential(List<Order> orders) {
        long warmupChecksum = runCpuMapping(orders, false);
        long start = System.nanoTime();
        long checksum = orders.stream()
                .mapToLong(SalesAnalytics::cpuHeavyCalculation)
                .sum();
        if (checksum != warmupChecksum) {
            throw new IllegalStateException("Sequential benchmark result changed after warm-up");
        }
        return new BenchmarkResult(checksum, System.nanoTime() - start);
    }

    private static BenchmarkResult measureParallel(List<Order> orders) {
        long warmupChecksum = runCpuMapping(orders, true);
        long start = System.nanoTime();
        long checksum = orders.parallelStream()
                .mapToLong(SalesAnalytics::cpuHeavyCalculation)
                .sum();
        if (checksum != warmupChecksum) {
            throw new IllegalStateException("Parallel benchmark result changed after warm-up");
        }
        return new BenchmarkResult(checksum, System.nanoTime() - start);
    }

    private static long runCpuMapping(List<Order> orders, boolean parallel) {
        return (parallel ? orders.parallelStream() : orders.stream())
                .mapToLong(SalesAnalytics::cpuHeavyCalculation)
                .sum();
    }

    static long cpuHeavyCalculation(Order order) {
        long value = order.id() + order.totalCents();
        for (int iteration = 0; iteration < BENCHMARK_ITERATIONS; iteration++) {
            value = (value * 1_103_515_245L + 12_345L) & 0x7fff_ffffL;
        }
        return value;
    }

    private static String formatMoney(double amount) {
        return String.format(Locale.US, "$%,.2f", amount);
    }

    enum ProductCategory {
        BOOKS,
        ELECTRONICS,
        HOME,
        SPORTS
    }

    enum OrderStatus {
        COMPLETED,
        PROCESSING,
        SHIPPED,
        CANCELLED
    }

    record Customer(String id, String name) {
        Customer {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(name, "name");
        }
    }

    record Product(String name, ProductCategory category, int unitPriceCents) {
        Product {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(category, "category");
            if (unitPriceCents <= 0) {
                throw new IllegalArgumentException("Product price must be positive");
            }
        }
    }

    record LineItem(Product product, int quantity) {
        LineItem {
            Objects.requireNonNull(product, "product");
            if (quantity <= 0) {
                throw new IllegalArgumentException("Line-item quantity must be positive");
            }
        }

        long revenueCents() {
            return (long) product.unitPriceCents() * quantity;
        }
    }

    record Order(int id, Customer customer, OrderStatus status, List<LineItem> items) {
        Order {
            if (id <= 0) {
                throw new IllegalArgumentException("Order ID must be positive");
            }
            Objects.requireNonNull(customer, "customer");
            Objects.requireNonNull(status, "status");
            items = List.copyOf(items);
            if (items.isEmpty()) {
                throw new IllegalArgumentException("An order must contain at least one line item");
            }
        }

        int itemCount() {
            return items.stream()
                    .mapToInt(LineItem::quantity)
                    .sum();
        }

        long totalCents() {
            return items.stream()
                    .mapToLong(LineItem::revenueCents)
                    .sum();
        }
    }

    record CustomerSpending(Customer customer, long totalSpendingCents) {
    }

    private record BenchmarkResult(long checksum, long elapsedNanos) {
    }
}
