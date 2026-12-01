package org.example;

import org.junit.Test;

import java.util.List;
import java.util.Map;

import static org.example.SalesAnalytics.OrderStatus.CANCELLED;
import static org.example.SalesAnalytics.OrderStatus.COMPLETED;
import static org.example.SalesAnalytics.ProductCategory.BOOKS;
import static org.example.SalesAnalytics.ProductCategory.HOME;
import static org.junit.Assert.assertEquals;

public class SalesAnalyticsTest {
    @Test
    public void createsExactlyOneThousandDeterministicOrders() {
        List<SalesAnalytics.Order> firstRun = SalesAnalytics.createSampleOrders();
        List<SalesAnalytics.Order> secondRun = SalesAnalytics.createSampleOrders();

        assertEquals(1_000, firstRun.size());
        assertEquals(firstRun, secondRun);
    }

    @Test
    public void groupsLineItemRevenueByCategoryUsingQuantity() {
        SalesAnalytics.Customer customer = new SalesAnalytics.Customer("C001", "Test Customer");
        SalesAnalytics.Product book = new SalesAnalytics.Product("Book", BOOKS, 1_250);
        SalesAnalytics.Product mug = new SalesAnalytics.Product("Mug", HOME, 800);
        List<SalesAnalytics.Order> orders = List.of(
                new SalesAnalytics.Order(1, customer, COMPLETED, List.of(
                        new SalesAnalytics.LineItem(book, 2),
                        new SalesAnalytics.LineItem(mug, 3))),
                new SalesAnalytics.Order(2, customer, CANCELLED, List.of(
                        new SalesAnalytics.LineItem(book, 1))));

        Map<SalesAnalytics.ProductCategory, Double> revenue =
                SalesAnalytics.calculateRevenueByCategory(orders);

        assertEquals(3_750.0, revenue.get(BOOKS), 0.0);
        assertEquals(2_400.0, revenue.get(HOME), 0.0);
    }

    @Test
    public void sortsCustomersBySpendingAndBreaksTiesByCustomerId() {
        SalesAnalytics.Customer customerB = new SalesAnalytics.Customer("C002", "Customer B");
        SalesAnalytics.Customer customerA = new SalesAnalytics.Customer("C001", "Customer A");
        SalesAnalytics.Customer customerC = new SalesAnalytics.Customer("C003", "Customer C");
        SalesAnalytics.Customer customerD = new SalesAnalytics.Customer("C004", "Customer D");
        SalesAnalytics.Product product = new SalesAnalytics.Product("Product", HOME, 1_000);
        List<SalesAnalytics.Order> orders = List.of(
                order(1, customerB, product, 10),
                order(2, customerA, product, 10),
                order(3, customerC, product, 9),
                order(4, customerD, product, 1));

        List<SalesAnalytics.CustomerSpending> topThree = SalesAnalytics.calculateTopCustomers(orders);

        assertEquals(List.of(customerA, customerB, customerC),
                topThree.stream().map(SalesAnalytics.CustomerSpending::customer).toList());
        assertEquals(List.of(10_000L, 10_000L, 9_000L),
                topThree.stream().map(SalesAnalytics.CustomerSpending::totalSpendingCents).toList());
    }

    @Test
    public void partitionsEveryOrderByCompletionAndCalculatesAverageUnits() {
        SalesAnalytics.Customer customer = new SalesAnalytics.Customer("C001", "Test Customer");
        SalesAnalytics.Product product = new SalesAnalytics.Product("Product", HOME, 100);
        List<SalesAnalytics.Order> orders = List.of(
                order(1, customer, product, 1),
                new SalesAnalytics.Order(2, customer, CANCELLED, List.of(
                        new SalesAnalytics.LineItem(product, 4))));

        Map<Boolean, List<SalesAnalytics.Order>> partitions =
                SalesAnalytics.partitionByCompletion(orders);

        assertEquals(1, partitions.get(true).size());
        assertEquals(1, partitions.get(false).size());
        assertEquals(orders.size(), partitions.values().stream().mapToInt(List::size).sum());
        assertEquals(2.5, SalesAnalytics.calculateAverageBasketSize(orders), 0.0);
    }

    @Test
    public void joinsUniqueProductNamesInAlphabeticalOrder() {
        SalesAnalytics.Customer customer = new SalesAnalytics.Customer("C001", "Test Customer");
        SalesAnalytics.Product zulu = new SalesAnalytics.Product("Zulu", HOME, 100);
        SalesAnalytics.Product alpha = new SalesAnalytics.Product("Alpha", BOOKS, 200);
        List<SalesAnalytics.Order> orders = List.of(
                new SalesAnalytics.Order(1, customer, COMPLETED, List.of(
                        new SalesAnalytics.LineItem(zulu, 1),
                        new SalesAnalytics.LineItem(alpha, 1))),
                new SalesAnalytics.Order(2, customer, CANCELLED, List.of(
                        new SalesAnalytics.LineItem(zulu, 2))));

        assertEquals("Alpha, Zulu", SalesAnalytics.listUniqueProductNames(orders));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsAverageBasketForAnEmptyOrderList() {
        SalesAnalytics.calculateAverageBasketSize(List.of());
    }

    @Test
    public void sequentialAndParallelCpuMappingsProduceTheSameChecksum() {
        List<SalesAnalytics.Order> orders = SalesAnalytics.createSampleOrders();

        long sequentialChecksum = orders.stream()
                .mapToLong(SalesAnalytics::cpuHeavyCalculation)
                .sum();
        long parallelChecksum = orders.parallelStream()
                .mapToLong(SalesAnalytics::cpuHeavyCalculation)
                .sum();

        assertEquals(sequentialChecksum, parallelChecksum);
    }

    private static SalesAnalytics.Order order(
            int id, SalesAnalytics.Customer customer, SalesAnalytics.Product product, int quantity) {
        return new SalesAnalytics.Order(id, customer, COMPLETED,
                List.of(new SalesAnalytics.LineItem(product, quantity)));
    }
}
