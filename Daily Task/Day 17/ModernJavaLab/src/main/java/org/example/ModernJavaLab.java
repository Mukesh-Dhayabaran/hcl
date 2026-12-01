package org.example;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class ModernJavaLab {
    private ModernJavaLab() {
    }

    public static void runDemo() {
        System.out.println("=== Records, Sealed Types, and Pattern Matching ===");
        List<Shape> shapes = List.of(
                new Circle(3),
                new Rectangle(4, 5),
                new Triangle(3, 4, 5));
        for (var shape : shapes) {
            System.out.printf("%s area: %.2f%n", shape, area(shape));
        }

        System.out.println("\n=== Invoice Email Text Block ===");
        System.out.println(createInvoiceEmail(
                "Jordan Lee", "INV-2026-1042", new BigDecimal("249.95"),
                LocalDate.of(2026, 12, 15)));

        System.out.println("\n=== Immutable Collection Factories ===");
        demonstrateImmutableCollections();

        System.out.println("\n=== Modern String APIs ===");
        demonstrateStringMethods();
    }

    public static double area(Shape shape) {
        Objects.requireNonNull(shape, "Shape must not be null.");
        return switch (shape) {
            case Circle circle -> Math.PI * circle.radius() * circle.radius();
            case Rectangle rectangle -> rectangle.width() * rectangle.height();
            case Triangle triangle -> {
                var halfPerimeter = (triangle.sideA() + triangle.sideB() + triangle.sideC()) / 2;
                yield Math.sqrt(halfPerimeter
                        * (halfPerimeter - triangle.sideA())
                        * (halfPerimeter - triangle.sideB())
                        * (halfPerimeter - triangle.sideC()));
            }
        };
    }

    public static String createInvoiceEmail(
            String customerName, String invoiceNumber, BigDecimal amount, LocalDate dueDate) {
        Objects.requireNonNull(customerName, "Customer name must not be null.");
        Objects.requireNonNull(invoiceNumber, "Invoice number must not be null.");
        Objects.requireNonNull(amount, "Amount must not be null.");
        Objects.requireNonNull(dueDate, "Due date must not be null.");

        return """
                Dear %s,

                Invoice %s for $%s is ready for payment.
                Please submit payment by %s.

                Thank you for your business.

                Kind regards,
                Accounts Receivable
                """.formatted(customerName, invoiceNumber, amount.toPlainString(), dueDate);
    }

    public static boolean isBlankInput(String input) {
        return input.isBlank();
    }

    public static String cleanInput(String input) {
        return input.strip();
    }

    private static void demonstrateImmutableCollections() {
        var names = List.of("Jordan", "Taylor");
        var skills = Set.of("Java", "SQL");
        var prices = Map.of("Notebook", 4.50, "Pen", 1.25);
        System.out.println("List.of(), Set.of(), and Map.of() return unmodifiable collections.");
        System.out.println("Names: " + names + ", skills: " + skills + ", prices: " + prices);

        try {
            names.add("Casey");
        } catch (UnsupportedOperationException exception) {
            System.out.println("List modification rejected: " + exception.getClass().getSimpleName());
        }
        try {
            skills.add("Kotlin");
        } catch (UnsupportedOperationException exception) {
            System.out.println("Set modification rejected: " + exception.getClass().getSimpleName());
        }
        try {
            prices.put("Pencil", 0.75);
        } catch (UnsupportedOperationException exception) {
            System.out.println("Map modification rejected: " + exception.getClass().getSimpleName());
        }
    }

    private static void demonstrateStringMethods() {
        var blankInput = " \t ";
        var rawName = "  Jordan Lee  ";
        var notice = "Payment received\nInvoice archived";

        System.out.println("Blank input detected: " + isBlankInput(blankInput));
        System.out.println("Cleaned user input: \"" + cleanInput(rawName) + "\"");
        System.out.println("Notice lines:");
        notice.lines().forEach(line -> System.out.println("- " + line));
        System.out.println("Reminder: " + "Please pay by the due date. ".repeat(2).strip());
    }
}
