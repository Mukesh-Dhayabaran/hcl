package org.example;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

public class FilterEngine {
    private static final String FEATURED_CATEGORY = "Electronics";

    public static void main(String[] args) {
        Supplier<List<Product>> defaultProducts = FilterEngine::createDefaultProducts;
        List<Product> products = defaultProducts.get();

        BigDecimal maximumPrice = new BigDecimal("100.00");
        Predicate<Product> withinPrice = product ->
                product.price().compareTo(maximumPrice) <= 0;
        Predicate<Product> featuredCategory = FilterEngine::isFeaturedCategory;
        Predicate<Product> inStock = Product::isInStock;

        Predicate<Product> featuredAndAvailable = withinPrice
                .and(featuredCategory)
                .and(inStock);
        Predicate<Product> books = FilterEngine::isBooks;
        Predicate<Product> affordableOrBooks = withinPrice.or(books);
        Predicate<Product> outOfStock = inStock.negate();

        ProductRule stockRule = Product::isInStock;

        Function<Product, String> productName = Product::name;
        Function<String, String> uppercase = String::toUpperCase;
        Function<Product, String> uppercaseName = productName.andThen(uppercase);

        Function<BigDecimal, String> formatPrice = FilterEngine::formatPrice;
        Function<Product, String> productPrice = formatPrice.compose(Product::price);

        Function<Product, ProductSummary> toSummary = ProductSummary::new;
        Function<Product, String> summaryLine =
                toSummary.andThen(ProductSummary::toDisplayLine);

        Consumer<String> printLine = System.out::println;

        System.out.println("Featured, in-stock products at or below " + formatPrice.apply(maximumPrice) + ":");
        products.stream()
                .filter(featuredAndAvailable)
                .map(summaryLine)
                .forEach(printLine);

        System.out.println("\nAffordable or books products:");
        products.stream()
                .filter(affordableOrBooks)
                .map(uppercaseName)
                .forEach(printLine);

        System.out.println("\nOut-of-stock products:");
        products.stream()
                .filter(outOfStock)
                .map(Product::name)
                .forEach(printLine);

        System.out.println("\nPrices transformed with compose:");
        products.stream()
                .map(productPrice)
                .forEach(printLine);

        System.out.println("\nCustom stock rule matches "
                + products.stream().filter(stockRule::matches).count() + " products.");
    }

    private static List<Product> createDefaultProducts() {
        return List.of(
                new Product(1, "Keyboard", "Electronics", new BigDecimal("79.99"), 12),
                new Product(2, "Novel", "Books", new BigDecimal("14.50"), 0),
                new Product(3, "Notebook", "Books", new BigDecimal("9.99"), 35),
                new Product(4, "Monitor", "Electronics", new BigDecimal("219.00"), 5),
                new Product(5, "Desk lamp", "Home", new BigDecimal("45.00"), 0),
                new Product(6, "Headset", "Electronics", new BigDecimal("99.00"), 1),
                new Product(7, "Mouse", "Electronics", new BigDecimal("100.00"), 8)
        );
    }

    private static boolean isFeaturedCategory(Product product) {
        return FEATURED_CATEGORY.equalsIgnoreCase(product.category());
    }

    private static boolean isBooks(Product product) {
        return "Books".equalsIgnoreCase(product.category());
    }

    private static String formatPrice(BigDecimal price) {
        return "$" + price.setScale(2).toPlainString();
    }

    private record Product(int id, String name, String category, BigDecimal price, int stockQuantity) {
        private boolean isInStock() {
            return stockQuantity > 0;
        }
    }

    private record ProductSummary(int id, String name, String category, BigDecimal price, int stockQuantity) {
        private ProductSummary(Product product) {
            this(product.id(), product.name(), product.category(), product.price(), product.stockQuantity());
        }

        private String toDisplayLine() {
            return "#" + id + " " + name + " (" + category + "), "
                    + formatPrice(price) + ", stock: " + stockQuantity;
        }
    }

    @FunctionalInterface
    private interface ProductRule {
        boolean matches(Product product);
    }
}
