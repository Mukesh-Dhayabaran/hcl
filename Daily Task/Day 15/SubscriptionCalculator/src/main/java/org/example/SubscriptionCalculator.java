package org.example;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

public final class SubscriptionCalculator {
    private static final long EXPIRING_SOON_DAYS = 7;
    private static final LocalDate REFERENCE_DATE = LocalDate.of(2026, 12, 1);
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMMM uuuu");
    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM uuuu HH:mm:ss z");

    private SubscriptionCalculator() {
    }

    public static void main(String[] args) {
        Subscription subscription = new Subscription(
                "SUB-100",
                LocalDate.parse("2026-10-15"),
                Period.ofMonths(2),
                7
        );

        printSubscriptionSummary(subscription, REFERENCE_DATE);
        demonstrateTimeApi();
        demonstrateOptionalPatterns(subscription);
    }

    public static long daysRemaining(Subscription subscription, LocalDate referenceDate) {
        return ChronoUnit.DAYS.between(referenceDate, subscription.expiryDate());
    }

    public static LocalDate gracePeriodEndDate(Subscription subscription) {
        return subscription.expiryDate().plusDays(subscription.gracePeriodDays());
    }

    public static boolean isWithinGracePeriod(Subscription subscription, LocalDate referenceDate) {
        return referenceDate.isAfter(subscription.expiryDate())
                && !referenceDate.isAfter(gracePeriodEndDate(subscription));
    }

    public static SubscriptionStatus status(Subscription subscription, LocalDate referenceDate) {
        long remaining = daysRemaining(subscription, referenceDate);
        if (remaining > EXPIRING_SOON_DAYS) {
            return SubscriptionStatus.ACTIVE;
        }
        if (remaining >= 0) {
            return SubscriptionStatus.EXPIRING;
        }
        if (isWithinGracePeriod(subscription, referenceDate)) {
            return SubscriptionStatus.IN_GRACE_PERIOD;
        }
        if (subscription.gracePeriodDays() == 0) {
            return SubscriptionStatus.EXPIRED;
        }
        if (referenceDate.isAfter(gracePeriodEndDate(subscription))) {
            return SubscriptionStatus.GRACE_PERIOD_ENDED;
        }
        return SubscriptionStatus.EXPIRED;
    }

    public static ZonedDateTime convertToUtc(ZonedDateTime istTime) {
        return istTime.withZoneSameInstant(ZoneId.of("UTC"));
    }

    private static void printSubscriptionSummary(Subscription subscription, LocalDate referenceDate) {
        LocalDate expiryDate = subscription.expiryDate();
        long remaining = daysRemaining(subscription, referenceDate);

        System.out.println("=== Subscription dates ===");
        System.out.println("Subscription ID: " + subscription.id());
        System.out.println("Start date: " + DATE_FORMAT.format(subscription.startDate()));
        System.out.println("Duration: " + subscription.duration());
        System.out.println("Expiry date: " + DATE_FORMAT.format(expiryDate));
        if (remaining >= 0) {
            System.out.printf("Days remaining: %d%n", remaining);
        } else {
            System.out.printf("Expired by: %d days%n", Math.abs(remaining));
        }
        System.out.println("Status on " + DATE_FORMAT.format(referenceDate) + ": "
                + status(subscription, referenceDate));
        System.out.println("Grace-period end date: " + DATE_FORMAT.format(gracePeriodEndDate(subscription)));
        System.out.println("Within grace period: " + isWithinGracePeriod(subscription, referenceDate));
        System.out.println();
    }

    private static void demonstrateTimeApi() {
        System.out.println("=== java.time and time zones ===");
        ZoneId ist = ZoneId.of("Asia/Kolkata");
        ZonedDateTime istTime = LocalDateTime.of(2026, 12, 1, 10, 0)
                .atZone(ist);
        ZonedDateTime utcTime = convertToUtc(istTime);
        System.out.println("IST: " + TIMESTAMP_FORMAT.format(istTime));
        System.out.println("UTC: " + TIMESTAMP_FORMAT.format(utcTime));
        System.out.println("Same instant: " + istTime.toInstant().equals(utcTime.toInstant()));

        LocalDate parsedDate = LocalDate.parse("2026-12-01");
        System.out.println("Parsed date: " + DATE_FORMAT.format(parsedDate));
        System.out.println("Local date-time: " + LocalDateTime.of(2026, 12, 1, 10, 0));
        Duration twoHours = Duration.between(
                LocalDateTime.of(2026, 12, 1, 10, 0),
                LocalDateTime.of(2026, 12, 1, 12, 0)
        );
        System.out.println("Duration example (time-based): " + twoHours);
        System.out.println("Period example (date-based): " + Period.ofMonths(2));
        System.out.println("Period measures calendar dates (years/months/days); "
                + "Duration measures elapsed time (hours/seconds).");
        System.out.println();
    }

    private static void demonstrateOptionalPatterns(Subscription subscription) {
        SubscriptionLookupService lookup = new SubscriptionLookupService(List.of(subscription));

        System.out.println("=== Optional lookup ===");
        Optional<Subscription> found = lookup.findById("SUB-100");
        System.out.println("Successful lookup: " + found.map(Subscription::id).orElse("not found"));
        System.out.println("map() to expiry date: "
                + found.map(Subscription::expiryDate).map(DATE_FORMAT::format).orElse("not found"));
        System.out.println("flatMap() chained lookup: "
                + found.flatMap(value -> lookup.findById(value.id()))
                        .map(Subscription::id).orElse("not found"));

        Optional<Subscription> missing = lookup.findById("SUB-404");
        System.out.println("Missing lookup: " + missing.isEmpty());
        System.out.println("orElse() fallback: "
                + missing.map(Subscription::id).orElse("DEFAULT-SUBSCRIPTION"));
        System.out.println("orElseGet() lazy fallback: "
                + missing.map(Subscription::id).orElseGet(() -> "LAZY-DEFAULT"));
        System.out.println("Optional.empty() for blank ID: " + lookup.findById(" ").isEmpty());
        System.out.println("Optional.of() for a known non-null value: "
                + Optional.of(subscription).map(Subscription::id).orElseThrow());
        System.out.println("Optional.ofNullable() wraps the possibly absent map result in findById().");
        try {
            lookup.findById("SUB-404")
                    .orElseThrow(() -> new SubscriptionNotFoundException("SUB-404"));
        } catch (SubscriptionNotFoundException exception) {
            System.out.println("orElseThrow(): " + exception.getMessage());
        }
        System.out.println("Optional is best used for possibly absent return values, not fields "
                + "or parameters; this record stores direct values and the lookup accepts a String ID.");
    }
}
